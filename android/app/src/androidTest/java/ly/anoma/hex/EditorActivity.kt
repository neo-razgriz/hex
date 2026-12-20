package ly.anoma.hex

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.EditText

/** A plain text field that takes the keyboard, for the emulator tests. Its description is how the tests find it. */
class EditorActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val editor = EditText(this).apply {
            contentDescription = "editor"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
            textSize = 24f
            setPadding(32, 120, 32, 32)
        }
        setContentView(editor)
        editor.requestFocus()
    }
}
