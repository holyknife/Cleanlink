package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class ShareCleanActivity : Activity() {

    private var activeTask: CleanTaskHandle? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedText = intent?.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()

        if (sharedText.isNullOrBlank() || !LinkRules.containsLink(sharedText)) {
            Toast.makeText(applicationContext, R.string.no_link_found, Toast.LENGTH_SHORT).show()
            finishAndClose()
            return
        }

        activeTask = ShortLinkExpander.cleanTextAsync(sharedText) { result ->
            when (result) {
                is CleanResult.NoLinks -> {
                    Toast.makeText(applicationContext, R.string.no_link_found, Toast.LENGTH_SHORT).show()
                }
                is CleanResult.Success -> {
                    ClipboardHelper.writeText(this, result.cleanedText)
                    Toast.makeText(applicationContext, R.string.link_cleaned, Toast.LENGTH_SHORT).show()
                }
                is CleanResult.ExpandError -> {
                    Toast.makeText(
                        applicationContext,
                        R.string.could_not_expand_short_link,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            finishAndClose()
        }
    }

    private fun finishAndClose() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        activeTask?.cancel()
        super.onDestroy()
    }
}
