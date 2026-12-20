package ly.anoma.hex.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** The High contrast key colours: every label on its key is far above WCAG AA's 4.5:1, in the light and the dark set. */
class HighContrastTest {
    private fun channel(c: Int): Double = (c / 255.0).let { if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
    private fun luminance(rgb: Int) = 0.2126 * channel(rgb shr 16 and 0xFF) + 0.7152 * channel(rgb shr 8 and 0xFF) + 0.0722 * channel(rgb and 0xFF)
    private fun ratio(a: Int, b: Int) = (maxOf(luminance(a), luminance(b)) + 0.05) / (minOf(luminance(a), luminance(b)) + 0.05)

    @Test fun bothSetsKeepEveryLabelAndPressedKeyAboveSevenToOne() {
        val light = KeyColor.HighContrast.keys!!
        val dark = assertNotNull(KeyColor.HighContrast.nightKeys).let { KeyColor.HighContrast.nightKeys!! }
        for (set in listOf(light, dark)) {
            assertTrue(ratio(set.ink, set.keyFill) > 7.0)
            assertTrue(ratio(set.ink, set.keyPressedFill) > 7.0)
            assertTrue(ratio(set.ink, set.accentSelectFill) > 7.0)
            // The action key always carries a white symbol.
            assertTrue(ratio(0xFFFFFFFF.toInt(), set.actionFill) > 7.0)
        }
        assertEquals(0xFF000000.toInt(), light.keyFill)
        assertEquals(0xFFFFFFFF.toInt(), dark.keyFill)
    }

    @Test fun onlyTheAdaptiveThemesHaveASeparateDarkSet() {
        assertEquals(setOf(KeyColor.HighContrast, KeyColor.FluentAdaptive), KeyColor.entries.filter { it.nightKeys != null }.toSet())
        assertEquals(KeyColor.HighContrast, KeyColor.of("contrast"))
        assertEquals(KeyColor.FluentAdaptive, KeyColor.of("fluent"))
    }

    @Test fun fluentAdaptiveIsSwiftKeysFlatGreyInDarkAndReadableInBoth() {
        val light = KeyColor.FluentAdaptive.keys!!
        val dark = KeyColor.FluentAdaptive.nightKeys!!
        assertEquals(0xFF222222.toInt(), dark.keyFill)
        for (set in listOf(light, dark)) {
            assertTrue(ratio(set.ink, set.keyFill) > 7.0)
            assertTrue(ratio(set.ink, set.keyPressedFill) > 4.5)
        }
    }
}
