LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := raw_input_reader
LOCAL_MODULE_FILENAME := libraw_input_reader.so
LOCAL_SRC_FILES := raw_input_reader.c
include $(BUILD_EXECUTABLE)
