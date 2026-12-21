package ly.anoma.hex

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import ly.anoma.hex.Emulator.device
import ly.anoma.hex.Emulator.string
import ly.anoma.hex.Emulator.tap
import ly.anoma.hex.Emulator.typing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The keyboard on a real (emulated) screen, driven by touch: what the JVM tests cannot see. */
@RunWith(AndroidJUnit4::class)
class KeyboardTest {
    @Test fun typesLettersAndDeletes() {
        Emulator.start()
        Emulator.openEditor()
        Emulator.type("hi")
        assertEquals("hi", Emulator.text())
        tap(string(R.string.keyboard_delete))
        assertEquals("h", Emulator.text())
        Emulator.shot("english")
    }

    @Test fun hebrewLayoutTypesHebrew() {
        Emulator.start("hebrewLayout" to true, "layout" to "he")
        Emulator.openEditor()
        Emulator.type("שלום")
        assertEquals("שלום", Emulator.text())
        Emulator.shot("hebrew")
    }

    @Test fun backspacingOverASpaceKeepsTheWordAndReopensIt() {
        Emulator.start("autocorrect" to false)
        Emulator.openEditor()
        Emulator.type("hello")
        tap(string(R.string.keyboard_space))
        assertEquals("hello ", Emulator.text())
        tap(string(R.string.keyboard_delete))
        assertEquals("hello", Emulator.text())
        Emulator.shot("reopened-word")
    }

    @Test fun emojiKeyChoiceMovesEmoji() {
        Emulator.start("emojiOnEnter" to false, "hideEmojiKey" to false)
        Emulator.openEditor()
        assertTrue("the emoji key is missing with Key chosen", Emulator.key(string(R.string.keyboard_emoji)) != null)
        typing().edit().putBoolean("emojiOnEnter", true).commit()
        assertTrue("the emoji key stayed with On Enter chosen",
            device.wait(Until.gone(By.desc(string(R.string.keyboard_emoji))), 10_000))
        Emulator.shot("emoji-on-enter")
    }

    @Test fun slidingTheSpaceBarSwitchesTheLayoutAndItsName() {
        Emulator.start("slideLayout" to true, "layout" to "en", "hebrewLayout" to true)
        Emulator.openEditor()
        val before = Emulator.spaceLabel()
        // By coordinates: the bar's label changes during the slide, which makes a found view stale.
        val bar = Emulator.key(string(R.string.keyboard_space))!!.visibleBounds
        device.swipe(bar.centerX(), bar.centerY(), bar.centerX() + bar.width() / 3, bar.centerY(), 20)
        device.waitForIdle()
        assertNotEquals("the layout did not change", "en", typing().getString("layout", null))
        assertNotEquals("the space bar still names $before", before, Emulator.spaceLabel())
        Emulator.shot("space-slide")
    }

    @Test fun switchingLayoutMidWordKeepsTheWord() {
        Emulator.start("slideLayout" to true, "layout" to "he", "hebrewLayout" to true)
        Emulator.openEditor()
        Emulator.type("שלום")
        val bar = Emulator.key(string(R.string.keyboard_space))!!.visibleBounds
        device.swipe(bar.centerX(), bar.centerY(), bar.centerX() - bar.width() / 3, bar.centerY(), 20)
        device.waitForIdle()
        Thread.sleep(600)
        Emulator.type("ab")
        Thread.sleep(600)
        Emulator.shot("mixed-word")
        val text = Emulator.text()
        assertTrue("the word was lost: \"$text\"", text.startsWith("שלום") && text.endsWith("ab"))
    }

    @Test fun themesRedrawTheKeys() {
        Emulator.start("keyColors" to true, "keyColor" to "fluent")
        Emulator.openEditor()
        Emulator.shot("theme-fluent")
        typing().edit().putString("keyColor", "contrast").commit()
        device.waitForIdle()
        Thread.sleep(1500)
        Emulator.shot("theme-contrast")
    }

    /** Not an assertion yet: it records what Android says about the vibrations so a test can later count ticks. */
    @Test fun recordsTheHapticsAndroidReports() {
        Emulator.start("haptics" to true)
        Emulator.openEditor()
        Emulator.type("ab")
        println(device.executeShellCommand("dumpsys vibrator_manager"))
        device.executeShellCommand("sh -c 'dumpsys vibrator_manager > /sdcard/Download/hex-shots/vibrator.txt'")
    }
}
