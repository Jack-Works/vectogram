package org.matrix.rustsdk

import android.content.Context
import android.util.Log
import org.matrix.rustcomponents.sdk.LogLevel
import org.matrix.rustcomponents.sdk.TracingConfiguration
import org.matrix.rustcomponents.sdk.initPlatform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Initializes the Matrix Rust SDK Android native environment (including rustls-platform-verifier
 * and Rust-to-Logcat tracing) with the Android application [Context].
 */
object Android {
    private const val TAG = "VectogramRustSdk"
    private val initialized = AtomicBoolean(false)

    init {
        System.loadLibrary("matrix_sdk_ffi")
    }

    @JvmStatic
    external fun init(context: Context)

    fun ensureInitialized(context: Context) {
        if (initialized.compareAndSet(false, true)) {
            init(context.applicationContext)
            runCatching {
                initPlatform(
                    config = TracingConfiguration(
                        logLevel = LogLevel.INFO,
                        traceLogPacks = emptyList(),
                        extraTargets = listOf(
                            "matrix_sdk_http=debug",
                            "reqwest=debug",
                            "rustls=debug",
                            "rustls_platform_verifier=debug",
                        ),
                        writeToStdoutOrSystem = true,
                        writeToFiles = null,
                        sentryConfig = null,
                    ),
                    useLightweightTokioRuntime = false,
                )
            }.onFailure { e ->
                Log.w(TAG, "initPlatform warning: ${e.message}")
            }
        }
    }
}
