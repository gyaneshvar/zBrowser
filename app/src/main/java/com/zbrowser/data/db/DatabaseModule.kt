package com.zbrowser.data.db

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ZBrowserDatabase =
        Room.databaseBuilder(context, ZBrowserDatabase::class.java, "zbrowser.db").build()

    @Provides
    fun bookmarkDao(db: ZBrowserDatabase): BookmarkDao = db.bookmarkDao()
}
