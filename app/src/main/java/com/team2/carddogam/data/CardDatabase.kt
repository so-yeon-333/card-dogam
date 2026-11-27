package com.team2.carddogam.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// The main card store on the phone. Firestore is only used to sync it (CardSync).
@Database(entities = [CardEntity::class, PendingScanEntity::class], version = 2, exportSchema = false)
abstract class CardDatabase : RoomDatabase() {

    abstract fun cardDao(): CardDao

    abstract fun pendingScanDao(): PendingScanDao

    companion object {
        private const val NAME = "card_dogam.db"

        // Version 2 adds the pending_scans table. The cards table is kept as it is.
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_scans` (`id` TEXT NOT NULL, `ownerUid` TEXT NOT NULL, " +
                        "`imagePath` TEXT NOT NULL, `category` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, `attempts` INTEGER NOT NULL, `rawJson` TEXT, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pending_scans_ownerUid` ON `pending_scans` (`ownerUid`)"
                )
            }
        }

        @Volatile
        private var instance: CardDatabase? = null

        // One database for the whole app.
        fun get(context: Context): CardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CardDatabase::class.java,
                    NAME
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
        }
    }
}
