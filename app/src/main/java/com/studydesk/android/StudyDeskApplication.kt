package com.studydesk.android

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.studydesk.android.data.classroom.ClassroomWorker

class StudyDeskApplication : Application(), Configuration.Provider {
    override fun onCreate() {
        super.onCreate()
        WorkManager.getInstance(this)
    }

    override val workManagerConfiguration: Configuration = Configuration.Builder()
        .setWorkerFactory(object : WorkerFactory() {
            override fun createWorker(context: Context, workerClassName: String, params: WorkerParameters) =
                // WorkManager persists class names for already scheduled refreshes.
                if (workerClassName == "com.tallyo.android.data.classroom.ClassroomWorker") {
                    ClassroomWorker(context, params)
                } else {
                    null
                }
        })
        .build()
}
