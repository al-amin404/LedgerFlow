package com.example.cloud

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.model.BackupSnapshotValidator
import com.example.data.model.LedgerFlowBackupSnapshot
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class DriveAuthErrorKind {
    UNREGISTERED_ON_API_CONSOLE,
    API_ACCESS_DENIED,
    OTHER
}

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String, val email: String?) : DriveAuthOutcome
    data class NeedsResolution(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class ConfigurationError(
        val kind: DriveAuthErrorKind,
        val title: String,
        val detail: String
    ) : DriveAuthOutcome
    data class Failed(val message: String) : DriveAuthOutcome
}

data class DriveBackupMetadata(
    val fileId: String,
    val name: String,
    val modifiedTime: String
)

sealed interface SyncDecision {
    data object AlreadyInSync : SyncDecision
    data object UploadLocal : SyncDecision
    data class PullRemote(val remote: LedgerFlowBackupSnapshot) : SyncDecision
    data class Conflict(val remote: LedgerFlowBackupSnapshot) : SyncDecision
}

class GoogleDriveBackupManager(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val scopes = listOf(
        Scope("https://www.googleapis.com/auth/drive.file"),
        Scope("https://www.googleapis.com/auth/userinfo.email")
    )

    suspend fun authorizeDrive(interactiveContext: Context = context): DriveAuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(scopes)
                .build()
            val result = Identity.getAuthorizationClient(interactiveContext)
                .authorize(request)
                .await()
            handleAuthResult(result)
        } catch (e: Exception) {
            classifyAuthException(e, fallback = "Google Drive authorization is unavailable on this device.")
        }
    }

    suspend fun extractAuthorizationFromIntent(
        interactiveContext: Context,
        intentData: Intent?
    ): DriveAuthOutcome {
        return try {
            val result = Identity.getAuthorizationClient(interactiveContext)
                .getAuthorizationResultFromIntent(intentData)
            handleAuthResult(result)
        } catch (e: Exception) {
            classifyAuthException(e, fallback = "Authorization was cancelled or failed.")
        }
    }

    private suspend fun handleAuthResult(result: AuthorizationResult): DriveAuthOutcome {
        if (result.hasResolution()) {
            val pendingIntent = result.pendingIntent
                ?: return DriveAuthOutcome.Failed("Missing consent resolution intent.")
            return DriveAuthOutcome.NeedsResolution(pendingIntent)
        }
        val token = result.accessToken
        if (token.isNullOrBlank()) {
            return DriveAuthOutcome.Failed("No Google Drive access token received.")
        }
        val email = fetchUserEmail(token)
        return DriveAuthOutcome.Authorized(token, email)
    }

    suspend fun fetchUserEmail(accessToken: String): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v3/userinfo")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = readBoundedBody(response, MAX_USERINFO_BYTES) ?: return@withContext null
                val obj = json.parseToJsonElement(body).jsonObject
                obj["email"]?.jsonPrimitive?.content
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun uploadBackup(
        accessToken: String,
        snapshot: LedgerFlowBackupSnapshot
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val payloadJson = json.encodeToString(snapshot)
            val existing = findLatestBackupFile(accessToken)
            if (existing != null) {
                val requestBody = payloadJson.toRequestBody(JSON_MEDIA_TYPE)
                val safeFileId = URLEncoder.encode(existing.fileId, "UTF-8")
                val patchReq = Request.Builder()
                    .url("https://www.googleapis.com/upload/drive/v3/files/$safeFileId?uploadType=media")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .patch(requestBody)
                    .build()
                httpClient.newCall(patchReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("Drive update failed (HTTP ${resp.code}). Please try again.")
                    }
                }
                Result.success("Updated $BACKUP_FILE_NAME on Google Drive")
            } else {
                val metadataJson = """{"name":"$BACKUP_FILE_NAME","mimeType":"application/json"}"""
                val multipartBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addPart(
                        metadataJson.toRequestBody(JSON_MEDIA_TYPE)
                    )
                    .addPart(
                        payloadJson.toRequestBody(JSON_MEDIA_TYPE)
                    )
                    .build()
                val createReq = Request.Builder()
                    .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .post(multipartBody)
                    .build()
                httpClient.newCall(createReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("Drive upload failed (HTTP ${resp.code}). Please try again.")
                    }
                }
                Result.success("Uploaded $BACKUP_FILE_NAME to Google Drive")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadLatestBackup(accessToken: String): Result<LedgerFlowBackupSnapshot> =
        fetchLatestBackupOrNull(accessToken).fold(
            onSuccess = { snapshot ->
                if (snapshot != null) Result.success(snapshot)
                else Result.failure(IllegalStateException("No $BACKUP_FILE_NAME backup found in your Google Drive."))
            },
            onFailure = { Result.failure(it) }
        )

    suspend fun fetchLatestBackupOrNull(accessToken: String): Result<LedgerFlowBackupSnapshot?> =
        withContext(Dispatchers.IO) {
            try {
                val existing = findLatestBackupFile(accessToken)
                    ?: return@withContext Result.success(null)
                val safeFileId = URLEncoder.encode(existing.fileId, "UTF-8")
                val downloadReq = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files/$safeFileId?alt=media")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                httpClient.newCall(downloadReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("Drive download failed (HTTP ${resp.code}). Please try again.")
                    }
                    val body = readBoundedBody(resp, BackupSnapshotValidator.MAX_BACKUP_JSON_BYTES)
                        ?: throw IOException("Empty backup file returned from Google Drive.")
                    val snapshot = json.decodeFromString<LedgerFlowBackupSnapshot>(body)
                    BackupSnapshotValidator.validate(snapshot)
                    Result.success(snapshot)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun findLatestBackupFile(accessToken: String): DriveBackupMetadata? {
        val query = URLEncoder.encode(
            "(name='$BACKUP_FILE_NAME' or name='$LEGACY_BACKUP_FILE_NAME') and trashed=false",
            "UTF-8"
        )
        val fields = URLEncoder.encode("files(id,name,modifiedTime)", "UTF-8")
        val url = "https://www.googleapis.com/drive/v3/files?q=$query&fields=$fields&orderBy=modifiedTime%20desc&pageSize=1"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("Drive query failed (HTTP ${resp.code}). Please try again.")
            }
            val body = readBoundedBody(resp, MAX_QUERY_BYTES) ?: return null
            val files = json.parseToJsonElement(body).jsonObject["files"]?.jsonArray ?: return null
            val first = files.firstOrNull()?.jsonObject ?: return null
            val id = first["id"]?.jsonPrimitive?.content ?: return null
            val name = first["name"]?.jsonPrimitive?.content ?: BACKUP_FILE_NAME
            val mod = first["modifiedTime"]?.jsonPrimitive?.content ?: ""
            return DriveBackupMetadata(id, name, mod)
        }
    }

    private fun readBoundedBody(response: Response, maxBytes: Int): String? {
        val body = response.body ?: return null
        val contentLength = body.contentLength()
        if (contentLength > maxBytes) {
            throw IOException("Response from Google Drive exceeds the safety size limit.")
        }
        body.byteStream().use { input ->
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IOException("Response from Google Drive exceeds the safety size limit.")
                }
                output.write(buffer, 0, read)
            }
            return output.toString(Charsets.UTF_8.name())
        }
    }

    companion object {
        const val BACKUP_FILE_NAME = "HisabBee_Backup.json"
        const val LEGACY_BACKUP_FILE_NAME = "LedgerFlow_Backup.json"
        private const val MAX_USERINFO_BYTES = 64 * 1024
        private const val MAX_QUERY_BYTES = 1024 * 1024
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun evaluateSyncDecision(
            hasLocalUnsyncedChanges: Boolean,
            lastSyncedCloudExportMillis: Long,
            localDeviceId: String,
            remote: LedgerFlowBackupSnapshot?,
            uploadWhenRemoteMissing: Boolean = false
        ): SyncDecision {
            if (remote == null) {
                return if (hasLocalUnsyncedChanges || uploadWhenRemoteMissing) {
                    SyncDecision.UploadLocal
                } else {
                    SyncDecision.AlreadyInSync
                }
            }
            val remoteIsNewer = remote.exportedAtMillis > lastSyncedCloudExportMillis
            val remoteFromOtherDevice = remote.sourceDeviceId.isBlank() ||
                localDeviceId.isBlank() ||
                remote.sourceDeviceId != localDeviceId

            return when {
                hasLocalUnsyncedChanges && remoteIsNewer && remoteFromOtherDevice -> {
                    SyncDecision.Conflict(remote)
                }
                !hasLocalUnsyncedChanges && remoteIsNewer -> {
                    SyncDecision.PullRemote(remote)
                }
                hasLocalUnsyncedChanges -> {
                    SyncDecision.UploadLocal
                }
                else -> SyncDecision.AlreadyInSync
            }
        }

        fun classifyAuthException(e: Throwable, fallback: String): DriveAuthOutcome {
            val statusCode = (e as? ApiException)?.statusCode
            val msg = e.localizedMessage.orEmpty()
            return classifyAuthFailure(statusCode, msg, fallback)
        }

        fun classifyAuthFailure(
            statusCode: Int?,
            rawMessage: String,
            fallback: String
        ): DriveAuthOutcome {
            val upper = rawMessage.uppercase()
            return when {
                upper.contains("UNREGISTERED_ON_API_CONSOLE") ||
                    statusCode == CommonStatusCodes.DEVELOPER_ERROR -> {
                    DriveAuthOutcome.ConfigurationError(
                        kind = DriveAuthErrorKind.UNREGISTERED_ON_API_CONSOLE,
                        title = "App Not Registered on Google Cloud Console",
                        detail = "Google Play Services could not find an Android OAuth 2.0 Client ID matching this APK's package name and signing SHA-1 in your Google Cloud project."
                    )
                }
                upper.contains("ACCESS_DENIED") ||
                    upper.contains("DRIVE API") ||
                    statusCode == 12500 -> {
                    DriveAuthOutcome.ConfigurationError(
                        kind = DriveAuthErrorKind.API_ACCESS_DENIED,
                        title = "Google Drive OAuth Access Blocked",
                        detail = "Verify that the Google Drive API is enabled, Drive scopes are added to your OAuth consent screen, and your Gmail address is listed under Test Users."
                    )
                }
                statusCode == CommonStatusCodes.CANCELED ||
                    statusCode == 12501 ||
                    upper.contains("CANCEL") -> {
                    DriveAuthOutcome.Failed("Google Drive sign-in was cancelled.")
                }
                statusCode == CommonStatusCodes.NETWORK_ERROR -> {
                    DriveAuthOutcome.Failed("Network error contacting Google Play Services. Check your internet connection.")
                }
                rawMessage.isNotBlank() -> DriveAuthOutcome.Failed(rawMessage)
                else -> DriveAuthOutcome.Failed(fallback)
            }
        }
    }
}
