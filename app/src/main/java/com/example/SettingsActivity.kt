package com.example

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.Switch

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val root = findViewById<View>(R.id.settings_root)
        val card = findViewById<View>(R.id.settings_card)
        UiUtils.setupEdgeToEdge(this, root, card)

        val btnBack = findViewById<ImageButton>(R.id.btn_back)
        val rowAutoClean = findViewById<View>(R.id.row_auto_clean)
        val switchAutoClean = findViewById<Switch>(R.id.switch_auto_clean)

        btnBack.setOnClickListener { finish() }

        switchAutoClean.isChecked = Prefs.isAutoCleanOnOpen(this)

        switchAutoClean.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setAutoCleanOnOpen(this, isChecked)
        }

        rowAutoClean.setOnClickListener {
            switchAutoClean.toggle()
        }
    }
}
