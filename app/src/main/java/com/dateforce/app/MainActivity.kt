package com.dateforce.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val bg = Color.rgb(5, 5, 7)
    private val panel = Color.rgb(24, 25, 29)
    private val blue = Color.rgb(22, 140, 255)
    private val red = Color.rgb(227, 38, 54)
    private val white = Color.WHITE
    private val gray = Color.rgb(145, 145, 155)

    private lateinit var display: TextView
    private lateinit var expression: TextView
    private lateinit var title: TextView

    private var current = "0"
    private var stored: Double? = null
    private var operation: String? = null
    private var resetInput = false
    private var history = "История пока пуста"
    private var secretTaps = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showCalculator()
    }

    private fun showCalculator() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(18))
            setBackgroundColor(bg)
        }

        title = TextView(this).apply {
            text = "CALCULATOR"
            textSize = 15f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(gray)
            setPadding(0, dp(5), 0, dp(15))
            setOnClickListener {
                secretTaps++
                if (secretTaps >= 5) {
                    secretTaps = 0
                    showSecretLogin()
                }
            }
        }

        root.addView(title)

        val historyButton = TextView(this).apply {
            text = "◷ История вычислений"
            textSize = 13f
            setTextColor(blue)
            gravity = Gravity.END
            setPadding(0, dp(5), 0, dp(12))
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("История")
                    .setMessage(history)
                    .setPositiveButton("Закрыть", null)
                    .show()
            }
        }

        root.addView(historyButton)

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM or Gravity.END
            setPadding(dp(10), dp(15), dp(10), dp(22))
            layoutParams = LinearLayout.LayoutParams(
                -1, 0, 1.5f
            )
        }

        expression = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.END
            setTextColor(gray)
        }

        display = TextView(this).apply {
            text = current
            textSize = 48f
            gravity = Gravity.END
            setTextColor(white)
            typeface = Typeface.create(
                "sans-serif-light", Typeface.NORMAL
            )
            maxLines = 1
        }

        screen.addView(expression)
        screen.addView(display)
        root.addView(screen)

        val rows = listOf(
            listOf("AC", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("±", "0", ".", "=")
        )

        rows.forEach { row ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            row.forEach { key ->
                val button = TextView(this).apply {
                    text = key
                    textSize = 23f
                    gravity = Gravity.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(
                        when (key) {
                            "÷", "×", "−", "+", "=" -> blue
                            "AC", "⌫", "%", "±" -> red
                            else -> white
                        }
                    )
                    background = buttonBackground(
                        when (key) {
                            "÷", "×", "−", "+", "=" ->
                                Color.rgb(17, 35, 55)
                            "AC", "⌫", "%", "±" ->
                                Color.rgb(43, 23, 28)
                            else -> panel
                        }
                    )
                    setOnClickListener {
                        handleKey(key)
                    }
                }

                val params = LinearLayout.LayoutParams(
                    0, dp(66), 1f
                ).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }

                line.addView(button, params)
            }

            root.addView(
                line,
                LinearLayout.LayoutParams(-1, dp(74))
            )
        }

        setContentView(root)
        updateDisplay()
    }

    private fun handleKey(key: String) {
        when (key) {
            "AC" -> clearAll()
            "⌫" -> {
                if (current.length > 1) {
                    current = current.dropLast(1)
                } else {
                    current = "0"
                }
                updateDisplay()
            }
            "%" -> {
                current = format(current.toDoubleOrNull()?.div(100) ?: 0.0)
                updateDisplay()
            }
            "±" -> {
                current = if (current.startsWith("-")) {
                    current.drop(1)
                } else if (current == "0") {
                    current
                } else {
                    "-$current"
                }
                updateDisplay()
            }
            "+", "−", "×", "÷" -> setOperation(key)
            "=" -> calculate()
            "." -> {
                if (resetInput) {
                    current = "0"
                    resetInput = false
                }
                if (!current.contains(".")) {
                    current += "."
                }
                updateDisplay()
            }
            else -> {
                if (resetInput || current == "0") {
                    current = key
                    resetInput = false
                } else if (current.length < 14) {
                    current += key
                }
                updateDisplay()
            }
        }
    }

    private fun setOperation(op: String) {
        if (operation != null && !resetInput) {
            calculate()
        }

        stored = current.toDoubleOrNull()
        operation = op
        resetInput = true
        expression.text = "${current} $op"
    }

    private fun calculate() {
        val first = stored ?: return
        val second = current.toDoubleOrNull() ?: return
        val op = operation ?: return

        val result = when (op) {
            "+" -> first + second
            "−" -> first - second
            "×" -> first * second
            "÷" -> {
                if (second == 0.0) {
                    display.text = "Ошибка"
                    clearCalculation()
                    return
                }
                first / second
            }
            else -> second
        }

        history = "$first $op $second = ${format(result)}"
        current = format(result)
        clearCalculation()
        updateDisplay()
    }

    private fun clearCalculation() {
        stored = null
        operation = null
        resetInput = true
        expression.text = ""
    }

    private fun clearAll() {
        current = "0"
        stored = null
        operation = null
        resetInput = false
        expression.text = ""
        updateDisplay()
    }

    private fun updateDisplay() {
        display.text = current
        if (operation != null) {
            expression.text = "${stored} $operation"
        }
    }

    private fun format(number: Double): String {
        if (!number.isFinite()) return "Ошибка"
        return BigDecimal.valueOf(number)
            .stripTrailingZeros()
            .toPlainString()
    }

    private fun showSecretLogin() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Код доступа"
        }

        AlertDialog.Builder(this)
            .setTitle("Секретный режим")
            .setView(input)
            .setPositiveButton("Войти") { _, _ ->
                if (input.text.toString() == "2580") {
                    showAutoForce()
                } else {
                    Toast.makeText(
                        this,
                        "Неверный код",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showAutoForce() {
        val target = SimpleDateFormat(
            "ddMMyyyyHHmm",
            Locale.getDefault()
        ).format(Date())

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(bg)
        }

        val heading = TextView(this).apply {
            text = "DATEFORCE"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(white)
        }

        val subtitle = TextView(this).apply {
            text = "AUTOFORCE • SECRET MODE"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(red)
            setPadding(0, dp(12), 0, dp(30))
        }

        val result = TextView(this).apply {
            text = target
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(blue)
            typeface = Typeface.DEFAULT_BOLD
        }

        val info = TextView(this).apply {
            text = "Цель зафиксирована при входе"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(gray)
            setPadding(0, dp(15), 0, dp(35))
        }

        val back = TextView(this).apply {
            text = "Вернуться к калькулятору"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(panel)
            setPadding(dp(20), dp(16), dp(20), dp(16))
            setOnClickListener {
                showCalculator()
            }
        }

        root.addView(heading)
        root.addView(subtitle)
        root.addView(result)
        root.addView(info)
        root.addView(back)

        setContentView(root)
    }

    private fun buttonBackground(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(50).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
