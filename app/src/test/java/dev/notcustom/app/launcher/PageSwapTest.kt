package dev.notcustom.app.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class PageSwapTest {
    @Test
    fun swapsOnlyTheTwoPages() {
        val size = 36
        assertEquals(36 + 5, swapPageSlot(5, 0, 1, size))
        assertEquals(5, swapPageSlot(36 + 5, 0, 1, size))
        assertEquals(72 + 3, swapPageSlot(72 + 3, 0, 1, size)) // page 2 untouched
        assertEquals(-2, swapPageSlot(-2, 0, 1, size)) // dock untouched
    }
}
