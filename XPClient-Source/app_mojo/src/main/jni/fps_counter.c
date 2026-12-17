#include <jni.h>
#include <dlfcn.h>

typedef unsigned long long (*FrameCountFn)(void);

JNIEXPORT jlong JNICALL
Java_git_artdeell_mojo_game_FpsCounter_nativeSwapCount(JNIEnv *env, jclass clazz) {
    (void) env;
    (void) clazz;
    FrameCountFn get_frame_count = (FrameCountFn) dlsym(RTLD_DEFAULT, "mojoexec_get_frame_count");
    return get_frame_count != NULL ? (jlong) get_frame_count() : 0;
}
