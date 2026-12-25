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

    // --- Режим Фокус ---
    private var focusTarget = ""
    private var focusSubstitute = ""
    private var focusFinalOp = ""
    private val focusHandler = android.os.Handler(android.os.Looper.getMainLooper())

    // --- Плашка подсказок ---
    private var hintOverlay: TextView? = null
    private var hintOverlayVisible = false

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
                    showAutoForce()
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

        // --- Плашка подсказок (скрыта, появляется по долгому тапу 3 сек) ---
        val overlay = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.rgb(90, 90, 100))
            setBackgroundColor(Color.argb(180, 10, 10, 12))
            setPadding(dp(8), dp(4), dp(8), dp(4))
            gravity = Gravity.START
            maxLines = 4
            text = "🎩 ..."
            visibility = View.GONE
        }
        root.addView(overlay)
        hintOverlay = overlay

        // Долгий тап 3 сек по корню — показать/скрыть плашку
        val overlayHandler = android.os.Handler(android.os.Looper.getMainLooper())
        val overlayRunnable = Runnable {
            if (overlay.visibility == View.VISIBLE) {
                overlay.visibility = View.GONE
            } else {
                updateHintOverlay()
                overlay.visibility = View.VISIBLE
            }
        }

        root.setOnTouchListener(object : View.OnTouchListener {
            override fun onTouch(v: View?, event: android.view.MotionEvent?): Boolean {
                when (event?.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        overlayHandler.postDelayed(overlayRunnable, 3000L)
                    }
                    android.view.MotionEvent.ACTION_UP,
                    android.view.MotionEvent.ACTION_CANCEL -> {
                        overlayHandler.removeCallbacks(overlayRunnable)
                    }
                }
                return false
            }
        })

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

        // обновляем цель для плашки
        focusTarget = SimpleDateFormat("ddMMyyyyHHmm", Locale.getDefault())
            .format(Date())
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
        var automatic = true
        val manualDate = java.util.Calendar.getInstance()
        var manualHour: Int? = null
        var manualMinute: Int? = null

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(20), dp(22), dp(20))
            setBackgroundColor(bg)
        }

        val heading = TextView(this).apply {
            text = "DATEFORCE"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(white)
        }

        val subtitle = TextView(this).apply {
            text = "AUTOFORCE"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(red)
            setPadding(0, dp(8), 0, dp(25))
        }

        val dateValue = TextView(this).apply {
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(white)
        }

        val timeValue = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(blue)
            setPadding(0, dp(8), 0, dp(20))
        }

        val durationInput = EditText(this).apply {
            setText("5")
            hint = "Минуты"
            textSize = 18f
            setTextColor(white)
            setHintTextColor(gray)
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine()
        }

        val durationLabel = TextView(this).apply {
            text = "Длительность фокуса, минут:"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(gray)
        }

        val dateButton = TextView(this).apply {
            text = "Выбрать дату"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(panel)
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }

        val timeButton = TextView(this).apply {
            text = "Указать время (необязательно)"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(panel)
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }

        val result = TextView(this).apply {
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(blue)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(20), 0, dp(20))
        }

        val info = TextView(this).apply {
            text = "ФИНАЛЬНОЕ ЧИСЛО"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(gray)
        }

        val autoButton = TextView(this).apply {
            text = "АВТОМАТИЧЕСКИ"
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(white)
            background = buttonBackground(blue)
            setPadding(dp(10), dp(15), dp(10), dp(15))
        }

        val manualButton = TextView(this).apply {
            text = "ВРУЧНУЮ"
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(white)
            background = buttonBackground(panel)
            setPadding(dp(10), dp(15), dp(10), dp(15))
        }

        fun update() {
            val target = java.util.Calendar.getInstance()

            if (automatic) {
                val minutes = durationInput.text.toString()
                    .toIntOrNull()?.coerceIn(0, 1440) ?: 5

                target.add(java.util.Calendar.MINUTE, minutes)

                dateValue.text = SimpleDateFormat(
                    "dd.MM.yyyy", Locale.getDefault()
                ).format(target.time)

                timeValue.text = SimpleDateFormat(
                    "HH:mm", Locale.getDefault()
                ).format(target.time)

                result.text = SimpleDateFormat(
                    "ddMMyyyyHHmm", Locale.getDefault()
                ).format(target.time)

            } else {
                target.set(
                    manualDate.get(java.util.Calendar.YEAR),
                    manualDate.get(java.util.Calendar.MONTH),
                    manualDate.get(java.util.Calendar.DAY_OF_MONTH),
                    manualHour ?: 0,
                    manualMinute ?: 0,
                    0
                )

                dateValue.text = SimpleDateFormat(
                    "dd.MM.yyyy", Locale.getDefault()
                ).format(target.time)

                timeValue.text = if (manualHour == null) {
                    "Время не задано"
                } else {
                    String.format(
                        Locale.getDefault(),
                        "%02d:%02d",
                        manualHour,
                        manualMinute
                    )
                }

                result.text = SimpleDateFormat(
                    "ddMMyyyyHHmm", Locale.getDefault()
                ).format(target.time)
            }
        }

        val clearTimeButton = TextView(this).apply {
            text = "УБРАТЬ ВРЕМЯ"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(red)
            background = buttonBackground(panel)
            setPadding(dp(18), dp(12), dp(18), dp(12))

            setOnClickListener {
                manualHour = null
                manualMinute = null
                timeButton.text = "Указать время (необязательно)"
                update()
            }
        }

        val handler = android.os.Handler(android.os.Looper.getMainLooper())

        val ticker = object : Runnable {
            override fun run() {
                if (automatic) {
                    update()
                    handler.postDelayed(this, 1000L)
                }
            }
        }

        fun setMode(isAutomatic: Boolean) {
            automatic = isAutomatic
            handler.removeCallbacks(ticker)

            if (automatic) {
                handler.post(ticker)
            }

            durationInput.visibility =
                if (automatic) View.VISIBLE else View.GONE

            durationLabel.visibility =
                if (automatic) View.VISIBLE else View.GONE

            dateButton.visibility =
                if (automatic) View.GONE else View.VISIBLE

            timeButton.visibility =
                if (automatic) View.GONE else View.VISIBLE

            clearTimeButton.visibility =
                if (automatic) View.GONE else View.VISIBLE

            autoButton.background = buttonBackground(
                if (automatic) blue else panel
            )

            manualButton.background = buttonBackground(
                if (!automatic) blue else panel
            )

            update()
        }

        autoButton.setOnClickListener {
            setMode(true)
        }

        manualButton.setOnClickListener {
            setMode(false)
        }

        dateButton.setOnClickListener {
            android.app.DatePickerDialog(
                this,
                { _, year, month, day ->
                    manualDate.set(year, month, day)
                    update()
                },
                manualDate.get(java.util.Calendar.YEAR),
                manualDate.get(java.util.Calendar.MONTH),
                manualDate.get(java.util.Calendar.DAY_OF_MONTH)
            ).show()
        }

        timeButton.setOnClickListener {
            android.app.TimePickerDialog(
                this,
                { _, hour, minute ->
                    manualHour = hour
                    manualMinute = minute
                    timeButton.text = "Время: %02d:%02d".format(
                        Locale.getDefault(), hour, minute
                    )
                    update()
                },
                12,
                0,
                true
            ).show()
        }

        val calculateButton = TextView(this).apply {
            text = "ПЕРЕСЧИТАТЬ"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(blue)
            setPadding(dp(10), dp(12), dp(10), dp(12))
            setOnClickListener {
                update()
            }
        }

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        modeRow.addView(
            autoButton,
            LinearLayout.LayoutParams(0, dp(50), 1f)
        )

        modeRow.addView(
            manualButton,
            LinearLayout.LayoutParams(0, dp(50), 1f)
        )

        root.addView(heading)
        root.addView(subtitle)
        root.addView(modeRow)
        root.addView(dateValue)
        root.addView(timeValue)
        root.addView(durationLabel)
        root.addView(durationInput)
        root.addView(calculateButton)
        root.addView(dateButton)
        root.addView(timeButton)
        root.addView(clearTimeButton)
        root.addView(info)
        root.addView(result)

        // --- Кнопка Режим Фокус ---
        val focusButton = TextView(this).apply {
            text = "🎩 РЕЖИМ ФОКУС"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(Color.rgb(60, 20, 80))
            setPadding(dp(18), dp(15), dp(18), dp(15))
            setOnClickListener {
                handler.removeCallbacks(ticker)
                showFocusMode()
            }
        }
        root.addView(focusButton)

        val back = TextView(this).apply {
            text = "Вернуться к калькулятору"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(panel)
            setPadding(dp(18), dp(15), dp(18), dp(15))

            setOnClickListener {
                handler.removeCallbacks(ticker)
                showCalculator()
            }
        }

        root.addView(back)

        setContentView(root)
        setMode(true)
    }

    // ==================== РЕЖИМ ФОКУС ====================

    private fun showFocusMode() {
        focusHandler.removeCallbacksAndMessages(null)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(16))
            setBackgroundColor(bg)
        }

        val heading = TextView(this).apply {
            text = "🎩 РЕЖИМ ФОКУС"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(0, dp(4), 0, dp(12))
        }
        root.addView(heading)

        val targetView = TextView(this).apply {
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(blue)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(6), 0, dp(6))
        }
        root.addView(targetView)

        val targetLabel = TextView(this).apply {
            text = "ЦЕЛЬ (ddMMyyyyHHmm)"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(gray)
            setPadding(0, 0, 0, dp(14))
        }
        root.addView(targetLabel)

        val inputLabel = TextView(this).apply {
            text = "Число зрителя:"
            textSize = 13f
            setTextColor(gray)
            setPadding(0, dp(4), 0, dp(4))
        }
        root.addView(inputLabel)

        val inputField = EditText(this).apply {
            hint = "например 355"
            textSize = 20f
            setTextColor(white)
            setHintTextColor(gray)
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine()
            setBackgroundColor(panel)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        root.addView(inputField)

        val currentLabel = TextView(this).apply {
            text = "Текущий результат (что сказал зритель):"
            textSize = 13f
            setTextColor(gray)
            setPadding(0, dp(12), 0, dp(4))
        }
        root.addView(currentLabel)

        val currentField = EditText(this).apply {
            hint = "результат после операции"
            textSize = 20f
            setTextColor(white)
            setHintTextColor(gray)
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine()
            setBackgroundColor(panel)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        root.addView(currentField)

        val hintView = TextView(this).apply {
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(255, 200, 60))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(16), dp(8), dp(16))
        }
        root.addView(hintView)

        val diffView = TextView(this).apply {
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(gray)
            setPadding(0, 0, 0, dp(10))
        }
        root.addView(diffView)

        fun refreshHint() {
            val target = focusTarget.toLongOrNull() ?: return
            val cur = currentField.text.toString().toLongOrNull()
                ?: inputField.text.toString().toLongOrNull()
                ?: return

            if (cur == target) {
                hintView.text = "ГОТОВО! Число совпало"
                diffView.text = ""
                return
            }

            val diff = target - cur
            val absDiff = kotlin.math.abs(diff)

            if (absDiff in 1..999999999999L) {
                hintView.text = if (diff > 0)
                    "Скажи: прибавь ${digitWord(absDiff.toString().length)}"
                else
                    "Скажи: вычти ${digitWord(absDiff.toString().length)}"
                diffView.text = "Разница: ${if (diff > 0) "+" else ""}$diff"
                return
            }

            if (cur > 0 && target % cur == 0L) {
                val mul = target / cur
                if (mul in 1..999999999999L) {
                    hintView.text = "Скажи: умножь на ${digitWord(mul.toString().length)}"
                    diffView.text = "Цель / текущий = $mul"
                    return
                }
            }

            if (target > 0 && cur % target == 0L) {
                val div = cur / target
                if (div in 1..999999999999L) {
                    hintView.text = "Скажи: раздели на ${digitWord(div.toString().length)}"
                    diffView.text = "Текущий / цель = $div"
                    return
                }
            }

            hintView.text = if (cur < target) {
                "Скажи: умножь на ${digitWord((target / cur).coerceAtLeast(1).toString().length)}"
            } else {
                "Скажи: раздели на ${digitWord((cur / target).coerceAtLeast(1).toString().length)}"
            }
            diffView.text = "Разница: ${if (diff > 0) "+" else ""}$diff"
        }

        val calcButton = TextView(this).apply {
            text = "ПОДСКАЗАТЬ"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(blue)
            setPadding(dp(10), dp(14), dp(10), dp(14))
            setOnClickListener { refreshHint() }
        }
        root.addView(calcButton)

        val substituteButton = TextView(this).apply {
            text = "🎩 ПОДМЕНИТЬ (слепой ввод)"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(Color.rgb(60, 20, 80))
            setPadding(dp(10), dp(14), dp(10), dp(14))
            setOnClickListener {
                val target = focusTarget.toLongOrNull() ?: return@setOnClickListener
                val cur = currentField.text.toString().toLongOrNull()
                    ?: inputField.text.toString().toLongOrNull()
                    ?: return@setOnClickListener
                if (cur == target) {
                  Toast.makeText(this@MainActivity, "Ещё далеко — скажи: умножь на N-значное", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                val (op, x) = pickFinalOperation(cur, target)
                if (op == null || x == null) {
                   Toast.makeText(this@MainActivity, "Уже совпало", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                focusSubstitute = x.toString()
                focusFinalOp = op
                showBlindInput()
            }
        }
        root.addView(substituteButton)

        val backButton = TextView(this).apply {
            text = "← Назад"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(panel)
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setOnClickListener {
                focusHandler.removeCallbacksAndMessages(null)
                showAutoForce()
            }
        }
        root.addView(backButton)

        fun updateTarget() {
            focusTarget = SimpleDateFormat("ddMMyyyyHHmm", Locale.getDefault())
                .format(Date())
            targetView.text = focusTarget
        }

        updateTarget()

        val targetTicker = object : Runnable {
            override fun run() {
                updateTarget()
                focusHandler.postDelayed(this, 1000L)
            }
        }
        focusHandler.post(targetTicker)

        setContentView(root)
    }

    private fun digitWord(digits: Int): String = when (digits) {
        1 -> "однозначное"
        2 -> "двузначное"
        3 -> "трёхзначное"
        4 -> "четырёхзначное"
        5 -> "пятизначное"
        6 -> "шестизначное"
        7 -> "семизачное"
        8 -> "восьмизачное"
        9 -> "девятизначное"
        10 -> "десятизначное"
        11 -> "одиннадцатизначное"
        12 -> "двенадцатизначное"
        else -> "$digits-значное"
    }

    private fun pickFinalOperation(current: Long, target: Long): Pair<String?, Long?> {
        if (current == target) return null to null

        val diff = target - current
        val absDiff = kotlin.math.abs(diff)

        if (absDiff in 1..999999999999L) {
            return if (diff > 0) "+" to diff else "−" to absDiff
        }

        if (current > 0 && target % current == 0L) {
            val mul = target / current
            if (mul in 1..999999999999L) return "×" to mul
        }

        if (target > 0 && current % target == 0L) {
            val div = current / target
            if (div in 1..999999999999L) return "÷" to div
        }

        return null to null
    }

    private fun showBlindInput() {
        focusHandler.removeCallbacksAndMessages(null)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "Введи число вслепую"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(gray)
            setPadding(0, dp(10), 0, dp(20))
        }
        root.addView(title)

        val value = TextView(this).apply {
            text = "0"
            textSize = 56f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(20), 0, dp(20))
        }
        root.addView(value)

        val hint = TextView(this).apply {
            text = "Нажимай любые цифры"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(gray)
            setPadding(0, dp(10), 0, dp(30))
        }
        root.addView(hint)

        // Скрытая кнопка подмены
        val secretSubstitute = TextView(this).apply {
            text = "•"
            textSize = 10f
            setTextColor(Color.rgb(10, 10, 12))
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setOnClickListener {
                value.text = focusSubstitute
            }
        }
        root.addView(secretSubstitute)

        val confirm = TextView(this).apply {
            text = "ГОТОВО"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(blue)
            setPadding(dp(18), dp(16), dp(18), dp(16))
            setOnClickListener {
                showFinalHint()
            }
        }
        root.addView(confirm)

        setContentView(root)
    }

    private fun showFinalHint() {
        val opWord = when (focusFinalOp) {
            "+" -> "прибавь"
            "−" -> "вычти"
            "×" -> "умножь на"
            "÷" -> "раздели на"
            else -> ""
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "ФИНАЛЬНЫЙ ШАГ"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(gray)
            setPadding(0, dp(10), 0, dp(10))
        }
        root.addView(title)

        val big = TextView(this).apply {
            text = focusSubstitute
            textSize = 52f
            gravity = Gravity.CENTER
            setTextColor(blue)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, dp(10))
        }
        root.addView(big)

        val phrase = TextView(this).apply {
            text = "Скажи зрителю:\n«Ты ввёл $focusSubstitute.\nТеперь $opWord $focusSubstitute»"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(0, dp(16), 0, dp(20))
        }
        root.addView(phrase)

        val back = TextView(this).apply {
            text = "← Назад в Фокус"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = buttonBackground(panel)
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setOnClickListener { showFocusMode() }
        }
        root.addView(back)

        setContentView(root)
    }

    // ==================== УТИЛИТЫ ====================

    private fun updateHintOverlay() {
        val overlay = hintOverlay ?: return
        val target = focusTarget.toLongOrNull() ?: return
        val cur = current.toLongOrNull() ?: return

        if (cur == target) {
            overlay.text = "🎩 ГОТОВО"
            return
        }

        val diff = target - cur
        val absDiff = kotlin.math.abs(diff)

        overlay.text = when {
            absDiff in 1..999999999999L ->
                if (diff > 0) "🎩 +${digitWord(absDiff.toString().length)}"
                else "🎩 −${digitWord(absDiff.toString().length)}"
            cur > 0 && target % cur == 0L ->
                "🎩 ×${digitWord((target / cur).toString().length)}"
            target > 0 && cur % target == 0L ->
                "🎩 ÷${digitWord((cur / target).toString().length)}"
            else ->
                if (cur < target) "🎩 ×${digitWord((target / cur).coerceAtLeast(1).toString().length)}"
                else "🎩 ÷${digitWord((cur / target).coerceAtLeast(1).toString().length)}"
        }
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
