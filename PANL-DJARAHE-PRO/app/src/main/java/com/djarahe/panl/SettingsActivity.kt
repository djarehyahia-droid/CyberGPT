package com.djarahe.panl

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 20)
            setBackgroundColor(Color.rgb(12, 10, 14))
        }

        val title = TextView(this).apply {
            text = "PANL DJARAHE PRO"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.RED)
        }
        root.addView(title)

        addSetting(root, "General Sensitivity", 0, 200, 100)
        addSetting(root, "Red Dot Sensitivity", 0, 200, 90)
        addSetting(root, "2x Scope", 0, 200, 85)
        addSetting(root, "4x Scope", 0, 200, 80)
        addSetting(root, "Sniper Scope", 0, 200, 50)
        addSetting(root, "Free Look", 0, 200, 100)

        val save = Button(this).apply {
            text = "SAVE SETTINGS"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(180, 15, 30))
        }

        root.addView(save)
        save.setOnClickListener {
            Toast.makeText(
                this,
                "Settings saved",
                Toast.LENGTH_SHORT
            ).show()
        }

        setContentView(root)
    }

    private fun addSetting(
        root: LinearLayout,
        name: String,
        min: Int,
        max: Int,
        initial: Int
    ) {
        val label = TextView(this).apply {
            text = "$name : $initial"
            textSize = 16f
            setTextColor(Color.WHITE)
        }

        val seek = SeekBar(this).apply {
            this.max = max
            progress = initial
        }

        seek.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    bar: SeekBar?,
                    value: Int,
                    user: Boolean
                ) {
                    label.text = "$name : $value"
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            }
        )

        root.addView(label)
        root.addView(seek)
    }
}
