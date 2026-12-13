package com.khumam.gbaduo.player

import android.app.Activity
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Test builds only (debuggable): finds out where the game's main thread hangs when Android says the app isn't
 * responding, and lets the player share it.
 *
 * - A watchdog pings the main thread every [PING_MS]. If it goes [STALL_MS] without answering, the stacks of the app's
 *   threads are taken (a few times while it stays stuck). Once it answers again, a share sheet offers the report.
 * - If the player chose "Close app" on Android's dialog, Android kept its own trace of the hang: the next game offers it.
 */
class StallReports(private val activity: Activity) {

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var lastBeat = SystemClock.uptimeMillis()
    @Volatile private var running = false
    private var shared = 0

    fun start() {
        if (!isTestBuild(activity)) return
        offerAndroidTrace()
        running = true
        Thread(::watch, "gbaduo-stall-watchdog").apply { isDaemon = true }.start()
    }

    fun stop() {
        running = false
    }

    private fun watch() {
        val samples = StringBuilder()
        var stallStart = 0L
        while (running) {
            main.post { lastBeat = SystemClock.uptimeMillis() }
            val before = SystemClock.uptimeMillis()
            Thread.sleep(PING_MS)
            val now = SystemClock.uptimeMillis()
            // This thread overslept too: the whole app was frozen (Android does that to apps in the background), so
            // the main thread wasn't stuck. Start over.
            if (now - before > STALL_MS) {
                samples.setLength(0)
                stallStart = 0L
                lastBeat = now
                continue
            }
            val silent = now - lastBeat
            if (silent >= STALL_MS) {
                if (stallStart == 0L) stallStart = lastBeat
                if (samples.length < MAX_REPORT / 2) {
                    samples.append("=== main thread silent for ${silent} ms ===\n").append(appThreads()).append('\n')
                }
            } else if (stallStart != 0L) {
                val stalledFor = now - stallStart - PING_MS
                val report = header("Stall of about $stalledFor ms") + samples
                samples.setLength(0)
                stallStart = 0L
                main.post { share("GBADuo Vertical stall report", report) }
            }
        }
    }

    private fun appThreads(): String = buildString {
        val mainThread = Looper.getMainLooper().thread
        val stacks = Thread.getAllStackTraces().entries.sortedBy { if (it.key == mainThread) 0 else 1 }
        for ((thread, frames) in stacks) {
            val interesting = thread == mainThread || frames.any { it.className.startsWith("com.khumam") } ||
                thread.name.startsWith("gbaduo") || thread.name.startsWith("GLThread")
            if (!interesting) continue
            append("\"${thread.name}\" ${thread.state}\n")
            for (frame in frames.take(40)) append("    at ").append(frame).append('\n')
            append('\n')
        }
    }

    /** Android's own trace of the last hang, if the player closed the app from its dialog since the last offer. */
    private fun offerAndroidTrace() {
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = prefs.getLong(KEY_SEEN, 0L)
        val am = activity.getSystemService(ActivityManager::class.java) ?: return
        val anr = runCatching { am.getHistoricalProcessExitReasons(activity.packageName, 0, 10) }.getOrNull()
            ?.firstOrNull { it.reason == ApplicationExitInfo.REASON_ANR && it.timestamp > seen } ?: return
        prefs.edit().putLong(KEY_SEEN, anr.timestamp).apply()
        val trace = runCatching { anr.traceInputStream?.bufferedReader()?.use { it.readText() } }.getOrNull() ?: return
        val report = header("Android's trace of the hang at ${stamp(anr.timestamp)}: ${anr.description}") + appBlocks(trace)
        main.postDelayed({ share("GBADuo Vertical hang trace", report) }, 1500)
    }

    /** The app's own threads from Android's trace (it lists every thread of the process). */
    private fun appBlocks(trace: String): String {
        val blocks = trace.split("\n\n").filter { block ->
            val first = block.trimStart().lineSequence().firstOrNull().orEmpty()
            first.startsWith("\"main\"") || first.contains("gbaduo") || first.contains("GLThread") || block.contains("com.khumam")
        }
        return blocks.joinToString("\n\n").take(MAX_REPORT)
    }

    private fun header(title: String) = "$title\nDevice: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}\n\n"

    private fun share(subject: String, text: String) {
        if (activity.isFinishing || shared >= MAX_SHARES) return
        shared++
        Toast.makeText(activity, "Recorded a hang: share the report with Claude", Toast.LENGTH_LONG).show()
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, text.take(MAX_REPORT))
        runCatching { activity.startActivity(Intent.createChooser(send, subject)) }
    }

    private fun stamp(at: Long) = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(at))

    private companion object {
        const val PING_MS = 500L
        const val STALL_MS = 2000L
        const val MAX_REPORT = 90_000
        const val MAX_SHARES = 2
        const val PREFS = "stall_reports"
        const val KEY_SEEN = "anr_seen"

        fun isTestBuild(context: Context) = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }
}
