package com.fittrack.ai

import android.app.Application
import androidx.room.Room
import com.fittrack.ai.data.AppDatabase

class FitTrackApplication : Application() {
    companion object {
        lateinit var database: AppDatabase
            private set
    }

    override fun onCreate() {
        super.onCreate()
        // Initialize Room database
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "fittrack-db"
        ).fallbackToDestructiveMigration()
            .build()
    }
}
