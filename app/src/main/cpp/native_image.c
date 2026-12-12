#include <jni.h>
#include <stdint.h>

/*
 * Must stay lockstep with ColorMath.applyChannel.
 * The package segment ndk_pic contains an underscore, which JNI encodes as _1.
 */
static int clamp_u8(int value) {
    if (value < 0) {
        return 0;
    }
    if (value > 255) {
        return 255;
    }
    return value;
}

/* Floor division by 65536, including negatives, matching Kotlin Long.shr. */
static int32_t floor_div_65536(int64_t product) {
    if (product >= 0) {
        return (int32_t)(product >> 16);
    }
    return (int32_t)(-(((-product) + 65535) >> 16));
}

static int apply_channel(int channel, int brightness_offset, int contrast_factor) {
    int brightened = clamp_u8(channel + brightness_offset);
    int64_t product = (int64_t)(brightened - 128) * (int64_t)contrast_factor;
    return clamp_u8(floor_div_65536(product) + 128);
}

JNIEXPORT jintArray JNICALL
Java_com_example_ndk_1pic_processing_NativeImageBridge_getImage(
        JNIEnv *env,
        jclass clazz,
        jintArray buffer,
        jint width,
        jint height,
        jint brightness_offset,
        jint contrast_factor) {
    (void)clazz;

    if (buffer == NULL || width <= 0 || height <= 0) {
        return (*env)->NewIntArray(env, 0);
    }

    int64_t count64 = (int64_t)width * (int64_t)height;
    if (count64 <= 0 || count64 > INT32_MAX) {
        return (*env)->NewIntArray(env, 0);
    }
    if ((*env)->GetArrayLength(env, buffer) < (jsize)count64) {
        return (*env)->NewIntArray(env, 0);
    }

    jsize count = (jsize)count64;
    jint *source = (*env)->GetIntArrayElements(env, buffer, NULL);
    if (source == NULL) {
        return NULL;
    }

    jintArray result = (*env)->NewIntArray(env, count);
    if (result == NULL) {
        (*env)->ReleaseIntArrayElements(env, buffer, source, JNI_ABORT);
        return NULL;
    }

    jint *dest = (*env)->GetIntArrayElements(env, result, NULL);
    if (dest == NULL) {
        (*env)->ReleaseIntArrayElements(env, buffer, source, JNI_ABORT);
        return NULL;
    }

    for (jint index = 0; index < count; index++) {
        int color = source[index];
        int alpha = (color >> 24) & 0xFF;
        int red = apply_channel((color >> 16) & 0xFF, brightness_offset, contrast_factor);
        int green = apply_channel((color >> 8) & 0xFF, brightness_offset, contrast_factor);
        int blue = apply_channel(color & 0xFF, brightness_offset, contrast_factor);
        dest[index] = (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    (*env)->ReleaseIntArrayElements(env, result, dest, 0);
    (*env)->ReleaseIntArrayElements(env, buffer, source, JNI_ABORT);
    return result;
}
