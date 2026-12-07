package com.djarahe.panl

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {

    private val red = Color.rgb(255, 25, 45)
    private val dark = Color.rgb(10, 8, 12)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 20, 20, 30)
            setBackgroundColor(dark)
        }

        val logo = DemonLogoView(this)
        root.addView(logo, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 300
        ))

        val subtitle = TextView(this).apply {
            text = "ULTIMATE GAMING PANEL"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        root.addView(subtitle)

        addButton(root, "AIM SENSITIVITY")
        addButton(root, "HEADSHOT TRAINING")
        addButton(root, "DPI SETTINGS")
        addButton(root, "FLOATING PANEL")
        addButton(root, "NETWORK STATUS")

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun addButton(root: LinearLayout, name: String) {
        val button = Button(this).apply {
            text = name
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(150, 10, 25))
        }

        root.addView(button, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 60
        ).apply {
            setMargins(0, 10, 0, 5)
        })

        button.setOnClickListener {
            when (name) {
                "AIM SENSITIVITY" ->
                    startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                else ->
                    Toast.makeText(this@MainActivity, name, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
