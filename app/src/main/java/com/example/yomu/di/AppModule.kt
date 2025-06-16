package com.example.yomu.di

import android.content.Context
import com.example.yomu.data.dao.ExtensionDao
import com.example.yomu.extensions.ExtensionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideExtensionManager(
        @ApplicationContext context: Context,
        extensionDao: ExtensionDao,
        httpClient: OkHttpClient
    ): ExtensionManager {
        return ExtensionManager(context, extensionDao, httpClient)
    }
} 