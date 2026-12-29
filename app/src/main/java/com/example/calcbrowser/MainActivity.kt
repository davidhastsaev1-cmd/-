package com.example.calcbrowser

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayout

class MainActivity : AppCompatActivity() {

    private lateinit var display: TextView
    private lateinit var calcPanel: LinearLayout
    private lateinit var browserPanel: LinearLayout
    private lateinit var webView: WebView
    private lateinit var urlBar: EditText

    private var expression = ""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        display = findViewById(R.id.display)
        calcPanel = findViewById(R.id.calcPanel)
        browserPanel = findViewById(R.id.browserPanel)
        webView = findViewById(R.id.webView)
        urlBar = findViewById(R.id.urlBar)

        val buttons = arrayOf(
            "C", "(", ")", "/",
            "7", "8", "9", "*",
            "4", "5", "6", "-",
            "1", "2", "3", "+",
            "0", ".", "=", "←"
        )
        val grid = findViewById<GridLayout>(R.id.grid)
        val margin = 4

        buttons.forEach { label ->
            val b = Button(this).apply {
                text = label
                textSize = 20f
                setOnClickListener { onKey(label) }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(margin, margin, margin, margin)
            }
            b.layoutParams = params
            grid.addView(b)
        }

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()

        findViewById<Button>(R.id.goBtn).setOnClickListener {
            var url = urlBar.text.toString().trim()
            if (url.isEmpty()) return@setOnClickListener
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "https://$url"
            }
            webView.loadUrl(url)
        }

        urlBar.setOnEditorActionListener { _, _, _ ->
            findViewById<Button>(R.id.goBtn).performClick()
            true
        }

        val tabs = findViewById<TabLayout>(R.id.tabs)
        tabs.addTab(tabs.newTab().setText("Калькулятор"))
        tabs.addTab(tabs.newTab().setText("Браузер"))
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (tab.position == 0) {
                    calcPanel.visibility = View.VISIBLE
                    browserPanel.visibility = View.GONE
                } else {
                    calcPanel.visibility = View.GONE
                    browserPanel.visibility = View.VISIBLE
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun onKey(key: String) {
        when (key) {
            "C" -> { expression = ""; display.text = "0" }
            "←" -> {
                if (expression.isNotEmpty()) expression = expression.dropLast(1)
                display.text = expression.ifEmpty { "0" }
            }
            "=" -> {
                val result = eval(expression)
                display.text = result
                expression = if (result != "Ошибка") result else ""
            }
            else -> {
                expression += key
                display.text = expression
            }
        }
    }

    private fun eval(expr: String): String {
        if (expr.isBlank()) return "0"
        return try {
            val result = Parser(expr).parse()
            if (result.isNaN() || result.isInfinite()) "Ошибка"
            else if (result == result.toLong().toDouble()) result.toLong().toString()
            else result.toString()
        } catch (e: Exception) {
            "Ошибка"
        }
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun parse(): Double {
            val v = expr()
            skipSpaces()
            if (pos < s.length) throw IllegalArgumentException("bad")
            return v
        }

        private fun skipSpaces() { while (pos < s.length && s[pos] == ' ') pos++ }

        private fun expr(): Double {
            var v = term()
            while (true) {
                skipSpaces()
                if (pos >= s.length) break
                when (s[pos]) {
                    '+' -> { pos++; v += term() }
                    '-' -> { pos++; v -= term() }
                    else -> break
                }
            }
            return v
        }

        private fun term(): Double {
            var v = factor()
            while (true) {
                skipSpaces()
                if (pos >= s.length) break
                when (s[pos]) {
                    '*' -> { pos++; v *= factor() }
                    '/' -> {
                        pos++
                        val d = factor()
                        if (d == 0.0) throw ArithmeticException()
                        v /= d
                    }
                    else -> break
                }
            }
            return v
        }

        private fun factor(): Double {
            skipSpaces()
            if (pos >= s.length) throw IllegalArgumentException()
            when {
                s[pos] == '(' -> {
                    pos++
                    val v = expr()
                    skipSpaces()
                    if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException()
                    pos++
                    return v
                }
                s[pos] == '-' -> { pos++; return -factor() }
                s[pos] == '+' -> { pos++; return factor() }
                else -> {
                    val start = pos
                    while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                    if (start == pos) throw IllegalArgumentException()
                    return s.substring(start, pos).toDouble()
                }
            }
        }
    }
}
