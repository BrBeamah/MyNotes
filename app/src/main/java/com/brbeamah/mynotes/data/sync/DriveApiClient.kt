package com.brbeamah.mynotes.data.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class DriveFileMetadata(
    val id: String,
    val name: String,
    val mimeType: String? = null
)

@Serializable
private data class DriveFileListResponse(
    val files: List<DriveFileMetadata> = emptyList()
)

class DriveApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val FOLDER_MIME = "application/vnd.google-apps.folder"
    }

    suspend fun findFolderByName(
        accessToken: String,
        folderName: String,
        parentId: String? = null
    ): DriveFileMetadata? = withContext(Dispatchers.IO) {
        val escapedName = folderName.replace("'", "\\'")
        val parentClause = if (parentId != null) " and '$parentId' in parents" else ""
        val query = "mimeType = '$FOLDER_MIME' and name = '$escapedName' and trashed = false$parentClause"
        val url = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,mimeType)")
            .addQueryParameter("includeItemsFromAllDrives", "true")
            .addQueryParameter("supportsAllDrives", "true")
            .addQueryParameter("pageSize", "10")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Drive folder lookup failed (${response.code}): ${response.body?.string().orEmpty()}")
            }
            val body = response.body?.string().orEmpty()
            json.decodeFromString<DriveFileListResponse>(body).files.firstOrNull()
        }
    }

    suspend fun createFolder(
        accessToken: String,
        folderName: String,
        parentId: String? = null
    ): DriveFileMetadata = withContext(Dispatchers.IO) {
        val parentsJson = if (parentId != null) ""","parents":["$parentId"]""" else ""
        val payload = """{"name":"${folderName.replace("\"", "\\\"")}","mimeType":"$FOLDER_MIME"$parentsJson}"""
        val request = Request.Builder()
            .url("$DRIVE_FILES_URL?fields=id,name,mimeType&supportsAllDrives=true")
            .header("Authorization", "Bearer $accessToken")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Drive folder creation failed (${response.code}): ${response.body?.string().orEmpty()}")
            }
            json.decodeFromString<DriveFileMetadata>(response.body?.string().orEmpty())
        }
    }

    suspend fun findFileInFolder(
        accessToken: String,
        folderId: String,
        fileName: String
    ): DriveFileMetadata? = withContext(Dispatchers.IO) {
        val escapedName = fileName.replace("'", "\\'")
        val query = "'$folderId' in parents and name = '$escapedName' and trashed = false"
        val url = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,mimeType)")
            .addQueryParameter("includeItemsFromAllDrives", "true")
            .addQueryParameter("supportsAllDrives", "true")
            .addQueryParameter("pageSize", "5")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Drive file lookup failed (${response.code}): ${response.body?.string().orEmpty()}")
            }
            json.decodeFromString<DriveFileListResponse>(response.body?.string().orEmpty()).files.firstOrNull()
        }
    }

    suspend fun downloadFileBytes(accessToken: String, fileId: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$DRIVE_FILES_URL/$fileId?alt=media&supportsAllDrives=true")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Drive download failed (${response.code})")
            }
            response.body?.bytes() ?: ByteArray(0)
        }
    }

    suspend fun uploadOrUpdateFile(
        accessToken: String,
        folderId: String,
        existingFileId: String?,
        fileName: String,
        mimeType: String,
        content: ByteArray
    ): DriveFileMetadata = withContext(Dispatchers.IO) {
        if (existingFileId != null) {
            val request = Request.Builder()
                .url("$DRIVE_UPLOAD_URL/$existingFileId?uploadType=media&fields=id,name,mimeType&supportsAllDrives=true")
                .header("Authorization", "Bearer $accessToken")
                .patch(content.toRequestBody(mimeType.toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Drive file update failed (${response.code}): ${response.body?.string().orEmpty()}")
                }
                json.decodeFromString<DriveFileMetadata>(response.body?.string().orEmpty())
            }
        } else {
            val metadataJson = """{"name":"${fileName.replace("\"", "\\\"")}","parents":["$folderId"]}"""
            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .addPart(content.toRequestBody(mimeType.toMediaType()))
                .build()

            val request = Request.Builder()
                .url("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id,name,mimeType&supportsAllDrives=true")
                .header("Authorization", "Bearer $accessToken")
                .post(multipart)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Drive file upload failed (${response.code}): ${response.body?.string().orEmpty()}")
                }
                json.decodeFromString<DriveFileMetadata>(response.body?.string().orEmpty())
            }
        }
    }
}
