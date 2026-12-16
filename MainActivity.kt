package com.example.cybersolitaire

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val title = TextView(this).apply {
            text = "Cyber Solitaire Assistant"
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(16, 28, 16, 12)
        }
        val subtitle = TextView(this).apply {
            text = "Klondike • Draw 1\nمساعد لاقتراح الحركات — لا يتحكم بلعبة جواكر."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(16, 8, 16, 24)
        }
        val result = TextView(this).apply {
            text = "أدخل حالة اللعبة في مرحلة التطوير القادمة."
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(20, 24, 20, 24)
        }
        val test = Button(this).apply {
            text = "اختبار محرك القواعد"
            setOnClickListener {
                result.text = "تم تحميل محرك القواعد.\nالخطوة التالية: إدخال الأوراق ثم حساب الحركات."
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 20, 20, 20)
            addView(title)
            addView(subtitle)
            addView(test)
            addView(result)
        }
        setContentView(layout)
    }
}
