package com.limelight.binding.input.evdev;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.InputDevice;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class RawInputReader {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService localKeys = Executors.newSingleThreadExecutor();
    private volatile boolean closed;
    private volatile Process process;

    public RawInputReader(Context context, boolean diagnostic, Consumer<List<String>> callback, Runnable finished) {
        String path = new File(context.getApplicationInfo().nativeLibraryDir, "libraw_input_reader.so").getAbsolutePath();
        String command = (diagnostic ? "" : "dumpsys -t 2 input; echo END_INPUT_DUMP; ") +
                "exec '" + path.replace("'", "'\\''") + "'" + (diagnostic ? " --diagnostic" : "");
        new Thread(() -> {
            try {
                process = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
                if (closed) {
                    closeProcess();
                    return;
                }
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(),
                        StandardCharsets.UTF_8))) {
                    List<String> batch = new ArrayList<>();
                    InputDeviceDescriptors descriptors = diagnostic ? null : new InputDeviceDescriptors();
                    String line;
                    while (!closed && (line = reader.readLine()) != null) {
                        if (descriptors != null) {
                            if (line.equals("END_INPUT_DUMP")) {
                                batch.addAll(descriptors.readout(id -> {
                                    InputDevice device = InputDevice.getDevice(id);
                                    return device == null ? null : device.getDescriptor();
                                }));
                                descriptors = null;
                            }
                            else {
                                descriptors.read(line);
                            }
                            continue;
                        }
                        if (line.equals("READY") || line.startsWith("D ") || line.startsWith("E ") ||
                                line.startsWith("R ")) {
                            batch.add(line);
                        }
                        if (!batch.isEmpty() && (batch.size() >= 64 || !reader.ready())) {
                            List<String> lines = batch;
                            main.post(() -> {
                                if (!closed) {
                                    callback.accept(lines);
                                }
                            });
                            batch = new ArrayList<>();
                        }
                    }
                    if (!batch.isEmpty()) {
                        List<String> lines = batch;
                        main.post(() -> {
                            if (!closed) {
                                callback.accept(lines);
                            }
                        });
                    }
                }
            }
            catch (IOException ignored) {
            }
            finally {
                closeProcess();
                main.post(() -> {
                    if (!closed) {
                        finished.run();
                    }
                });
            }
        }, "Raw input reader").start();
    }

    public void close() {
        closed = true;
        localKeys.shutdownNow();
        closeProcess();
    }

    void sendLocalKey(int keyCode) {
        localKeys.execute(() -> {
            Process injection = null;
            try {
                injection = new ProcessBuilder("su", "-c", "input keyevent " + keyCode).start();
                injection.waitFor();
            }
            catch (IOException ignored) {
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            finally {
                if (injection != null) {
                    injection.destroy();
                }
            }
        });
    }

    private void closeProcess() {
        Process child = process;
        if (child != null) {
            try {
                child.getOutputStream().close();
            }
            catch (IOException ignored) {
            }
            child.destroy();
        }
    }
}
