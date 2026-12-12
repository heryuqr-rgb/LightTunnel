#include <jni.h>
#include <string.h>
#include <hev-main.h>

JNIEXPORT jint JNICALL
Java_com_lighttunnel_service_Tun2Socks_nativeStart(JNIEnv *env, jobject thiz,
                                                   jint tun_fd, jstring config)
{
    const char *text;
    int result;

    (void) thiz;

    text = (*env)->GetStringUTFChars(env, config, NULL);
    if (text == NULL) {
        return -1;
    }

    result = hev_socks5_tunnel_main_from_str(
        (const unsigned char *) text, (unsigned int) strlen(text), (int) tun_fd);

    (*env)->ReleaseStringUTFChars(env, config, text);
    return (jint) result;
}

JNIEXPORT void JNICALL
Java_com_lighttunnel_service_Tun2Socks_nativeStop(JNIEnv *env, jobject thiz)
{
    (void) env;
    (void) thiz;
    hev_socks5_tunnel_quit();
}
