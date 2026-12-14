package com.dafeiyu.toolsapp.core.downloader

import android.app.job.JobParameters
import android.app.job.JobService

class DownloadJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean = false
    override fun onStopJob(params: JobParameters?): Boolean = false
}
