package com.shearinnick.dailyquest

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** A small first screen that helps the user add the widget. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val padding = (24 * resources.displayMetrics.density).toInt()
        val intro = TextView(this).apply {
            setText(R.string.intro)
            textSize = 18f
            setPadding(0, 0, 0, padding)
        }
        val add = Button(this).apply {
            setText(R.string.add_widget)
            setOnClickListener { addWidget() }
        }
        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(padding, padding, padding, padding)
                addView(intro)
                addView(add)
            },
        )
    }

    private fun addWidget() {
        val manager = getSystemService(AppWidgetManager::class.java)
        val widget = ComponentName(this, QuestWidgetReceiver::class.java)
        val asked = manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(widget, null, null)
        if (!asked) Toast.makeText(this, R.string.add_widget_manually, Toast.LENGTH_LONG).show()
    }
}
