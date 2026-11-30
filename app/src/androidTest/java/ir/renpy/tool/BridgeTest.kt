package ir.renpy.tool

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BridgeTest {
    @Test fun corruptInputReturnsStructuredFailure() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (!Python.isStarted()) Python.start(AndroidPlatform(context))
        val file = File(context.cacheDir, "broken.rpyc").apply { writeText("broken") }
        try {
            val json = Python.getInstance().getModule("bridge").callAttr("convert", file.absolutePath).toString()
            val result = BridgeResult.parse(json)
            assertFalse(result.ok)
            assertTrue(result.error.isNotBlank())
        } finally { file.delete() }
    }
    @Test fun bridgeJsonContract() {
        val result = BridgeResult.parse("""{"ok":true,"output":"/tmp/a.rpy","log":"آزمایش","error":""}""")
        assertTrue(result.ok)
        assertEquals("آزمایش", result.log)
    }
}
