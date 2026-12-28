package com.looker.droidify.installer

import android.app.Activity
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.AndroidRuntimeException
import android.util.Log
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.utility.common.Constants.NOTIFICATION_CHANNEL_INSTALL_CONFIRM
import com.looker.droidify.utility.common.createNotificationChannel
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import com.looker.droidify.utility.common.extension.getPackageName
import com.looker.droidify.utility.common.extension.notificationManager
import com.looker.droidify.utility.common.log
import com.looker.droidify.utility.notifications.createInstallConfirmationNotification
import com.looker.droidify.utility.notifications.installConfirmationNotification
import com.looker.droidify.utility.notifications.removeInstallConfirmationNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Puts Android's install confirmation in front of the user, whether or not Omnify is what they are
 * currently looking at.
 *
 * PackageInstaller answers a commit it wants confirmed with STATUS_PENDING_USER_ACTION and a screen
 * for us to show, and showing it is an activity start. Since Android 10 a background app is not
 * allowed to start one: the call is dropped without an exception, so the confirmation never appears,
 * the session waits on an answer nobody was ever asked for, and the install reads as running until it
 * times out ten minutes later. Leaving Omnify while an update installed was enough to hit that, and
 * coming back did not help, because the one confirmation Android handed over had already been spent.
 *
 * So the confirmation is started directly only while Omnify is on screen. Otherwise it is held here
 * and offered as a notification, whose tap is an activity start the system performs on our behalf,
 * and re-offered as soon as the user is back in Omnify. One already shown is held too, until its install
 * ends: leaving it for the home screen answers nothing, and it is shown again on the way back. Either way
 * the same confirmation is still waiting for them rather than lost.
 */
@Singleton
class InstallPrompt @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /**
     * Confirmations handed over by PackageInstaller whose install isn't over, keyed by package name.
     * Written from the install receiver, read when Omnify comes back to the foreground.
     */
    private val prompts = ConcurrentHashMap<String, Prompt>()

    /** @param progress how far its session was when Android asked, null when that can't be read. */
    private class Prompt(val intent: Intent, val progress: Float?)

    /**
     * Started (not yet stopped) activities. Anything above zero means Omnify is on screen, which is
     * the condition under which starting the confirmation ourselves actually works.
     */
    private val startedActivities = AtomicInteger(0)

    private val isForeground: Boolean get() = startedActivities.get() > 0

    private val handler = Handler(Looper.getMainLooper())

    private val showPending = Runnable(::showNextPending)

    /** Wires up the foreground tracking. Called once, from the application's onCreate. */
    fun attach(application: Application) {
        application.registerActivityLifecycleCallbacks(
            @Suppress("EmptyFunctionBlock")
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

                override fun onActivityStarted(activity: Activity) {
                    startedActivities.incrementAndGet()
                }

                // On resume rather than on start: this is the point Omnify is unambiguously the app in
                // front of the user, so the confirmation it starts is one the system will show. A moment
                // after it, because Android may drop a start made during the resume itself, and because
                // coming back from a confirmation just answered, its session has yet to move on.
                override fun onActivityResumed(activity: Activity) {
                    handler.removeCallbacks(showPending)
                    handler.postDelayed(showPending, SHOW_PENDING_DELAY)
                }

                override fun onActivityPaused(activity: Activity) {
                    handler.removeCallbacks(showPending)
                }

                override fun onActivityStopped(activity: Activity) {
                    startedActivities.decrementAndGet()
                }

                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

                override fun onActivityDestroyed(activity: Activity) {}
            },
        )
    }

    /**
     * Offers [promptIntent], the confirmation screen PackageInstaller handed back for [packageName].
     *
     * [packageName] is null for an uninstall, asked for from Omnify's own screen: its confirmation is
     * only worth the direct attempt.
     */
    fun offer(packageName: String?, promptIntent: Intent) {
        // NEW_TASK is required: this is started from outside an activity, so there is no task to start it
        // in. Android keeps a single task for every confirmation, though, and one left behind unanswered
        // is still there after its install was cancelled: without CLEAR_TASK, asking for the next one only
        // brought that one back, and the answer to it went nowhere.
        promptIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (packageName == null) {
            start(promptIntent)
            return
        }
        val prompt = Prompt(promptIntent, progress = promptIntent.sessionProgress())
        prompts[packageName] = prompt
        if (!isForeground || !show(packageName, prompt)) notifyPending(packageName, promptIntent)
    }

    /**
     * Drops whatever is held for [packageName]. Called when its install reaches an end, whichever
     * one: a confirmation outlives the session it belongs to by nothing, so a notification still
     * offering it would only lead to a screen the system has already dismissed.
     */
    fun clear(packageName: String) {
        prompts.remove(packageName)
        context.notificationManager?.removeInstallConfirmationNotification(packageName)
    }

    private fun showNextPending() {
        // One at a time: a confirmation takes the whole screen, so starting a second would replace
        // the first before it could be answered. The rest keep their notifications and their turn.
        val (packageName, prompt) = prompts.entries.firstOrNull { it.value.isUnanswered() } ?: return
        show(packageName, prompt)
    }

    private fun show(packageName: String, prompt: Prompt): Boolean {
        if (!start(prompt.intent)) return false
        context.notificationManager?.removeInstallConfirmationNotification(packageName)
        return true
    }

    /** Whether Android still waits for the answer to this confirmation: its session stands where it was
     *  when Android asked, and only moves on once the install is accepted, or goes once it is refused. */
    private fun Prompt.isUnanswered(): Boolean = progress != null && intent.sessionProgress() == progress

    /** How far the session a confirmation is about has come, null when there is no such session any more. */
    private fun Intent.sessionProgress(): Float? {
        val sessionId = getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        return context.packageManager.packageInstaller.getSessionInfo(sessionId)?.progress
    }

    private fun start(promptIntent: Intent): Boolean = try {
        context.startActivity(promptIntent)
        true
    } catch (e: ActivityNotFoundException) {
        // A start blocked for being in the background doesn't throw, it is simply dropped, so this
        // only covers a confirmation whose session the system has already taken down.
        onStartFailed(e)
    } catch (e: SecurityException) {
        onStartFailed(e)
    } catch (e: AndroidRuntimeException) {
        onStartFailed(e)
    }

    private fun onStartFailed(error: Exception): Boolean {
        log("Couldn't show install confirmation: ${error.message}", TAG, Log.WARN)
        return false
    }

    private fun notifyPending(packageName: String, promptIntent: Intent) {
        val notificationManager = context.notificationManager ?: return
        context.createNotificationChannel(
            id = NOTIFICATION_CHANNEL_INSTALL_CONFIRM,
            name = context.getString(R.string.confirm_install_channel),
            description = context.getString(R.string.confirm_install_channel_DESC),
            importance = NotificationManager.IMPORTANCE_HIGH,
        )
        val appName = context.packageManager.getPackageName(packageName)?.toString() ?: packageName
        val contentIntent = PendingIntent.getActivity(
            context,
            packageName.hashCode(),
            promptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notificationManager.installConfirmationNotification(
            packageName = packageName,
            notification = context.createInstallConfirmationNotification(
                appName = appName,
                contentIntent = contentIntent,
                // The copy on the device is still the old one at this point, the confirmation being
                // exactly what stands between it and the new one.
                isUpdate = context.packageManager.getPackageInfoCompat(packageName) != null,
            ),
        )
        if (BuildConfig.TRACES) {
            log("Held install confirmation for $packageName", TAG, Log.INFO)
        }
    }

    private companion object {
        const val TAG = "InstallPrompt"
        const val SHOW_PENDING_DELAY = 500L
    }
}
