package com.khumam.gbaduo.player

import android.app.Activity
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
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

    /**
     * The game screen was created: says on screen (test builds) whether it is a recreation and, if so, what changed
     * in the configuration since the last one, since every start re-reads the ROM.
     */
    fun noteCreated(recreated: Boolean, config: Configuration) {
        if (!isTestBuild(activity)) return
        val before = lastConfig
        val changed = before?.let { describeDiff(it.diff(config)) }
        val gap = lastDestroyedAt.takeIf { it > 0 }?.let { SystemClock.uptimeMillis() - it }
        val note = when {
            before == null -> null
            recreated -> "Game screen recreated by Android after ${lastDestroyReason}; changed: ${changed ?: "nothing"}"
            else -> "Game screen opened again (${gap ?: "?"} ms after the last closed, ${lastDestroyReason}); changed: ${changed ?: "nothing"}"
        }
        lastConfig = Configuration(config)
        if (note != null) {
            history.add("${stamp(System.currentTimeMillis())} $note")
            Toast.makeText(activity, note, Toast.LENGTH_LONG).show()
        }
    }

    fun noteDestroyed(changingConfigurations: Boolean, finishing: Boolean) {
        lastDestroyedAt = SystemClock.uptimeMillis()
        lastDestroyReason = when {
            changingConfigurations -> "a configuration change"
            finishing -> "it was closed"
            else -> "Android destroyed it"
        }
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
                val report = header("Stall of about $stalledFor ms") + historyText() + samples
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
        val report = header("Android's trace of the hang at ${stamp(anr.timestamp)}: ${anr.description}") + historyText() + appBlocks(trace)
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

    private fun historyText() = if (history.isEmpty()) "" else "Game screen starts:\n" + history.joinToString("\n") + "\n\n"

    private fun stamp(at: Long) = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(at))

    private companion object {
        const val PING_MS = 500L
        const val STALL_MS = 2000L
        const val MAX_REPORT = 90_000
        const val MAX_SHARES = 2
        const val PREFS = "stall_reports"
        const val KEY_SEEN = "anr_seen"

        // Across game-screen instances (one process).
        @Volatile var lastConfig: Configuration? = null
        @Volatile var lastDestroyedAt = 0L
        @Volatile var lastDestroyReason = "nothing yet"
        val history = java.util.Collections.synchronizedList(mutableListOf<String>())

        private val CONFIG_NAMES = listOf(
            ActivityInfo.CONFIG_MCC to "mcc", ActivityInfo.CONFIG_MNC to "mnc", ActivityInfo.CONFIG_LOCALE to "locale",
            ActivityInfo.CONFIG_TOUCHSCREEN to "touchscreen", ActivityInfo.CONFIG_KEYBOARD to "keyboard",
            ActivityInfo.CONFIG_KEYBOARD_HIDDEN to "keyboardHidden", ActivityInfo.CONFIG_NAVIGATION to "navigation",
            ActivityInfo.CONFIG_ORIENTATION to "orientation", ActivityInfo.CONFIG_SCREEN_LAYOUT to "screenLayout",
            ActivityInfo.CONFIG_UI_MODE to "uiMode", ActivityInfo.CONFIG_SCREEN_SIZE to "screenSize",
            ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE to "smallestScreenSize", ActivityInfo.CONFIG_DENSITY to "density",
            ActivityInfo.CONFIG_LAYOUT_DIRECTION to "layoutDirection", ActivityInfo.CONFIG_COLOR_MODE to "colorMode",
            ActivityInfo.CONFIG_FONT_SCALE to "fontScale", ActivityInfo.CONFIG_FONT_WEIGHT_ADJUSTMENT to "fontWeightAdjust",
        )

        fun describeDiff(diff: Int): String? {
            if (diff == 0) return null
            val names = CONFIG_NAMES.filter { diff and it.first != 0 }.map { it.second }
            val rest = diff and CONFIG_NAMES.fold(0) { acc, p -> acc or p.first }.inv()
            return (names + listOfNotNull(if (rest != 0) "0x" + Integer.toHexString(rest) else null)).joinToString(", ")
        }

        fun isTestBuild(context: Context) = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }
}
