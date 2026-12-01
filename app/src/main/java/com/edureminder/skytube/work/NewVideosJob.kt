package com.edureminder.skytube.work

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.edureminder.skytube.core.data.SettingsRepository
import com.edureminder.skytube.core.data.SubscriptionRepository
import com.edureminder.skytube.core.common.SkyTubeNotificationCenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Settings → Notifications → New videos: a few times a day, when online, checks the channels followed here and
 * notifies about their new uploads (one notification per channel). Android's own job scheduler runs it, so the app
 * needn't be open and no extra library is needed.
 */
class NewVideosJob : JobService() {
    private val subs: SubscriptionRepository by inject()
    private val settings: SettingsRepository by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        work = scope.launch {
            val ok = runCatching { check() }.isSuccess
            jobFinished(params, !ok)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }

    private suspend fun check() {
        if (!settings.current().notifyRecommended) return
        val news = subs.newUploads()
        if (news.isEmpty() || !SkyTubeNotificationCenter.canPost(this)) return
        news.forEach { (channel, videos) ->
            val first = videos.first()
            SkyTubeNotificationCenter.post(
                context = this,
                title = if (videos.size == 1) "New from ${channel.name}" else "${videos.size} new videos from ${channel.name}",
                message = first.title,
                id = channel.url.hashCode(),
                deepLink = first.url,
                channelId = SkyTubeNotificationCenter.CHANNEL_NEW_VIDEOS,
            )
        }
    }

    companion object {
        private const val ID = 4201

        /** Every ~6 hours on any network; cancelled when the setting is off or nothing is followed. */
        fun schedule(context: Context, on: Boolean) {
            val js = context.getSystemService(JobScheduler::class.java) ?: return
            if (!on) { js.cancel(ID); return }
            if (js.getPendingJob(ID) != null) return
            js.schedule(
                JobInfo.Builder(ID, ComponentName(context, NewVideosJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(6 * 60 * 60 * 1000L)
                    .setPersisted(false)
                    .build(),
            )
        }
    }
}
