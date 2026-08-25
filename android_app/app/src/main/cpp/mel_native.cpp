#include <jni.h>
#include <math.h>
#include <stdlib.h>
#include <string.h>
#include <android/log.h>

#ifdef __ARM_NEON
#include <arm_neon.h>
#endif

#include "kiss_fft/kiss_fftr.h"

#define TAG "MelNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

namespace {
    constexpr int N_FFT = 320;
    constexpr int WIN_LENGTH = 320;
    constexpr int HOP_LENGTH = 160;
    constexpr int N_FREQS = N_FFT / 2 + 1;
    constexpr int N_MELS = 64;

    struct MelState {
        kiss_fftr_cfg fftCfg;
        float hannWindow[WIN_LENGTH];
        float* melFiltersT;
    };

    MelState* g_state = nullptr;
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_example_transcriber_MelSpectrogram_nativeInit(
    JNIEnv* env, jobject, jfloatArray melFiltersFlat, jint nFreqs, jint nMels) {

    if (g_state) {
        free(g_state->melFiltersT);
        kiss_fftr_free(g_state->fftCfg);
        delete g_state;
        g_state = nullptr;
    }

    if (nFreqs != N_FREQS || nMels != N_MELS || env->GetArrayLength(melFiltersFlat) != nFreqs * nMels) {
        LOGI("nativeInit: dimension mismatch nFreqs=%d nMels=%d", nFreqs, nMels);
        return JNI_FALSE;
    }

    g_state = new MelState();

    g_state->fftCfg = kiss_fftr_alloc(N_FFT, 0, nullptr, nullptr);
    if (!g_state->fftCfg) {
        LOGI("nativeInit: kiss_fftr_alloc failed");
        delete g_state;
        g_state = nullptr;
        return JNI_FALSE;
    }

    for (int i = 0; i < WIN_LENGTH; i++) {
        g_state->hannWindow[i] = 0.5f * (1.0f - cosf(2.0f * (float)M_PI * i / WIN_LENGTH));
    }

    g_state->melFiltersT = (float*)malloc(N_MELS * N_FREQS * sizeof(float));
    if (!g_state->melFiltersT) {
        kiss_fftr_free(g_state->fftCfg);
        delete g_state;
        g_state = nullptr;
        return JNI_FALSE;
    }

    jfloat* filters = env->GetFloatArrayElements(melFiltersFlat, nullptr);
    if (!filters) {
        kiss_fftr_free(g_state->fftCfg);
        free(g_state->melFiltersT);
        delete g_state;
        g_state = nullptr;
        return JNI_FALSE;
    }

    // Transpose: input [f * nMels + m] -> output [m * nFreqs + f] for stride-1 mel access
    for (int m = 0; m < N_MELS; m++) {
        for (int f = 0; f < N_FREQS; f++) {
            g_state->melFiltersT[m * N_FREQS + f] = filters[f * N_MELS + m];
        }
    }

    env->ReleaseFloatArrayElements(melFiltersFlat, filters, JNI_ABORT);
    LOGI("nativeInit: OK (nFft=%d, nFreqs=%d, nMels=%d)", N_FFT, N_FREQS, N_MELS);
    return JNI_TRUE;
}

JNIEXPORT jfloatArray JNICALL
Java_com_example_transcriber_MelSpectrogram_nativeExtractFeatures(
    JNIEnv* env, jobject, jfloatArray audioDataArr) {

    if (!g_state) return nullptr;

    jsize numSamples = env->GetArrayLength(audioDataArr);
    if (numSamples < WIN_LENGTH) return nullptr;

    int seqLen = (numSamples - WIN_LENGTH) / HOP_LENGTH + 1;
    if (seqLen <= 0) return nullptr;

    int outSize = N_MELS * seqLen;
    jfloatArray result = env->NewFloatArray(outSize);
    if (!result) return nullptr;

    jfloat* audioData = env->GetFloatArrayElements(audioDataArr, nullptr);
    if (!audioData) return nullptr;

    float* flatData = (float*)malloc(outSize * sizeof(float));
    if (!flatData) {
        env->ReleaseFloatArrayElements(audioDataArr, audioData, JNI_ABORT);
        return nullptr;
    }

    float windowed[WIN_LENGTH];
    kiss_fft_cpx fftOut[N_FREQS];
    float power[N_FREQS];

    for (int t = 0; t < seqLen; t++) {
        int offset = t * HOP_LENGTH;

        for (int n = 0; n < WIN_LENGTH; n++) {
            windowed[n] = audioData[offset + n] * g_state->hannWindow[n];
        }

        kiss_fftr(g_state->fftCfg, windowed, fftOut);

        for (int f = 0; f < N_FREQS; f++) {
            power[f] = fftOut[f].r * fftOut[f].r + fftOut[f].i * fftOut[f].i;
        }

        for (int m = 0; m < N_MELS; m++) {
            const float* filterRow = &g_state->melFiltersT[m * N_FREQS];
            float melVal;

#ifdef __ARM_NEON
            float32x4_t sum_vec = vdupq_n_f32(0.0f);
            int f = 0;
            for (; f + 3 < N_FREQS; f += 4) {
                float32x4_t p = vld1q_f32(&power[f]);
                float32x4_t w = vld1q_f32(&filterRow[f]);
                sum_vec = vmlaq_f32(sum_vec, p, w);
            }
            melVal = vaddvq_f32(sum_vec);
            for (; f < N_FREQS; f++) {
                melVal += power[f] * filterRow[f];
            }
#else
            melVal = 0.0f;
            for (int f = 0; f < N_FREQS; f++) {
                melVal += power[f] * filterRow[f];
            }
#endif
            if (melVal < 1e-9f) melVal = 1e-9f;
            else if (melVal > 1e9f) melVal = 1e9f;

            flatData[m * seqLen + t] = logf(melVal);
        }
    }

    env->ReleaseFloatArrayElements(audioDataArr, audioData, JNI_ABORT);
    env->SetFloatArrayRegion(result, 0, outSize, flatData);
    free(flatData);

    return result;
}

JNIEXPORT void JNICALL
Java_com_example_transcriber_MelSpectrogram_nativeRelease(JNIEnv*, jobject) {
    if (g_state) {
        free(g_state->melFiltersT);
        kiss_fftr_free(g_state->fftCfg);
        delete g_state;
        g_state = nullptr;
        LOGI("nativeRelease: OK");
    }
}

} // extern "C"
