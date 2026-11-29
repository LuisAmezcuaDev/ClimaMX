package com.luisamezcuadev.cimamx.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [SmnDailyEntity::class], version = 1, exportSchema = true)
abstract class CimaDatabase : RoomDatabase() {
    abstract fun smnDao(): SmnDao
}