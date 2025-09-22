package com.smartmediatimer.app

import android.content.Context
import com.smartmediatimer.data.AppDatabase
import com.smartmediatimer.data.MediaFileDao
import com.smartmediatimer.data.MediaRepository
import com.smartmediatimer.data.PlaylistDao
import com.smartmediatimer.data.PlaylistTrackDao
import com.smartmediatimer.service.TimerService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }
    
    @Provides
    @Singleton
    fun provideMediaFileDao(database: AppDatabase): MediaFileDao {
        return database.mediaFileDao()
    }
    
    @Provides
    @Singleton
    fun providePlaylistDao(database: AppDatabase): PlaylistDao {
        return database.playlistDao()
    }
    
    @Provides
    @Singleton
    fun providePlaylistTrackDao(database: AppDatabase): PlaylistTrackDao {
        return database.playlistTrackDao()
    }
    
    @Provides
    @Singleton
    fun provideMediaRepository(
        mediaFileDao: MediaFileDao,
        playlistDao: PlaylistDao,
        playlistTrackDao: PlaylistTrackDao
    ): MediaRepository {
        return MediaRepository(mediaFileDao, playlistDao, playlistTrackDao)
    }
    
    @Provides
    @Singleton
    fun provideTimerService(
        @ApplicationContext context: Context,
        mediaRepository: MediaRepository
    ): TimerService {
        return TimerService(context, mediaRepository)
    }
} 