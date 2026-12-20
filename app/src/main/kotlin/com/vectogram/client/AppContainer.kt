package com.vectogram.client

import android.content.Context
import com.vectogram.core.matrix.DataStorePreferencesRepository
import com.vectogram.core.matrix.RealMatrixClientRepository
import com.vectogram.core.model.MatrixClientRepository
import com.vectogram.core.model.PreferencesRepository
import com.vectogram.core.model.StickerRepository
import com.vectogram.core.stickers.DefaultStickerRepository
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val baseOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val preferencesRepository: PreferencesRepository =
        DataStorePreferencesRepository(appContext)

    val realMatrixRepository: RealMatrixClientRepository =
        RealMatrixClientRepository(
            context = appContext,
            preferencesRepository = preferencesRepository,
            okHttpClient = baseOkHttpClient,
        )

    val matrixRepository: MatrixClientRepository
        get() = realMatrixRepository

    val stickerRepository: StickerRepository =
        DefaultStickerRepository(
            context = appContext,
            matrixRepository = matrixRepository,
            preferencesRepository = preferencesRepository,
            okHttpClient = baseOkHttpClient,
        )

    /**
     * OkHttpClient for Coil image loading that automatically injects Matrix Bearer token
     * when fetching authenticated Matrix media endpoints (/_matrix/client/v1/media/...).
     */
    val mediaOkHttpClient: OkHttpClient = baseOkHttpClient.newBuilder()
        .addInterceptor(
            Interceptor { chain ->
                val request = chain.request()
                val path = request.url.encodedPath
                val token = realMatrixRepository.currentAccessToken()
                val shouldAttachAuth = !token.isNullOrBlank() &&
                    (path.contains("/_matrix/client/v1/media/") || path.contains("/_matrix/media/"))
                if (shouldAttachAuth && request.header("Authorization") == null) {
                    chain.proceed(
                        request.newBuilder()
                            .header("Authorization", "Bearer $token")
                            .build(),
                    )
                } else {
                    chain.proceed(request)
                }
            },
        )
        .build()
}
