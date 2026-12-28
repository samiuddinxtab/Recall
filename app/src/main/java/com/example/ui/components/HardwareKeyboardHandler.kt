package com.example.ui.components

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import com.example.domain.NumberFormatter
import com.example.ui.CalculatorAction

/**
 * Translates hardware keyboard and numpad key-down events into [CalculatorAction]s
 * for tablets, foldables, ChromeOS, and desktop emulator testing.
 */
fun mapHardwareKeyEvent(event: KeyEvent): CalculatorAction? {
    if (event.type != KeyEventType.KeyDown) return null

    return when (event.key) {
        Key.Enter, Key.NumPadEnter, Key.Equals, Key.NumPadEquals -> CalculatorAction.Equals
        Key.Backspace -> CalculatorAction.Backspace
        Key.Delete, Key.Escape -> CalculatorAction.ClearAll
        Key.NumPadAdd -> CalculatorAction.Operator(NumberFormatter.CHAR_PLUS)
        Key.NumPadSubtract -> CalculatorAction.Operator(NumberFormatter.CHAR_MINUS)
        Key.NumPadMultiply -> CalculatorAction.Operator(NumberFormatter.CHAR_MULTIPLY)
        Key.NumPadDivide -> CalculatorAction.Operator(NumberFormatter.CHAR_DIVIDE)
        Key.NumPadDot -> CalculatorAction.Decimal
        else -> {
            val ch = event.utf16CodePoint.toChar()
            when {
                ch in '0'..'9' -> CalculatorAction.Digit(ch)
                ch == '.' || ch == ',' -> CalculatorAction.Decimal
                ch == '+' -> CalculatorAction.Operator(NumberFormatter.CHAR_PLUS)
                ch == '-' || ch == NumberFormatter.CHAR_MINUS -> CalculatorAction.Operator(NumberFormatter.CHAR_MINUS)
                ch == '*' || ch == 'x' || ch == 'X' || ch == NumberFormatter.CHAR_MULTIPLY -> {
                    CalculatorAction.Operator(NumberFormatter.CHAR_MULTIPLY)
                }
                ch == '/' || ch == NumberFormatter.CHAR_DIVIDE -> CalculatorAction.Operator(NumberFormatter.CHAR_DIVIDE)
                ch == '%' -> CalculatorAction.Percent
                ch == '=' -> CalculatorAction.Equals
                else -> null
            }
        }
    }
}
