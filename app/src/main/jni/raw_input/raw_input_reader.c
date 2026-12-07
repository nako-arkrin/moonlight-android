#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <inttypes.h>
#include <linux/input.h>
#include <poll.h>
#include <stdio.h>
#include <string.h>
#include <sys/ioctl.h>
#include <unistd.h>

#define MAX_DEVICES 96
#define BITMAP_SIZE(max) ((max) / 8 + 1)
#define HAS(bits, bit) (((bits)[(bit) / 8] >> ((bit) % 8)) & 1)

static int open_device(const char *entry, int id, int diagnostic) {
    char path[64];
    snprintf(path, sizeof(path), "/dev/input/%s", entry);
    int fd = open(path, O_RDONLY | O_CLOEXEC | O_NONBLOCK);
    if (fd < 0) {
        return -1;
    }

    unsigned char keys[BITMAP_SIZE(KEY_MAX)] = {0};
    unsigned char rel[BITMAP_SIZE(REL_MAX)] = {0};
    unsigned char abs[BITMAP_SIZE(ABS_MAX)] = {0};
    unsigned char prop[BITMAP_SIZE(INPUT_PROP_MAX)] = {0};
    ioctl(fd, EVIOCGBIT(EV_KEY, sizeof(keys)), keys);
    ioctl(fd, EVIOCGBIT(EV_REL, sizeof(rel)), rel);
    ioctl(fd, EVIOCGBIT(EV_ABS, sizeof(abs)), abs);
    ioctl(fd, EVIOCGPROP(sizeof(prop)), prop);

    int keyboard = HAS(keys, KEY_A) && HAS(keys, KEY_Z) && HAS(keys, KEY_ENTER);
    int mouse = HAS(rel, REL_X) && HAS(rel, REL_Y) && HAS(keys, BTN_LEFT);
    int multitouch = HAS(abs, ABS_MT_POSITION_X) && HAS(abs, ABS_MT_POSITION_Y);
    int touchpad = !HAS(prop, INPUT_PROP_DIRECT) && (HAS(prop, INPUT_PROP_POINTER) ||
            HAS(keys, BTN_TOOL_FINGER) || HAS(keys, BTN_TOOL_DOUBLETAP)) &&
            (multitouch || (HAS(abs, ABS_X) && HAS(abs, ABS_Y)));
    if (!diagnostic && ((!keyboard && !mouse && !touchpad) || ioctl(fd, EVIOCGRAB, 1) < 0)) {
        close(fd);
        return -1;
    }

    struct input_absinfo x = {0}, y = {0};
    if (touchpad) {
        ioctl(fd, EVIOCGABS(multitouch ? ABS_MT_POSITION_X : ABS_X), &x);
        ioctl(fd, EVIOCGABS(multitouch ? ABS_MT_POSITION_Y : ABS_Y), &y);
    }

    char name[128] = {0};
    ioctl(fd, EVIOCGNAME(sizeof(name) - 1), name);
    for (char *p = name; *p != '\0'; p++) {
        if ((unsigned char) *p < 0x20) {
            *p = ' ';
        }
    }
    printf("D %d %d %d %d %d %d %d %d %d %d %d %s\n", id, keyboard, mouse, touchpad,
            multitouch, HAS(abs, ABS_MT_SLOT), HAS(rel, REL_WHEEL), HAS(rel, REL_HWHEEL),
            HAS(rel, REL_WHEEL_HI_RES), x.maximum - x.minimum, y.maximum - y.minimum, name);
    return fd;
}

int main(int argc, char **argv) {
    int diagnostic = argc == 2 && strcmp(argv[1], "--diagnostic") == 0;
    DIR *dir = opendir("/dev/input");
    if (!dir) {
        return 1;
    }
    struct pollfd fds[MAX_DEVICES + 1] = {{.fd = STDIN_FILENO, .events = POLLIN}};
    int ids[MAX_DEVICES + 1];
    int count = 1;
    struct dirent *entry;
    while (count <= MAX_DEVICES && (entry = readdir(dir)) != NULL) {
        int id;
        char tail;
        if (sscanf(entry->d_name, "event%d%c", &id, &tail) != 1 || id < 0) {
            continue;
        }
        struct pollfd stop = fds[0];
        if (poll(&stop, 1, 0) != 0) {
            break;
        }
        int fd = open_device(entry->d_name, id, diagnostic);
        if (fd >= 0) {
            ids[count] = id;
            fds[count++] = (struct pollfd) {.fd = fd, .events = POLLIN};
        }
    }
    closedir(dir);
    if (count == 1) {
        return 1;
    }

    puts("READY");
    fflush(stdout);
    while (count > 1 && poll(fds, count, -1) > 0 && fds[0].revents == 0) {
        for (int i = 1; i < count;) {
            if (fds[i].revents == 0) {
                i++;
                continue;
            }
            struct input_event events[32];
            ssize_t len = fds[i].revents == POLLIN ? read(fds[i].fd, events, sizeof(events)) : 0;
            if (len < 0 && (errno == EAGAIN || errno == EINTR)) {
                i++;
                continue;
            }
            if (len <= 0) {
                printf("R %d\n", ids[i]);
                close(fds[i].fd);
                count--;
                fds[i] = fds[count];
                ids[i] = ids[count];
                continue;
            }
            for (size_t j = 0; j < (size_t) len / sizeof(events[0]); j++) {
                struct input_event event = events[j];
                int64_t ms = (int64_t) event.input_event_sec * 1000 + event.input_event_usec / 1000;
                printf("E %d %" PRId64 " %u %u %d\n", ids[i], ms, event.type, event.code, event.value);
            }
            i++;
        }
        if (fflush(stdout) != 0) {
            return 1;
        }
    }
    return 0;
}
