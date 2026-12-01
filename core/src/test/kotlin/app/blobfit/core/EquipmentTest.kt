package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EquipmentTest {
    @Test fun everySceneLoadsWithTwoFrames() {
        val all = Equipment.all()
        assertEquals(90, all.size)
        for (s in all) {
            assertEquals(2, s.frames.size, s.id)
            assertEquals(60 * 40, s.frames[0].back.size, s.id)
            assertNotNull(Equipment.anim(s, Anims["idle"]))
        }
        for (ex in Library.builtIn) assertTrue(Equipment.of(ex.id) != null, "no scene for ${ex.id}")
    }

    @Test fun stackFollowsKg() {
        assertEquals(1, Equipment.stackSel(0))
        assertEquals(1, Equipment.stackSel(15))
        assertEquals(2, Equipment.stackSel(16))
        assertEquals(7, Equipment.stackSel(500))
    }

    @Test fun hornPlatesInnerToOuter() {
        // 140 kg: 70 per side = 20+20+20+10.
        assertEquals(4, Equipment.hornPlates(140).size)
        assertEquals(listOf(9, 9, 9, 7), Equipment.hornPlates(140).map { it.second })
        assertEquals(0, Equipment.hornPlates(0).size)
        assertTrue(Equipment.hornPlates(1000).size <= 4)
    }
}
