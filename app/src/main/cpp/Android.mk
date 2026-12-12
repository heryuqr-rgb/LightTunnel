MY_DIR := $(call my-dir)
LOCAL_PATH := $(MY_DIR)

HEV_DIR := $(MY_DIR)/hev-socks5-tunnel

ifeq ($(wildcard $(HEV_DIR)/Android.mk),)
$(error hev-socks5-tunnel tidak ada. Jalankan scripts/fetch-hev.sh)
endif

# hev-socks5-tunnel (tun2socks core, C) with its own submodules
include $(HEV_DIR)/Android.mk

# JNI bridge used by com.lighttunnel.service.Tun2Socks
LOCAL_PATH := $(MY_DIR)
include $(CLEAR_VARS)

LOCAL_MODULE := tun2socks
LOCAL_SRC_FILES := tun2socks_jni.c
LOCAL_C_INCLUDES := $(HEV_DIR)/src
LOCAL_SHARED_LIBRARIES := hev-socks5-tunnel
LOCAL_LDLIBS := -llog

include $(BUILD_SHARED_LIBRARY)
