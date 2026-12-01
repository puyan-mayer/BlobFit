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
        for (h in listOf(L.homeHint, L.pickerHint, L.pickerSearchHint, L.routineHint,
                L.freeSwitch, L.freeOnly, L.statsHint, L.moreThanLast, L.newHowTo, L.textHint)) fits(h, 112)
        for (n in 1..9) fits(L.setShort(n, 9), 50)
        fits(L.superset, 50)
        for (g in Group.entries) fits(L.group(g), 60)
        fits(L.bodyweightShort, 26)
        // Action line: label from x 22 must stay clear of the menu hint on the right.
        fits(L.homeWord, 120 - 22 - 8)
        for (a in listOf(L.doneWord, L.skipWord)) fits(a, 120 - 8 - Font.width(L.menuKey) - 22 - 6)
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
