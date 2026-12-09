package perf

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import leakcanary.AppWatcher
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** An object that is leaked ON PURPOSE, so the report can prove LeakCanary is active in this app. */
class PerfDeliberateLeak { val payload = ByteArray(64 * 1024) }

/**
 * POSITIVE CONTROL, added to every app's test run: one deliberate leak, one disk write on the main
 * thread and one 300 ms main-thread stall. If the report shows all three, every probe is working,
 * and a "0" for the app itself really means nothing was found. These items are labelled
 * "self-check" in the report and never counted against the app.
 */
@RunWith(AndroidJUnit4::class)
class PerfToolSelfCheckTest {
    companion object { val keepAlive = mutableListOf<Any>() }

    @Test fun selfCheck_deliberateLeak_mainThreadDiskWrite_and300msStall() {
        val instr = InstrumentationRegistry.getInstrumentation()
        val leak = PerfDeliberateLeak()
        keepAlive += leak                                                  // never released
        instr.runOnMainSync {
            AppWatcher.objectWatcher.expectWeaklyReachable(leak, "perf self-check: deliberately leaked")
            File(instr.targetContext.filesDir, "perf-selfcheck.txt").writeText("disk write on the main thread")
            Thread.sleep(300)                                              // a UI hang the Looper monitor must see
        }
    }
}
