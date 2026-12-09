package com.zbrowser.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Bookmark::class],
    version = 1,
    exportSchema = true,
)
abstract class ZBrowserDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
}
