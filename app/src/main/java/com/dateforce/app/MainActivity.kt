
package com.dateforce.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private val backgroundColor = Color.rgb(5, 5, 5)
    private val cardColor = Color.rgb(16, 17, 20)
    private val blue = Color.rgb(22, 140, 255)
    private val red = Color.rgb(227, 38, 54)
    private val white = Color.WHITE
    private val muted = Color.rgb(135, 135, 145)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(24))
        }

        val logo = TextView(this).apply {
            text = SpannableString("DATEFORCE").apply {
                setSpan(
                    ForegroundColorSpan(red),
                    0, 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                setSpan(
                    ForegroundColorSpan(red),
                    4, 5,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            textSize = 32f
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            gravity = Gravity.CENTER
            letterSpacing = 0.08f
        }

        content.addView(logo)

        val brand = TextView(this).apply {
            text = "YOUR PERSONAL MAGIC ASSISTANT"
            textSize = 10f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(5), 0, dp(30))
        }

        content.addView(brand)

        val welcome = TextView(this).apply {
            text = "Добро пожаловать!"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        }

        content.addView(welcome)

        val subtitle = TextView(this).apply {
            text = "Выбери инструмент для своего выступления"
            textSize = 13f
            setTextColor(muted)
            setPadding(0, dp(7), 0, dp(22))
        }

        content.addView(subtitle)

        val features = listOf(
            Triple("01", "Целевое число", "Управление числовым результатом"),
            Triple("02", "Участники", "Работа со зрителями"),
            Triple("03", "Помощник фокусника", "Инструменты для выступления"),
            Triple("04", "Калькулятор", "Расчёты и математические трюки"),
            Triple("05", "Конструктор сценариев", "Создание собственных сценариев")
        )

        features.forEach { feature ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(18), dp(14), dp(18))
                background = roundedBackground(cardColor)
                elevation = dp(2).toFloat()
            }

            val number = TextView(this).apply {
                text = feature.first
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(blue)
            }

            card.addView(number)

            val textColumn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(15), 0, dp(5), 0)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val title = TextView(this).apply {
                text = feature.second
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(white)
            }

            val description = TextView(this).apply {
                text = feature.third
                textSize = 11f
                setTextColor(muted)
                setPadding(0, dp(5), 0, 0)
            }

            textColumn.addView(title)
            textColumn.addView(description)

            card.addView(textColumn)

            val arrow = TextView(this).apply {
                text = "›"
                textSize = 27f
                setTextColor(blue)
                gravity = Gravity.CENTER
            }

            card.addView(arrow)

            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }

            content.addView(card, params)
        }

        val footer = TextView(this).apply {
            text = "MAGIC • MATH • INSPIRATION"
            textSize = 10f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(18), 0, dp(8))
        }

        content.addView(footer)

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)
    }

    private fun roundedBackground(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.rgb(40, 42, 48))
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
