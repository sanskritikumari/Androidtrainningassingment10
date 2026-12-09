package perf

import android.app.Instrumentation
import android.os.Build
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.StrictMode
import android.os.SystemClock
import android.os.strictmode.Violation
import android.util.Log
import android.util.Printer
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.services.storage.TestStorage
import leakcanary.LeakAssertions
import leakcanary.NoLeakAssertionFailedError
import leakcanary.TestDescriptionHolder
import org.json.JSONArray
import org.json.JSONObject
import org.junit.runner.Description
import org.junit.runner.Result
import org.junit.runner.notification.Failure
import org.junit.runner.notification.RunListener
import org.junit.runners.model.Statement
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors

/**
 * Attached to EVERY app's existing instrumented tests (through perf.init.gradle, no app code changed).
 * While the tests drive the real app it measures:
 *  - memory leaks:      LeakCanary heap analysis after every test
 *  - main-thread abuse: StrictMode (disk / network / slow calls on the UI thread, leaked closeables…)
 *  - UI hangs:          the duration of every message the main Looper dispatches
 *  - jank:              dumpsys gfxinfo frame statistics for the whole run
 *  - memory/threads:    dumpsys meminfo + the app's thread inventory at start and end (thread leaks)
 * Results: TestStorage perf/perf-results.json (pulled by CI into the report).
 */
class PerfRunListener : RunListener() {

    private val instr: Instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val pkg: String get() = instr.targetContext.packageName
    /** Code namespace (com.example.xxx), so a ".free.debug" applicationId still matches app frames. */
    private val codePrefix: String get() = pkg.split('.').take(3).joinToString(".")

    @Volatile private var currentTest = "(before first test)"
    private val violations = ConcurrentLinkedQueue<JSONObject>()
    private val leaks = ConcurrentLinkedQueue<JSONObject>()
    private val leakChecks = ConcurrentLinkedQueue<JSONObject>()
    private val testResults = ConcurrentLinkedQueue<JSONObject>()
    private val monitor = MainLooperMonitor { currentTest }
    private var threadsAtStart: Map<String, Int> = emptyMap()
    private var runStart = 0L
    private var testStart = 0L
    private var testFailed = false

