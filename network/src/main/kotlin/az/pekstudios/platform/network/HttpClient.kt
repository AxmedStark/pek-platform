package az.pekstudios.platform.network

import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

private const val CACHE_BYTES = 20L * 1024 * 1024
private const val CALL_TIMEOUT_SECONDS = 20L

/**
 * One client for every API of an app. The servers decide how long an answer is
 * reused: they say it in `Cache-Control`.
 */
internal fun httpClientBuilder(cacheDir: File): OkHttpClient.Builder = OkHttpClient.Builder()
    .cache(Cache(File(cacheDir, "http"), CACHE_BYTES))
    // Covers the whole call, retries included. Without it a slow server that
    // keeps sending a little data could hold a screen in loading forever.
    .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .addInterceptor(RetryInterceptor())
