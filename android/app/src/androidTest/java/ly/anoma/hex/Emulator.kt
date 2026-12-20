package ly.anoma.hex

import android.content.Context
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull

/** What the emulator tests share: Hex as the phone's keyboard, the text field, keys found by what TalkBack calls them, and screenshots. */
object Emulator {
    private const val IME = "ly.anoma.hex/.keyboard.HexKeyboard"
    private const val SHOTS = "/sdcard/Download/hex-shots"
    private const val WAIT = 15_000L
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    val device: UiDevice get() = UiDevice.getInstance(instrumentation)
    /** The app under test: the keyboard runs in this process, so its preferences are written here and read there. */
    val app: Context get() = instrumentation.targetContext

    fun string(id: Int): String = app.getString(id)
    fun typing() = app.getSharedPreferences("typing", Context.MODE_PRIVATE)

    /** Every setting back to the default, then Hex chosen as the keyboard (an emulator has a hardware keyboard, which hides it unless told not to). */
    fun start(vararg settings: Pair<String, Any>) {
        val edit = typing().edit().clear()
        edit.putBoolean("autoCapitalize", false)
        for ((key, value) in settings) when (value) {
            is Boolean -> edit.putBoolean(key, value)
            is String -> edit.putString(key, value)
            else -> error("unsupported setting $key")
        }
        edit.commit()
        device.executeShellCommand("settings put secure show_ime_with_hard_keyboard 1")
        device.executeShellCommand("ime enable $IME")
        device.executeShellCommand("ime set $IME")
        device.executeShellCommand("mkdir -p $SHOTS")
    }

    /** Opens the text field and waits for the keyboard. */
    fun openEditor(): UiObject2 {
        // A fresh emulator is slow and sometimes shows a system dialog first: try again a few times, and keep a picture if it fails.
        var field: UiObject2? = null
        for (attempt in 1..3) {
            device.pressHome()
            val intent = Intent().setClassName(instrumentation.context.packageName, "ly.anoma.hex.EditorActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            instrumentation.context.startActivity(intent)
            field = device.wait(Until.findObject(By.desc("editor")), WAIT * 2)
            if (field != null) break
            shot("editor-missing-$attempt")
            device.findObject(By.text("Wait"))?.click()
            device.findObject(By.text("Close app"))?.click()
        }
        assertNotNull("the text field did not open", field)
        field!!.click()
        assertNotNull("the keyboard did not show", device.wait(Until.findObject(By.desc(string(R.string.keyboard_space))), WAIT * 2))
        return field
    }

    fun text(): String = device.findObject(By.desc("editor")).text.orEmpty()

    fun key(description: String): UiObject2? = device.wait(Until.findObject(By.desc(description)), WAIT)
    fun tap(description: String) { (key(description) ?: error("no key \"$description\" on the keyboard")).click(); device.waitForIdle() }
    fun type(letters: String) = letters.forEach { tap(it.toString()) }

    /** The name shown on the space bar: the dictation language, between arrows when a slide switches layouts. */
    fun spaceLabel(): String = key(string(R.string.keyboard_space))!!.findObject(By.clazz("android.widget.TextView"))?.text.orEmpty()

    /** A screenshot of the whole screen, kept for the person reading the run (CI uploads /sdcard/Download/hex-shots). */
    fun shot(name: String) { device.executeShellCommand("screencap -p $SHOTS/$name.png") }
}