    // ------------------------------------------------------------------ run start: install the probes
    override fun testRunStarted(description: Description) {
        runStart = SystemClock.uptimeMillis()
        shell("dumpsys gfxinfo $pkg reset")
        threadsAtStart = threadInventory()
        val executor = Executors.newSingleThreadExecutor { Thread(it, "perf-strictmode") }
        if (Build.VERSION.SDK_INT >= 28) {
            instr.runOnMainSync {
                StrictMode.setThreadPolicy(
                    StrictMode.ThreadPolicy.Builder().detectAll()
                        .penaltyListener(executor) { v -> record("main-thread", v) }.build()
                )
            }
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectActivityLeaks().detectLeakedClosableObjects().detectLeakedRegistrationObjects()
                    .detectLeakedSqlLiteObjects().detectFileUriExposure()
                    .penaltyListener(executor) { v -> record("vm", v) }.build()
            )
        }
        instr.runOnMainSync { Looper.getMainLooper().setMessageLogging(monitor) }
        Log.i(TAG, "probes installed for $pkg")
    }

    override fun testStarted(description: Description) {
        currentTest = "${description.className.substringAfterLast('.')}.${description.methodName}"
        testStart = SystemClock.uptimeMillis()
        testFailed = false
    }

    override fun testFailure(failure: Failure) { testFailed = true }

    // ------------------------------------------------------------------ after every test: leak check
    override fun testFinished(description: Description) {
        testResults += JSONObject().put("test", currentTest).put("passed", !testFailed)
            .put("ms", SystemClock.uptimeMillis() - testStart)
        val t0 = SystemClock.uptimeMillis()
        val check = JSONObject().put("test", currentTest)
        try {
            // LeakCanary needs the test description in a holder; we are outside the test's rules here.
            TestDescriptionHolder.apply(object : Statement() {
                override fun evaluate() = LeakAssertions.assertNoLeaks(description.methodName ?: "test")
            }, description).evaluate()
            check.put("result", "no leaks")
        } catch (e: NoLeakAssertionFailedError) {
            val analysis = e.heapAnalysis
            check.put("result", "LEAKS").put("heapDumpMs", analysis.analysisDurationMillis)
            analysis.applicationLeaks.forEach { leaks += leakJson("application", it.shortDescription, it.signature, it.leakTraces.size, it.totalRetainedHeapByteSize, it.leakTraces.firstOrNull()?.toSimplePathString()) }
            analysis.libraryLeaks.forEach { leaks += leakJson("library", it.shortDescription, it.signature, it.leakTraces.size, it.totalRetainedHeapByteSize, it.leakTraces.firstOrNull()?.toSimplePathString()) }
        } catch (t: Throwable) {
            check.put("result", "check failed: ${t.javaClass.simpleName}: ${t.message?.take(200)}")
        }
        leakChecks += check.put("checkMs", SystemClock.uptimeMillis() - t0)
    }

    private fun leakJson(kind: String, short: String, signature: String, traces: Int, retained: Int?, path: String?) =
        JSONObject().put("test", currentTest).put("kind", kind).put("description", short).put("signature", signature)
            .put("instances", traces).put("retainedBytes", retained ?: -1).put("path", path ?: "")

    // ------------------------------------------------------------------ StrictMode violations
    private fun record(policy: String, v: Violation) {
        val frames = v.stackTrace
        fun isTestClass(c: String) = c.startsWith("perf.") || c.substringAfterLast('.').substringBefore('$').endsWith("Test")
        val testFrame = frames.firstOrNull { isTestClass(it.className) }
        val infraFrame = frames.firstOrNull { it.className.startsWith("androidx.test.") }
        val appFrame = frames.firstOrNull { it.className.startsWith(codePrefix) && !isTestClass(it.className) }
        violations += JSONObject()
            .put("policy", policy)
            .put("type", v.javaClass.simpleName)
            .put("test", currentTest)
            .put("source", when {
                testFrame != null && (appFrame == null || frames.indexOf(testFrame) < frames.indexOf(appFrame)) ->
                    "test code: ${testFrame.className.substringAfterLast('.')}.${testFrame.methodName}"
                appFrame != null -> "app: ${appFrame.className.removePrefix("$codePrefix.")}.${appFrame.methodName}:${appFrame.lineNumber}"
                infraFrame != null -> "test infrastructure: ${infraFrame.className.substringAfterLast('.')}.${infraFrame.methodName}"
                else -> "framework/library: " + (frames.firstOrNull { !it.className.startsWith("android.") && !it.className.startsWith("java.") && !it.className.startsWith("libcore.") && !it.className.startsWith("dalvik.") && !it.className.startsWith("com.android.") }?.let { "${it.className}.${it.methodName}" } ?: frames.getOrNull(0)?.toString() ?: "?")
            })
            .put("message", (v.message ?: "").take(160))
    }

    // ------------------------------------------------------------------ run end: collect + write
    override fun testRunFinished(result: Result) {
        instr.runOnMainSync { Looper.getMainLooper().setMessageLogging(null) }
        val json = JSONObject()
            .put("package", pkg)
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL} API ${Build.VERSION.SDK_INT}")
            .put("runMs", SystemClock.uptimeMillis() - runStart)
            .put("tests", JSONArray(testResults.toList()))
            .put("leakChecks", JSONArray(leakChecks.toList()))
            .put("leaks", JSONArray(leaks.toList()))
            .put("strictMode", JSONArray(violations.toList()))
            .put("mainLooper", monitor.toJson())
            .put("gfxinfo", parseKeyValues(shell("dumpsys gfxinfo $pkg")))
            .put("meminfo", parseMeminfo(shell("dumpsys meminfo $pkg")))
            .put("threadsAtStart", JSONObject(threadsAtStart as Map<*, *>))
            .put("threadsAtEnd", JSONObject(threadInventory() as Map<*, *>))
        val text = json.toString(2)
        runCatching { TestStorage().openOutputFile("perf/perf-results.json").use { it.write(text.toByteArray()) } }
            .onFailure { Log.e(TAG, "could not write results", it) }
        Log.i(TAG, "perf results written (${text.length} chars)")
    }

    // ------------------------------------------------------------------ helpers
    private fun shell(cmd: String): String = runCatching {
        ParcelFileDescriptor.AutoCloseInputStream(instr.uiAutomation.executeShellCommand(cmd)).use { it.readBytes().decodeToString() }
    }.getOrDefault("")

    /** Thread names of THIS process (the app + test code share it), with numbers collapsed: pool-3-thread-1 → pool-#-thread-#. */
    private fun threadInventory(): Map<String, Int> =
        (File("/proc/self/task").listFiles() ?: emptyArray())
            .mapNotNull { runCatching { File(it, "comm").readText().trim() }.getOrNull() }
            .groupingBy { it.replace(Regex("\\d+"), "#") }.eachCount()
            .toSortedMap()

    private fun parseKeyValues(text: String): JSONObject {
        val o = JSONObject()
        val keys = listOf("Total frames rendered", "Janky frames", "50th percentile", "90th percentile", "95th percentile",
            "99th percentile", "Number Missed Vsync", "Number High input latency", "Number Slow UI thread",
            "Number Slow bitmap uploads", "Number Slow issue draw commands", "Number Frame deadline missed")
        text.lines().forEach { line ->
            val k = keys.firstOrNull { line.trim().startsWith("$it:") } ?: return@forEach
            if (!o.has(k)) o.put(k, line.substringAfter(':').trim())
        }
        return o
    }

    private fun parseMeminfo(text: String): JSONObject {
        val o = JSONObject()
        fun grab(label: String, regex: String) { Regex(regex).find(text)?.groupValues?.get(1)?.let { o.put(label, it.toLong()) } }
        grab("totalPssKb", """TOTAL PSS:\s+(\d+)""")
        if (!o.has("totalPssKb")) grab("totalPssKb", """\n\s*TOTAL\s+(\d+)""")
        grab("javaHeapKb", """Java Heap:\s+(\d+)""")
        grab("nativeHeapKb", """Native Heap:\s+(\d+)""")
        grab("graphicsKb", """Graphics:\s+(\d+)""")
        grab("views", """Views:\s+(\d+)""")
        grab("viewRootImpl", """ViewRootImpl:\s+(\d+)""")
        grab("appContexts", """AppContexts:\s+(\d+)""")
        grab("activities", """Activities:\s+(\d+)""")
        return o
    }

    companion object { const val TAG = "PerfRunListener" }
}

