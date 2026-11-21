package dev.notcustom.app.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class GridMigrationTest {
    @Test
    fun keepsRowAndColumnAcrossPages() {
        // 4 columns, old stride 4*5 = 20, new stride 4*7 = 28
        assertEquals(0, migrateSlot(0, 4, 5, 7))
        assertEquals(13, migrateSlot(13, 4, 5, 7)) // page 0, row 3, col 1
        assertEquals(28 + 6, migrateSlot(20 + 6, 4, 5, 7)) // page 1, row 1, col 2
        assertEquals(-3, migrateSlot(-3, 4, 5, 7)) // dock untouched
        // default target is the current stride (9): 0.4.2 page 1 row 1 col 2 lands on page 1 of the new grid
        assertEquals(36 + 6, migrateSlot(20 + 6, 4))
    }
}
