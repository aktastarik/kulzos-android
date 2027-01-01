package com.kulzos.android.di

import android.content.Context
import androidx.room.Room
import com.kulzos.android.data.local.CacheDao
import com.kulzos.android.data.local.KulzosDatabase
import com.kulzos.android.data.auth.LoginProtocol
import com.kulzos.android.data.auth.SessionStore
import com.kulzos.android.data.remote.KulzosParser
import com.kulzos.android.data.remote.KulzosUrls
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
    fun provideParser(): KulzosParser = KulzosParser()

    @Provides
    @Singleton
    fun provideOkHttp(
        @ApplicationContext context: Context,
        sessionStore: SessionStore,
    ): OkHttpClient {
        val cache = Cache(File(context.cacheDir, "http"), 20L * 1024L * 1024L)
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .cache(cache)
            .cookieJar(sessionStore)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val builder = original.newBuilder()
                    .header("User-Agent", KulzosUrls.USER_AGENT)
                val method = original.method
                if (sessionStore.csrfToken.isNotBlank() && method != "GET" && method != "HEAD") {
                    builder.header(LoginProtocol.CSRF_HEADER, sessionStore.csrfToken)
                }
                val response = chain.proceed(builder.build())
                sessionStore.updateCsrf(response.header(LoginProtocol.CSRF_HEADER))
                response
            }
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KulzosDatabase =
        Room.databaseBuilder(context, KulzosDatabase::class.java, "kulzos.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideCacheDao(db: KulzosDatabase): CacheDao = db.cacheDao()
}
