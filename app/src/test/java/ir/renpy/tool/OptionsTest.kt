package ir.renpy.tool

import org.junit.Assert.*
import org.junit.Test

class OptionsTest {
    @Test fun defaultsDoNotOverwriteUserFiles() {
        val options = Options()
        assertFalse(options.overwrite)
        assertFalse(options.harder)
        assertTrue(options.translations)
        assertTrue(options.initOffset)
    }
    @Test fun progressStartsEmpty() {
        val progress = Progress()
        assertFalse(progress.running)
        assertEquals(0, progress.failed)
        assertTrue(progress.results.isEmpty())
    }
}
