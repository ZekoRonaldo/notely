package com.example.notely.sync.drive

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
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
        @Query("fields") fields: String = "files(id,name,mimeType,modifiedTime,trashed),nextPageToken",
        @Query("pageSize") pageSize: Int = 100,
        @Query("pageToken") pageToken: String? = null
    ): DriveFileList

    @GET("drive/v3/files/{fileId}")
    suspend fun getFile(
        @Path("fileId") fileId: String,
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime,trashed"
    ): DriveFile

    @GET("drive/v3/files/{fileId}")
    suspend fun download(
        @Path("fileId") fileId: String,
        @Query("alt") alt: String = "media"
    ): ResponseBody

    @Multipart
    @POST("upload/drive/v3/files")
    suspend fun create(
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime",
        @Part metadata: MultipartBody.Part,
        @Part media: MultipartBody.Part
    ): DriveFile

    @Multipart
    @PATCH("upload/drive/v3/files/{fileId}")
    suspend fun update(
        @Path("fileId") fileId: String,
        @Query("fields") fields: String = "id,name,mimeType,modifiedTime",
        @Part media: MultipartBody.Part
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
