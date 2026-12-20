package ly.anoma.hex.typing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Hebrew's typing model (he.hextm, he.valid), built by benchmark/typing/build-hebrew-model.py. */
class HebrewModelTest {
    private val model by lazy { TypingModel.file(File("src/main/assets/typing/he.hextm"), "he") }

    @Test fun commonWordsAreThere() {
        for (word in listOf("שלום", "אני", "ישראל", "בדיקה", "לא", "תודה", "ירושלים")) assertTrue(word, model.index(word) >= 0)
    }

    @Test fun finalLettersAreTheirOwnLetters() {
        for (letter in "ךםןףץ") assertTrue("$letter", model.code(letter) != 0)
        assertTrue(model.index("שלום") >= 0 && model.index("שלומ") < 0)
    }

    @Test fun completesAndPredicts() {
        assertTrue(model.completions("של", false, model.context("")).isNotEmpty())
        assertTrue(model.nextWords(model.context("אני"), false).isNotEmpty())
    }

    @Test fun aReopenedWordOffersItselfAndItsCompletionsAndNothingElse() {
        val word = TypingWord(SpatialDecoder(model), spatial = true)
        word.reopen("של", "")
        val strip = word.strip(autocorrect = true)
        // The typed word stays first and is never replaced by a fix: space keeps what was typed.
        assertEquals(Suggestion("של", Suggestion.Kind.Typed), strip.first())
        assertTrue(strip.size > 1)
        assertTrue(strip.drop(1).all { it.kind == Suggestion.Kind.Word && it.text.startsWith("של") && it.text != "של" })
        word.reset()
        assertTrue(word.strip().isEmpty())
    }
}
