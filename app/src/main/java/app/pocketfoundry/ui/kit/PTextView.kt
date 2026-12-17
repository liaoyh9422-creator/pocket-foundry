package app.pocketfoundry.ui.kit

import android.annotation.SuppressLint
import android.content.Context
import android.widget.TextView
import app.pocketfoundry.i18n.I18n

/**
 * A TextView whose every text assignment goes through [I18n], so strings set after construction are translated too.
 * Spanned text (for example the notes made by withNote) is left for its own call site.
 */
@SuppressLint("ViewConstructor")
class PTextView(context: Context) : TextView(context) {
    override fun setText(text: CharSequence?, type: android.widget.TextView.BufferType?) {
        super.setText(I18n.tr(text), type)
    }
}
