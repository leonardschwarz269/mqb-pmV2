package com.mqbcoding.stats

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.preference.ListPreference
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.TextView

/**
 * Drop-in replacement for the legacy com.austingreco.imagelistpreference.ImageListPreference
 * without external dead dependencies. Supports app:ilp_entryImages, ilp_backgroundTint, ilp_tint.
 */
class IconListPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ListPreference(context, attrs) {

    private var imageResIds: IntArray = IntArray(0)
    private var bgTintColor: Int = Color.TRANSPARENT

    init {
        if (attrs != null) {
            val ta = context.obtainStyledAttributes(attrs, R.styleable.ImageListPreference)
            val arrayResId = ta.getResourceId(R.styleable.ImageListPreference_ilp_entryImages, 0)
            bgTintColor = ta.getColor(R.styleable.ImageListPreference_ilp_backgroundTint, Color.TRANSPARENT)
            ta.recycle()

            if (arrayResId != 0) {
                val drawables = context.resources.obtainTypedArray(arrayResId)
                imageResIds = IntArray(drawables.length()) { i -> drawables.getResourceId(i, 0) }
                drawables.recycle()
            }
        }
    }

    override fun onPrepareDialogBuilder(builder: AlertDialog.Builder) {
        val currentIndex = findIndexOfValue(value)
        val entryList = entries ?: emptyArray()
        val adapter = object : ArrayAdapter<CharSequence>(context, android.R.layout.select_dialog_singlechoice, entryList) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: LayoutInflater.from(context)
                    .inflate(R.layout.item_icon_list_preference, parent, false)
                val icon = row.findViewById<ImageView>(R.id.pref_item_icon)
                val label = row.findViewById<TextView>(R.id.pref_item_label)
                val radio = row.findViewById<RadioButton>(R.id.pref_item_radio)

                label.text = entryList[position]
                radio.isChecked = position == currentIndex

                val resId = if (position < imageResIds.size) imageResIds[position] else 0
                if (resId != 0) {
                    icon.visibility = View.VISIBLE
                    val d: Drawable? = context.getDrawable(resId)
                    icon.setImageDrawable(d)
                    if (bgTintColor != Color.TRANSPARENT) {
                        icon.setBackgroundColor(bgTintColor)
                    } else {
                        icon.setBackgroundColor(Color.TRANSPARENT)
                    }
                } else {
                    icon.visibility = View.GONE
                }
                return row
            }
        }

        builder.setAdapter(adapter) { dialog, which ->
            val values = entryValues
            if (which >= 0 && values != null && which < values.size) {
                val selected = values[which].toString()
                if (callChangeListener(selected)) {
                    value = selected
                }
            }
            dialog.dismiss()
        }
        builder.setPositiveButton(null, null)
    }
}
