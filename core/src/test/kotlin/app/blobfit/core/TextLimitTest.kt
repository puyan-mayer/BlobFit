package app.blobfit.core

import kotlin.test.Test
import kotlin.test.assertTrue

/** Every text limit, checked in every language (the screen is 120 px wide). */
class TextLimitTest {
    private fun each(block: () -> Unit) {
        for (lang in Lang.entries) { L.lang = lang; try { block() } finally { L.lang = Lang.EN } }
    }

    private fun fits(s: String, w: Int) = assertTrue(Font.width(s) <= w, "${L.lang}: '$s' is ${Font.width(s)} px, max $w")

    @Test fun trophyTextsFit() = each {
        for (t in Trophies.all) {
            assertTrue(t.title().length <= 16, "${L.lang}: ${t.title()}")
            assertTrue(Font.wrap(t.howText().uppercase(), 104).size <= 3, "${L.lang}: ${t.howText()}")
            if (t.secret) assertTrue(Font.wrap(t.teaserText().uppercase(), 104).size <= 3, "${L.lang}: ${t.teaserText()}")
        }
    }

    @Test fun oneLineHintsFit() = each {
        for (h in listOf(L.pickerHint, L.routineHint, L.statsHint, L.newHowTo, L.textHint, L.setTeach,
                L.goldNext, L.pressToDelete, L.poundAgainClears)) fits(h, 112)
        for (n in 1..9) fits(L.setShort(n, 9), 50)
        fits(L.superset, 50)
        for (g in Group.entries) fits(L.group(g), 60)
        fits(L.bodyweightShort, 26)
    }

    /** The three soft key labels never touch each other (A1). */
    @Test fun softKeyBarsFit() = each {
        val bars = listOf(
            SoftKeys(L.skMenu, "", L.skStats), SoftKeys(L.skMenu, L.skLog, L.skDelete), SoftKeys(L.skMenu, L.pick, ""),
            SoftKeys(L.skMenu, L.skSkip, L.skUndo), SoftKeys("", L.pick, L.skBack), SoftKeys("", L.skClose, L.skStats),
            SoftKeys("", L.next, L.skDelete), SoftKeys("", L.save, L.skDelete), SoftKeys(L.skClear, L.pick, L.skDelete),
            SoftKeys(L.skMenu, L.skSwap, L.skBack), SoftKeys("", L.start, L.skBack), SoftKeys("", L.writeMail, L.skBack),
            SoftKeys("", L.backToSet, L.skBack), SoftKeys("", L.save, L.skBack),
        )
        for (b in bars) {
            val cw = if (b.center.isEmpty()) 0 else Font.width("OK ") + Font.width(b.center)
            val c0 = (120 - cw) / 2
            val leftEnd = if (b.left.isEmpty()) 0 else 2 + Font.width(b.left)
            val rightStart = if (b.right.isEmpty()) 120 else 118 - Font.width(b.right)
            val ok = if (cw == 0) leftEnd + 4 <= rightStart else leftEnd + 3 <= c0 && c0 + cw + 3 <= rightStart
            assertTrue(ok, "${L.lang}: bar '${b.left}' '${b.center}' '${b.right}' overlaps")
        }
    }

    @Test fun safetyAndToastsFit() = each {
        assertTrue(Font.wrap(L.safetyText, 104).size <= 11, "${L.lang}: safety note")
        for (t in listOf(L.backupTooNew, L.notBackup, L.backupRestored)) assertTrue(Font.wrap(t, 104).size <= 2, "${L.lang}: $t")
        assertTrue(Font.wrap(L.restoreBody, 104).size <= 7)
    }

    @Test fun formsAndStagesFitTheHomeLine() = each {
        for (s in Stage.entries) for (f in Form.entries) fits(L.stage(s) + " ${Font.DOT} " + L.form(f), 104)
    }
}
