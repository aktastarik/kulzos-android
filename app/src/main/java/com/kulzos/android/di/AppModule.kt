package com.kulzos.android.di

import android.content.Context
import androidx.room.Room
import com.kulzos.android.data.local.CachedDocumentDao
import com.kulzos.android.data.local.KulzosDatabase
import com.kulzos.android.data.remote.KulzosRemoteDataSource
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.data.remote.RateLimiter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideOkHttp(@ApplicationContext context: Context): OkHttpClient {
        val cache = Cache(File(context.cacheDir, "http"), 10L * 1024L * 1024L)
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .cache(cache)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", KulzosUrls.USER_AGENT)
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRateLimiter(): RateLimiter = RateLimiter()

    @Provides
    @Singleton
    fun provideRemote(client: OkHttpClient, rateLimiter: RateLimiter): KulzosRemoteDataSource =
        KulzosRemoteDataSource(client, rateLimiter)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KulzosDatabase =
        Room.databaseBuilder(context, KulzosDatabase::class.java, "kulzos.db").build()

    @Provides
    fun provideDocumentDao(db: KulzosDatabase): CachedDocumentDao = db.documents()
}
