package com.vectogram.core.matrix

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.matrix.rustcomponents.sdk.Session
import org.matrix.rustcomponents.sdk.SlidingSyncVersion
import java.io.File

@Serializable
internal data class PersistedMatrixSession(
    val accessToken: String,
    val refreshToken: String? = null,
    val userId: String,
    val deviceId: String,
    val homeserverUrl: String,
    val oauthData: String? = null,
    val slidingSyncVersion: String = SlidingSyncVersion.NONE.name,
)

internal class SessionStorage(context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }

    val rootDir: File = File(context.applicationContext.filesDir, "matrix_session")
    val dataDir: File = File(rootDir, "data")
    val cacheDir: File = File(rootDir, "cache")
    private val sessionFile: File = File(rootDir, "session.json")

    fun ensureDirectories() {
        rootDir.mkdirs()
        dataDir.mkdirs()
        cacheDir.mkdirs()
    }

    fun save(session: Session) {
        ensureDirectories()
        val persisted = PersistedMatrixSession(
            accessToken = session.accessToken,
            refreshToken = session.refreshToken,
            userId = session.userId,
            deviceId = session.deviceId,
            homeserverUrl = session.homeserverUrl,
            oauthData = session.oauthData,
            slidingSyncVersion = session.slidingSyncVersion.name,
        )
        val tmpFile = File(rootDir, "session.json.tmp")
        tmpFile.writeText(json.encodeToString(persisted))
        if (!tmpFile.renameTo(sessionFile)) {
            sessionFile.writeText(tmpFile.readText())
            tmpFile.delete()
        }
    }

    fun load(): Session? {
        if (!sessionFile.exists() || !sessionFile.isFile) return null
        val persisted = runCatching {
            json.decodeFromString<PersistedMatrixSession>(sessionFile.readText())
        }.getOrNull() ?: return null

        val syncVersion = runCatching {
            SlidingSyncVersion.valueOf(persisted.slidingSyncVersion)
        }.getOrDefault(SlidingSyncVersion.NONE)

        return Session(
            accessToken = persisted.accessToken,
            refreshToken = persisted.refreshToken,
            userId = persisted.userId,
            deviceId = persisted.deviceId,
            homeserverUrl = persisted.homeserverUrl,
            oauthData = persisted.oauthData,
            slidingSyncVersion = syncVersion,
        )
    }

    fun clearAll() {
        runCatching { sessionFile.delete() }
        runCatching { dataDir.deleteRecursively() }
        runCatching { cacheDir.deleteRecursively() }
        runCatching { rootDir.deleteRecursively() }
    }
}
