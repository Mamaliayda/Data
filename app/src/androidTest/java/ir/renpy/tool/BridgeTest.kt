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
    @Test fun compileDecompileSwitchOnAndroid() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (!Python.isStarted()) Python.start(AndroidPlatform(context))
        val bridge = Python.getInstance().getModule("bridge")
        val source = File(context.cacheDir, "compile-test.rpy")
        val compiled = File(context.cacheDir, "compile-test.rpyc")
        try {
            repeat(2) {
                source.writeText("define e = Character(\"E\")\nlabel start:\n    window show\n    e \"Hello\"\n    return\n")
                val result = BridgeResult.parse(bridge.callAttr("compile_file", source.absolutePath).toString())
                assertTrue(result.error, result.ok)
                val decoded = BridgeResult.parse(bridge.callAttr("convert", compiled.absolutePath).toString())
                assertTrue(decoded.error, decoded.ok)
                assertTrue(source.readText().contains("label start:"))
            }
            source.writeText("label broken\n")
            assertFalse(BridgeResult.parse(bridge.callAttr("compile_file", source.absolutePath).toString()).ok)
        } finally { source.delete(); compiled.delete() }
    }
    @Test fun standardScreenCompilesOnAndroid() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (!Python.isStarted()) Python.start(AndroidPlatform(context))
        val bridge = Python.getInstance().getModule("bridge")
        val source = File(context.cacheDir, "x-menus.rpy")
        val compiled = File(context.cacheDir, "x-menus.rpyc")
        try {
            instrumentation.context.assets.open("screen-menus.rpy").use { input ->
                source.outputStream().use { input.copyTo(it) }
            }
            source.appendText("\nlabel probe:\n    show screen regression_menu(items=[1, 2])\n    hide screen regression_menu\n    call screen expression \"regression_menu\" pass (items=[1, 2])\n    return\n")
            val result = BridgeResult.parse(bridge.callAttr("compile_file", source.absolutePath, "8.3.7", "x-menus.rpy").toString())
            assertTrue(result.error, result.ok)
            assertTrue(compiled.length() > 100)
            val decoded = BridgeResult.parse(bridge.callAttr("convert", compiled.absolutePath).toString())
            assertTrue(decoded.error, decoded.ok)
            assertTrue(source.readText().contains("screen regression_menu"))
            assertTrue(source.readText().contains("call screen"))
        } finally { source.delete(); compiled.delete() }
    }
    @Test fun bridgeJsonContract() {
        val result = BridgeResult.parse("""{"ok":true,"output":"/tmp/a.rpy","log":"آزمایش","error":""}""")
        assertTrue(result.ok)
        assertEquals("آزمایش", result.log)
    }
}
