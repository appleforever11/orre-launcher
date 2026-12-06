#include <android/log.h>
#include <jni.h>
#include <stdio.h>
#include <unistd.h>

#if !defined(__aarch64__)
#error The Android diagnostic library requires arm64-v8a.
#endif

JNIEXPORT jstring JNICALL
Java_dev_appleforever11_orre_androidport_MainActivity_nativeDiagnostics(JNIEnv *env, jclass type)
{
    (void)type;
    const long page_size = sysconf(_SC_PAGESIZE);
    char summary[96];
    snprintf(summary, sizeof(summary), "JNI ready | arm64-v8a | page size %ld bytes", page_size);
    __android_log_print(ANDROID_LOG_INFO, "OrreAndroid", "%s", summary);
    return (*env)->NewStringUTF(env, summary);
}
