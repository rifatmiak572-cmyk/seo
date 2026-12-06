package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SeoHistoryEntity::class], version = 1, exportSchema = false)
abstract class KawsarSeoDatabase : RoomDatabase() {
    abstract fun seoHistoryDao(): SeoHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: KawsarSeoDatabase? = null

        fun getInstance(context: Context): KawsarSeoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KawsarSeoDatabase::class.java,
                    "kawsar_seo_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
