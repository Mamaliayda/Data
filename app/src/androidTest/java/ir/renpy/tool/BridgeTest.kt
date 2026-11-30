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
    @Test fun realRenPyFixturesDecompileOnAndroid() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (!Python.isStarted()) Python.start(AndroidPlatform(context))
        for (name in listOf("question", "tutorial")) {
            val source = File(context.cacheDir, "$name.rpyc")
            val output = File(context.cacheDir, "$name.rpy")
            try {
                instrumentation.context.assets.open("$name.rpyc").use { input ->
                    source.outputStream().use { input.copyTo(it) }
                }
                val result = BridgeResult.parse(Python.getInstance().getModule("bridge").callAttr("convert", source.absolutePath).toString())
                assertTrue(result.error, result.ok)
                assertTrue(output.readText().contains("label "))
            } finally { source.delete(); output.delete() }
        }
    }
    @Test fun bridgeJsonContract() {
        val result = BridgeResult.parse("""{"ok":true,"output":"/tmp/a.rpy","log":"آزمایش","error":""}""")
        assertTrue(result.ok)
        assertEquals("آزمایش", result.log)
    }
}
