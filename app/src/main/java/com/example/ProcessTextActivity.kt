package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class ProcessTextActivity : Activity() {

    private var activeTask: CleanTaskHandle? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val selectedText = intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
        val isReadOnly = intent?.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true) ?: true

        if (selectedText.isNullOrBlank() || !LinkRules.containsLink(selectedText)) {
            Toast.makeText(applicationContext, R.string.no_link_found, Toast.LENGTH_SHORT).show()
            setResult(RESULT_CANCELED)
            finishAndClose()
            return
        }

        activeTask = ShortLinkExpander.cleanTextAsync(selectedText) { result ->
            when (result) {
                is CleanResult.NoLinks -> {
                    Toast.makeText(applicationContext, R.string.no_link_found, Toast.LENGTH_SHORT).show()
                    setResult(RESULT_CANCELED)
                }
                is CleanResult.Success -> {
                    ClipboardHelper.writeText(this, result.cleanedText)
                    if (!isReadOnly) {
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, result.cleanedText)
                        )
                    }
                    Toast.makeText(applicationContext, R.string.link_cleaned, Toast.LENGTH_SHORT).show()
                }
                is CleanResult.ExpandError -> {
                    Toast.makeText(
                        applicationContext,
                        R.string.could_not_expand_short_link,
                        Toast.LENGTH_SHORT
                    ).show()
                    setResult(RESULT_CANCELED)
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
