package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var inputLink: EditText
    private lateinit var resultContainer: View
    private lateinit var textCleanResult: TextView
    private lateinit var btnCopy: View
    private lateinit var labelCopy: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var debounceRunnable: Runnable? = null
    private var resetCopyLabelRunnable: Runnable? = null
    private var activeTask: CleanTaskHandle? = null

    private var suppressWatcher = false
    private var latestCleanedText = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val root = findViewById<View>(R.id.root_container)
        val card = findViewById<View>(R.id.main_card)
        UiUtils.setupEdgeToEdge(this, root, card)

        val btnMenu = findViewById<ImageButton>(R.id.btn_menu)
        inputLink = findViewById(R.id.input_link)
        val btnPaste = findViewById<View>(R.id.btn_paste)
        resultContainer = findViewById(R.id.result_container)
        textCleanResult = findViewById(R.id.text_clean_result)
        btnCopy = findViewById(R.id.btn_copy)
        labelCopy = findViewById(R.id.label_copy)

        btnMenu.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        btnPaste.setOnClickListener {
            val clipText = ClipboardHelper.readText(this) ?: return@setOnClickListener
            if (clipText.isBlank()) return@setOnClickListener
            cancelPendingWork()
            suppressWatcher = true
            inputLink.setText(clipText)
            inputLink.setSelection(clipText.length)
            suppressWatcher = false
            cleanNow(clipText)
        }

        btnCopy.setOnClickListener {
            if (latestCleanedText.isEmpty()) return@setOnClickListener
            ClipboardHelper.writeText(this, latestCleanedText)
            labelCopy.setText(R.string.copied)
            resetCopyLabelRunnable?.let { handler.removeCallbacks(it) }
            val runnable = Runnable { labelCopy.setText(R.string.copy) }
            resetCopyLabelRunnable = runnable
            handler.postDelayed(runnable, 1_500L)
        }

        inputLink.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (suppressWatcher) return
                val text = s?.toString().orEmpty()
                cancelPendingWork()
                if (text.isBlank()) {
                    hideResult()
                    return
                }
                val runnable = Runnable { cleanNow(text) }
                debounceRunnable = runnable
                handler.postDelayed(runnable, TYPING_DEBOUNCE_MS)
            }
        })
    }

    private fun cleanNow(input: String) {
        activeTask?.cancel()
        val spans = LinkRules.extractUrlSpans(input)
        if (spans.isEmpty()) {
            hideResult()
            return
        }

        if (spans.any { LinkRules.isShortLink(it.url) }) {
            latestCleanedText = ""
            resultContainer.visibility = View.VISIBLE
            textCleanResult.setTextColor(getColor(R.color.text_secondary))
            textCleanResult.setText(R.string.expanding_short_link)
            btnCopy.visibility = View.GONE
        }

        activeTask = ShortLinkExpander.cleanTextAsync(input) { result ->
            when (result) {
                is CleanResult.NoLinks -> hideResult()
                is CleanResult.Success -> {
                    latestCleanedText = result.cleanedText
                    resultContainer.visibility = View.VISIBLE
                    textCleanResult.setTextColor(getColor(R.color.text_result))
                    textCleanResult.text = result.cleanedText
                    btnCopy.visibility = View.VISIBLE
                    labelCopy.setText(R.string.copy)
                }
                is CleanResult.ExpandError -> {
                    latestCleanedText = ""
                    resultContainer.visibility = View.VISIBLE
                    textCleanResult.setTextColor(getColor(R.color.text_error))
                    textCleanResult.setText(R.string.could_not_expand_short_link)
                    btnCopy.visibility = View.GONE
                }
            }
        }
    }

    private fun hideResult() {
        latestCleanedText = ""
        resultContainer.visibility = View.GONE
    }

    private fun cancelPendingWork() {
        debounceRunnable?.let { handler.removeCallbacks(it) }
        debounceRunnable = null
        activeTask?.cancel()
        activeTask = null
    }

    override fun onDestroy() {
        cancelPendingWork()
        resetCopyLabelRunnable?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }

    companion object {
        private const val TYPING_DEBOUNCE_MS = 350L
    }
}
