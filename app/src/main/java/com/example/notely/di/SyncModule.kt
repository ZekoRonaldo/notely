package com.example.notely.di

import com.example.notely.sync.DataStoreSyncStateStore
import com.example.notely.sync.RemoteStore
import com.example.notely.sync.SyncStateStore
import com.example.notely.sync.SystemTimeSource
import com.example.notely.sync.TimeSource
import com.example.notely.sync.auth.GoogleAuthManager
import com.example.notely.sync.drive.AuthInterceptor
import com.example.notely.sync.drive.DriveApi
import com.example.notely.sync.drive.DriveStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    @Singleton
    abstract fun bindRemoteStore(store: DriveStore): RemoteStore

    @Binds
    @Singleton
    abstract fun bindSyncStateStore(store: DataStoreSyncStateStore): SyncStateStore

    @Binds
    @Singleton
    abstract fun bindTimeSource(source: SystemTimeSource): TimeSource

    companion object {

        /**
         * Drive gets its own client: the token is attached per call, and the timeouts are longer than
         * the Gemini ones because one run may push a batch of notes.
         */
        @Provides
        @Singleton
        fun provideDriveApi(json: Json, auth: GoogleAuthManager): DriveApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(AuthInterceptor { auth.validToken() })
                .build()
            return Retrofit.Builder()
                .baseUrl("https://www.googleapis.com/")
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(DriveApi::class.java)
        }
    }
}
