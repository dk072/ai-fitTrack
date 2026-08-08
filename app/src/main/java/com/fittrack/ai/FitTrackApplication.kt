package com.fittrack.ai

import android.app.Application
import androidx.room.Room
import com.fittrack.ai.data.AppDatabase

class FitTrackApplication : Application() {
    companion object {
        lateinit var instance: FitTrackApplication
            private set

        val database: AppDatabase by lazy {
            Room.databaseBuilder(
                instance.applicationContext,
                AppDatabase::class.java,
                "fittrack-db"
            )
            .fallbackToDestructiveMigration()
            .allowMainThreadQueries()
            .build()
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}
