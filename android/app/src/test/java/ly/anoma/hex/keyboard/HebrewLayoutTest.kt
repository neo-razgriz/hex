package ly.anoma.hex.keyboard

import ly.anoma.hex.speech.DictationLanguage
import ly.anoma.hex.speech.Spoken
import ly.anoma.hex.speech.typingLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Labs › Keyboard › Hebrew layout: the standard Israeli keys, typed as tapped, with Western digits and no typing model. */
class HebrewLayoutTest {
    private fun page(symbols: Boolean = false, numberRow: Boolean = false) =
        KeyboardPage(Spoken.Hebrew, symbols, more = false, shifted = false, locked = false, enter = EnterKey(null, 0),
            kind = FieldKind.Text, numberRow = numberRow)

    @Test fun hebrewIsALabLayoutThatTypesAsTapped() {
        assertFalse(Spoken.Hebrew in Spoken.available())
        assertFalse(Spoken.Hebrew in Spoken.available(arabicLayout = true))
        assertTrue(Spoken.Hebrew in Spoken.available(hebrewLayout = true))
        assertEquals(Spoken.entries - Spoken.Arabic, Spoken.available(hebrewLayout = true))
        assertEquals(Spoken.entries, Spoken.available(arabicLayout = true, hebrewLayout = true))
        assertEquals(Spoken.Hebrew, Spoken.matching("he"))
        // Android still reports Hebrew as "iw".
        assertEquals(Spoken.Hebrew, Spoken.matching("iw"))
        // Hebrew has a typing model (Wikipedia and OpenSubtitles words, benchmark/typing/build-hebrew-model.py).
        assertTrue(Spoken.Hebrew.hasModel)
        assertEquals(Spoken.Hebrew, typingLayout(Spoken.Hebrew, DictationLanguage.English))
        assertEquals(Spoken.Hebrew, typingLayout(null, DictationLanguage.Hebrew))
    }

    @Test fun eachLabLayoutFollowsItsOwnSwitch() {
        assertFalse(Spoken.enabled(Spoken.Hebrew, arabicLayout = true, hebrewLayout = false))
        assertFalse(Spoken.enabled(Spoken.Arabic, arabicLayout = false, hebrewLayout = true))
        assertTrue(Spoken.enabled(Spoken.Hebrew, arabicLayout = false, hebrewLayout = true))
        assertTrue(Spoken.enabled(Spoken.English, arabicLayout = false, hebrewLayout = false))
    }

    @Test fun israeliRowsWithEveryLetterAndFinalForm() {
        val hebrew = page()
        assertEquals(listOf("'קראטוןםפ", "שדגכעיחלךף", "זסבהנמצתץ"), hebrew.lines)
        // The apostrophe, the 22 letters and the 5 final forms, each once.
        val all = hebrew.lines.joinToString("")
        assertEquals(28, all.length)
        assertEquals(28, all.toSet().size)
        assertEquals("'אבגדהוזחטיכלמנסעפצקרשת".toSet() + "ךםןףץ".toSet(), all.toSet())
        // Row 1 has nine keys and is centred. Row 2 is the widest at ten, so row 3's nine leave one key for delete.
        assertEquals(0.5f, KeyboardMetrics.sideWidth(hebrew, hebrew.lines))
    }

    @Test fun thereIsNoShiftKeyOnTheLettersAndDeleteTakesItsPlace() {
        val letters = page()
        assertFalse(letters.hasShift)
        assertEquals(0f, KeyboardMetrics.leftWidth(letters, letters.lines))
        assertEquals(1f, KeyboardMetrics.rightWidth(letters, letters.lines))
        // Nine letters and delete fill the ten cells, each letter as wide as row 2's.
        val columns = KeyboardMetrics.columns(letters.lines).toFloat()
        assertEquals(1f, (columns - 0f - 1f) / letters.lines[2].length, 0.0001f)
        // The symbol pages keep their page switch, and every other layout its shift.
        assertTrue(page(symbols = true).hasShift)
        assertEquals(1.5f, KeyboardMetrics.leftWidth(page(symbols = true), page(symbols = true).lines))
        val english = KeyboardPage(Spoken.English, symbols = false, more = false, shifted = false, locked = false,
            enter = EnterKey(null, 0), kind = FieldKind.Text)
        assertTrue(english.hasShift)
        assertEquals(KeyboardMetrics.sideWidth(english, english.lines), KeyboardMetrics.leftWidth(english, english.lines))
    }

    @Test fun swiftKeysDigitsAndSymbolsSitAboveTheLetters() {
        val letters = page()
        // Row 1: 1 to 9 over the apostrophe and ק ר א ט ו ן ם פ.
        assertEquals("123456789", (0 until 9).map { letters.hint(0, it) }.joinToString(""))
        // Row 2: @ # & * on ש ד ג כ, ( ) on ל ך and 0 on ף. ע י ח have none.
        assertEquals(listOf('@', '#', '&', '*', null, null, null, '(', ')', '0'), (0 until 10).map { letters.hint(1, it) })
        // Row 3: _ ₪ " : ; + - = / on ז ס ב ה נ מ צ ת ץ.
        assertEquals("_₪\":;+-=/", (0 until 9).map { letters.hint(2, it) }.joinToString(""))
        // A hint is what holding the key types first.
        assertEquals(listOf("₪"), LetterFeedback.holds('ס', "he", letters.hint(2, 1)))
        assertEquals(listOf("2"), LetterFeedback.holds('ק', "he", letters.hint(0, 1)))
        // With the number row on, its digits are not drawn twice, but the symbols stay.
        val withRow = page(numberRow = true)
        assertNull(withRow.hint(0, 0))
        assertNull(withRow.hint(1, 9))
        assertEquals('@', withRow.hint(1, 0))
    }

    @Test fun digitsAndPunctuationAreTheLatinOnes() {
        val letters = page()
        assertEquals(KeyboardLetters.DIGITS, letters.digitSet)
        assertEquals(KeyboardLetters.DIGITS, page(numberRow = true).digits)
        assertEquals(KeyboardLetters.DIGITS, page(symbols = true).lines[0])
        assertEquals(",", letters.commaText)
        assertEquals(".", letters.periodText)
    }

    @Test fun hebrewLettersHoldNothingButTheApostropheHoldsGeresh() {
        assertEquals(listOf("'", "׳", "״"), LetterFeedback.options('\'', "he"))
        assertEquals(emptyList<String>(), LetterFeedback.options('ש', "he"))
        assertEquals(listOf("1", "'", "׳", "״"), LetterFeedback.holds('\'', "he", page().hint(0, 0)))
        assertEquals(emptyList<String>(), LetterFeedback.holds('ע', "he", page().hint(1, 4)))
    }
}
