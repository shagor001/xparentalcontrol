package com.example.x_parentalcontrol.child.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CalculatorScreen(
    onUnlockSecretPin: () -> Unit
) {
    var displayText by remember { mutableStateOf("0") }
    var inputSequence by remember { mutableStateOf("") }

    val buttons = remember {
        listOf(
            "C", "( )", "%", "÷",
            "7", "8", "9", "×",
            "4", "5", "6", "-",
            "1", "2", "3", "+",
            "+/-", "0", ".", "="
        )
    }

    fun handleButtonClick(btn: String) {
        inputSequence += btn

        // Check if secret PIN 1234= was entered
        if (inputSequence.endsWith("1234=") || inputSequence.endsWith("1234") && btn == "=") {
            onUnlockSecretPin()
            return
        }

        when (btn) {
            "C" -> {
                displayText = "0"
                inputSequence = ""
            }
            "=" -> {
                try {
                    val expression = displayText.replace("×", "*").replace("÷", "/")
                    val result = evaluateSimpleMath(expression)
                    displayText = result
                } catch (e: Exception) {
                    displayText = "Error"
                }
            }
            "÷", "×", "-", "+" -> {
                displayText += " $btn "
            }
            "+/-" -> {
                if (displayText.startsWith("-")) {
                    displayText = displayText.substring(1)
                } else if (displayText != "0") {
                    displayText = "-$displayText"
                }
            }
            else -> {
                if (displayText == "0" || displayText == "Error") {
                    displayText = btn
                } else {
                    displayText += btn
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF17171C))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        // Calculator Screen Display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = displayText,
                fontSize = 48.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                maxLines = 2
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Keypad Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(buttons) { btn ->
                val isOperator = btn in setOf("÷", "×", "-", "+", "=")
                val isSpecial = btn in setOf("C", "( )", "%", "+/-")

                val bg = when {
                    btn == "=" -> Color(0xFF4B5EFC)
                    isOperator -> Color(0xFF4B5EFC).copy(alpha = 0.8f)
                    isSpecial -> Color(0xFF4E505F)
                    else -> Color(0xFF2E2F3E)
                }

                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .background(color = bg, shape = CircleShape)
                        .clickable { handleButtonClick(btn) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = btn,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun evaluateSimpleMath(expr: String): String {
    return try {
        val parts = expr.split(" ").filter { it.isNotBlank() }
        if (parts.size >= 3) {
            val num1 = parts[0].toDoubleOrNull() ?: 0.0
            val op = parts[1]
            val num2 = parts[2].toDoubleOrNull() ?: 0.0

            val result = when (op) {
                "+" -> num1 + num2
                "-" -> num1 - num2
                "*" -> num1 * num2
                "/" -> if (num2 != 0.0) num1 / num2 else 0.0
                else -> num1
            }
            if (result % 1.0 == 0.0) {
                result.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", result)
            }
        } else {
            expr
        }
    } catch (e: Exception) {
        "Error"
    }
}