/**
 * Looper.setMessageLogging receives ">>>>> Dispatching …" before and "<<<<< Finished …" after every
 * message on the main thread: the time between them is how long the UI thread was busy.
 */
class MainLooperMonitor(private val testName: () -> String) : Printer {
    private var start = 0L
    private var what = ""
    private var count = 0L
    private var totalBusy = 0L
    private var espressoCount = 0L
    private var espressoMax = 0L
    private var espressoOver700 = 0
    private val buckets = linkedMapOf("over16ms" to 0, "over100ms" to 0, "over250ms" to 0, "over700ms" to 0, "over5s" to 0)
    private val longest = mutableListOf<Triple<Long, String, String>>()   // ms, test, message
    private val perTestMax = linkedMapOf<String, Long>()

    override fun println(x: String) {
        if (x.startsWith(">>>>>")) { start = SystemClock.uptimeMillis(); what = x }
        else if (x.startsWith("<<<<<") && start > 0) {
            val ms = SystemClock.uptimeMillis() - start
            if (what.contains("androidx.test.espresso")) {          // Espresso action incl. its nested idling loop
                espressoCount++; if (ms > espressoMax) espressoMax = ms
                if (ms > 700) espressoOver700++
                start = 0; return
            }
            count++; totalBusy += ms
            if (ms > 16) buckets["over16ms"] = buckets["over16ms"]!! + 1
            if (ms > 100) buckets["over100ms"] = buckets["over100ms"]!! + 1
            if (ms > 250) buckets["over250ms"] = buckets["over250ms"]!! + 1
            if (ms > 700) buckets["over700ms"] = buckets["over700ms"]!! + 1
            if (ms > 5000) buckets["over5s"] = buckets["over5s"]!! + 1
            val test = testName()
            if (ms > (perTestMax[test] ?: -1)) perTestMax[test] = ms
            if (ms > 100) {
                longest += Triple(ms, test, describe(what))
                longest.sortByDescending { it.first }
                if (longest.size > 15) longest.removeAt(longest.size - 1)
            }
            start = 0
        }
    }

    /** ">>>>> Dispatching to Handler (android.view.Choreographer$FrameHandler) {…} android.view.Choreographer$FrameDisplayEventReceiver@…: 0" */
    private fun describe(s: String): String {
        val handler = s.substringAfter("Handler (", "").substringBefore(")")
        val callback = s.substringAfter("} ", "").substringBefore("@").substringBefore(":").trim()
        return "$handler ${if (callback.isNotEmpty() && callback != "null") "→ $callback" else ""}".trim().take(140)
    }

    fun toJson(): JSONObject = JSONObject()
        .put("messages", count)
        .put("busyMs", totalBusy)
        .put("buckets", JSONObject(buckets as Map<*, *>))
        .put("longest", JSONArray(longest.map { JSONObject().put("ms", it.first).put("test", it.second).put("message", it.third) }))
        .put("maxPerTest", JSONObject(perTestMax as Map<*, *>))
        .put("espresso", JSONObject().put("messages", espressoCount).put("maxMs", espressoMax).put("over700ms", espressoOver700))
}
