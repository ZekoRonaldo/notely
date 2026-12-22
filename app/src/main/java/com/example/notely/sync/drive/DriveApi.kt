package com.example.notely.sync.drive

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Body
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The handful of Drive v3 endpoints sync needs. Everything is scoped to the app data folder, so the
 * app never sees, lists or touches anything else in the user's Drive.
 */
interface DriveApi {

    @GET("drive/v3/files")
    suspend fun listAppDataFiles(
        @Query("spaces") spaces: String = "appDataFolder",
        @Query("fields") fields: String = "files(id,name,mimeType,modifiedTime,trashed,size),nextPageToken",
        @Query("pageSize") pageSize: Int = 100,
        @Query("pageToken") pageToken: String? = null
    ): DriveFileList

    @GET("drive/v3/files/{fileId}")
    suspend fun getFile(
        @Path("fileId") fileId: String,
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime,trashed,size"
    ): DriveFile

    @GET("drive/v3/files/{fileId}")
    suspend fun download(
        @Path("fileId") fileId: String,
        @Query("alt") alt: String = "media"
    ): ResponseBody

    /**
     * A Drive multipart upload is multipart/related: a metadata part, then the media part. The body is
     * built in DriveStore because OkHttp's MultipartBody writes multipart/form-data, which Drive does
     * not parse the same way and answers by storing an empty file.
     */
    @POST("upload/drive/v3/files")
    suspend fun create(
        // uploadType=multipart is what tells the upload endpoint to read a multipart/related body:
        // a metadata part and then the media part. Without it Drive creates the file from the
        // request and stores no media, which is a zero-byte note that cannot be read back.
        @Query("uploadType") uploadType: String = "multipart",
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime,size",
        @Body body: RequestBody
    ): DriveFile

    @PATCH("upload/drive/v3/files/{fileId}")
    suspend fun update(
        @Path("fileId") fileId: String,
        @Query("uploadType") uploadType: String = "multipart",
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime,size",
        @Body body: RequestBody
    ): DriveFile

    @DELETE("drive/v3/files/{fileId}")
    suspend fun delete(@Path("fileId") fileId: String): Response<Unit>

    @GET("drive/v3/changes/startPageToken")
    suspend fun startPageToken(
        @Query("spaces") spaces: String = "appDataFolder"
    ): StartPageToken

    @GET("drive/v3/changes")
    suspend fun changes(
        @Query("pageToken") pageToken: String,
        @Query("spaces") spaces: String = "appDataFolder",
        @Query("includeRemoved") includeRemoved: Boolean = true,
        @Query("pageSize") pageSize: Int = 100,
        @Query("fields") fields: String = "changes(fileId,removed,file(id,name,mimeType,modifiedTime,trashed),time),nextPageToken,newStartPageToken"
    ): DriveChangeList
}
