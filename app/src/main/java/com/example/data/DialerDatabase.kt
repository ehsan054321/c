package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Contact::class, CallLogEntity::class, ContactGroup::class, ContactGroupCrossRef::class, BlockedNumber::class, Voicemail::class], version = 3, exportSchema = false)
abstract class DialerDatabase : RoomDatabase() {
    abstract fun dialerDao(): DialerDao

    companion object {
        @Volatile
        private var INSTANCE: DialerDatabase? = null

        fun getDatabase(context: Context): DialerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DialerDatabase::class.java,
                    "dialer_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
