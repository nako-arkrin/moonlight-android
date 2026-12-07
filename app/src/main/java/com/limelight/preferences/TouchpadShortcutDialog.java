package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;

import com.limelight.R;
import com.limelight.binding.input.CommandKeyMapping;
import com.limelight.binding.input.TouchpadShortcut;
import com.limelight.nvstream.input.KeyboardPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class TouchpadShortcutDialog {
    private static final int[] FLAGS = {KeyboardPacket.MODIFIER_CTRL, KeyboardPacket.MODIFIER_SHIFT,
            KeyboardPacket.MODIFIER_ALT, KeyboardPacket.MODIFIER_META};

    private final List<Integer> keyCodes = new ArrayList<>();
    private final Spinner key;
    private final CheckBox[] modifiers;
    private final String commandMapping;
    private Integer heldCommandKey;
    private int capturedKey = KeyEvent.KEYCODE_UNKNOWN;

    static void show(Context context, TouchpadShortcut saved, String commandMapping,
                     Consumer<TouchpadShortcut> onSaved) {
        new TouchpadShortcutDialog(context, saved, commandMapping, onSaved);
    }

    private TouchpadShortcutDialog(Context context, TouchpadShortcut saved, String commandMapping,
                                  Consumer<TouchpadShortcut> onSaved) {
        this.commandMapping = commandMapping;
        View form = LayoutInflater.from(context).inflate(R.layout.touchpad_shortcut, null);
        key = form.findViewById(R.id.touchpad_shortcut_key);
        modifiers = new CheckBox[]{form.findViewById(R.id.touchpad_shortcut_ctrl),
                form.findViewById(R.id.touchpad_shortcut_shift), form.findViewById(R.id.touchpad_shortcut_alt),
                form.findViewById(R.id.touchpad_shortcut_command)};

        List<String> labels = new ArrayList<>();
        keyCodes.add(KeyEvent.KEYCODE_UNKNOWN);
        labels.add(context.getString(R.string.touchpad_shortcut_choose_key));
        for (int code = 1; code <= KeyEvent.getMaxKeyCode(); code++) {
            if (TouchpadShortcut.create(code, 0) != null) {
                keyCodes.add(code);
                labels.add(TouchpadShortcut.keyLabel(code));
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        key.setAdapter(adapter);
        if (saved != null) {
            select(saved);
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(R.string.title_touchpad_pinch_shortcut)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (ignored, which) -> {
                    TouchpadShortcut selection = selection();
                    if (selection != null) {
                        onSaved.accept(selection);
                    }
                })
                .setOnKeyListener((ignored, code, event) -> capture(event))
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(selection() != null);
        key.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(selection() != null);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            }
        });
    }

    private TouchpadShortcut selection() {
        int index = key.getSelectedItemPosition();
        if (index < 1) {
            return null;
        }
        int flags = 0;
        for (int i = 0; i < modifiers.length; i++) {
            if (modifiers[i].isChecked()) {
                flags |= FLAGS[i];
            }
        }
        return TouchpadShortcut.create(keyCodes.get(index), flags);
    }

    private boolean select(TouchpadShortcut shortcut) {
        int index = keyCodes.indexOf(shortcut.keyCode);
        if (index < 1) {
            return false;
        }
        for (int i = 0; i < modifiers.length; i++) {
            modifiers[i].setChecked((shortcut.modifiers & FLAGS[i]) != 0);
        }
        key.setSelection(index);
        return true;
    }

    private boolean capture(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (commandMapping != null && commandMapping.equals(CommandKeyMapping.identify(event))) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                heldCommandKey = keyCode;
            }
            else if (event.getAction() == KeyEvent.ACTION_UP) {
                heldCommandKey = null;
            }
            return true;
        }
        InputDevice device = event.getDevice();
        if (device == null || !isCaptureSource(event.getSource(), device.isVirtual())) {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_UP && keyCode == capturedKey) {
            capturedKey = KeyEvent.KEYCODE_UNKNOWN;
            return keyCode != KeyEvent.KEYCODE_UNKNOWN;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return false;
        }
        if (event.getRepeatCount() != 0) {
            return keyCode == capturedKey;
        }
        TouchpadShortcut shortcut = TouchpadShortcut.fromKeyState(keyCode, event.getMetaState(), heldCommandKey);
        if (shortcut == null || isNavigationKey(keyCode, shortcut.modifiers) || !select(shortcut)) {
            return false;
        }
        capturedKey = keyCode;
        return true;
    }

    static boolean isCaptureSource(int source, boolean virtual) {
        return !virtual && (source & InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD;
    }

    static boolean isNavigationKey(int keyCode, int modifiers) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_TAB) {
            return (modifiers & ~KeyboardPacket.MODIFIER_SHIFT) == 0;
        }
        return modifiers == 0 &&
                ((keyCode >= KeyEvent.KEYCODE_DPAD_UP && keyCode <= KeyEvent.KEYCODE_DPAD_CENTER) ||
                        keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                        keyCode == KeyEvent.KEYCODE_ESCAPE);
    }
}
