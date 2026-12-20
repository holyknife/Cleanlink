package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class AutoCleanActivity : Activity() {

    private var handled = false
    private var activeTask: CleanTaskHandle? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Prefs.isAutoCleanOnOpen(this)) {
            openMainScreen()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || handled) return
        handled = true

        val clipText = ClipboardHelper.readText(this)
        if (clipText.isNullOrBlank() || !LinkRules.containsLink(clipText)) {
            openMainScreen()
            return
        }

        activeTask = ShortLinkExpander.cleanTextAsync(clipText) { result ->
            when (result) {
                is CleanResult.NoLinks -> openMainScreen()
                is CleanResult.Success -> {
                    ClipboardHelper.writeText(this, result.cleanedText)
                    Toast.makeText(applicationContext, R.string.link_cleaned, Toast.LENGTH_SHORT).show()
                    finishSilently()
                }
                is CleanResult.ExpandError -> {
                    Toast.makeText(
                        applicationContext,
                        R.string.could_not_expand_short_link,
                        Toast.LENGTH_SHORT
                    ).show()
                    finishSilently()
                }
            }
        }
    }

    private fun openMainScreen() {
        handled = true
        startActivity(Intent(this, MainActivity::class.java))
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun finishSilently() {
        finishAndRemoveTask()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        activeTask?.cancel()
        super.onDestroy()
    }
}
