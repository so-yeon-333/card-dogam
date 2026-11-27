package com.team2.carddogam.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// The main card store on the phone. Firestore is only used to sync it (CardSync).
@Database(entities = [CardEntity::class], version = 1, exportSchema = false)
abstract class CardDatabase : RoomDatabase() {

    abstract fun cardDao(): CardDao

    companion object {
        private const val NAME = "card_dogam.db"

        @Volatile
        private var instance: CardDatabase? = null

        // One database for the whole app.
        fun get(context: Context): CardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CardDatabase::class.java,
                    NAME
                ).build().also { instance = it }
            }
        }
    }
}
