package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CallRecordEntity
import com.example.data.model.ContactEntity

@Database(
    entities = [CallRecordEntity::class, ContactEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SesliAramaDatabase : RoomDatabase() {
    abstract fun callDao(): CallDao

    companion object {
        @Volatile
        private var INSTANCE: SesliAramaDatabase? = null

        fun getInstance(context: Context): SesliAramaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SesliAramaDatabase::class.java,
                    "sesli_arama.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
