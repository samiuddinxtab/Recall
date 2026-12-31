package com.example.ui.components

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import com.example.domain.NumberFormatter
import com.example.ui.CalculatorAction

/**
 * Clipboard shortcuts supported on hardware keyboards (tablets, foldables, ChromeOS).
 */
enum class HardwareShortcut {
    COPY,
    PASTE
}

/**
 * Maps Ctrl/Cmd+C and Ctrl/Cmd+V key-down events into [HardwareShortcut] actions.
 */
fun mapHardwareShortcut(event: KeyEvent): HardwareShortcut? {
    if (event.type != KeyEventType.KeyDown) return null
    if (!event.isCtrlPressed && !event.isMetaPressed) return null
    return when (event.key) {
        Key.C -> HardwareShortcut.COPY
        Key.V -> HardwareShortcut.PASTE
        else -> null
    }
}

/**
 * Translates hardware keyboard and numpad key-down events into [CalculatorAction]s
 * for tablets, foldables, ChromeOS, and desktop testing.
 *
 * Printable characters are checked BEFORE [Key.Equals] so shifted chords like `Shift + =`
 * emit `Operator('+')` on US layouts instead of triggering `Equals`.
 */
fun mapHardwareKeyEvent(event: KeyEvent): CalculatorAction? {
    if (event.type != KeyEventType.KeyDown) return null
    if (event.isCtrlPressed || event.isMetaPressed) return null

    // Handle unambiguous non-printable & numpad keys first
    when (event.key) {
        Key.Enter, Key.NumPadEnter, Key.NumPadEquals -> return CalculatorAction.Equals
        Key.Backspace -> return CalculatorAction.Backspace
        Key.Delete, Key.Escape -> return CalculatorAction.ClearAll
        Key.NumPadAdd -> return CalculatorAction.Operator(NumberFormatter.CHAR_PLUS)
        Key.NumPadSubtract -> return CalculatorAction.Operator(NumberFormatter.CHAR_MINUS)
        Key.NumPadMultiply -> return CalculatorAction.Operator(NumberFormatter.CHAR_MULTIPLY)
        Key.NumPadDivide -> return CalculatorAction.Operator(NumberFormatter.CHAR_DIVIDE)
        Key.NumPadDot, Key.NumPadComma -> return CalculatorAction.Decimal
        else -> Unit
    }

    // Check resolved character before Key.Equals so Shift+'=' produces '+'
    val codePoint = event.utf16CodePoint
    if (codePoint > 0) {
        val ch = codePoint.toChar()
        when {
            ch in '0'..'9' -> return CalculatorAction.Digit(ch)
            ch == '.' || ch == ',' -> return CalculatorAction.Decimal
            ch == '+' -> return CalculatorAction.Operator(NumberFormatter.CHAR_PLUS)
            ch == '-' || ch == NumberFormatter.CHAR_MINUS -> return CalculatorAction.Operator(NumberFormatter.CHAR_MINUS)
            ch == '*' || ch == 'x' || ch == 'X' || ch == NumberFormatter.CHAR_MULTIPLY -> {
                return CalculatorAction.Operator(NumberFormatter.CHAR_MULTIPLY)
            }
            ch == '/' || ch == NumberFormatter.CHAR_DIVIDE -> return CalculatorAction.Operator(NumberFormatter.CHAR_DIVIDE)
            ch == '%' -> return CalculatorAction.Percent
            ch == '(' || ch == ')' -> return CalculatorAction.Parenthesis
            ch == '=' -> return CalculatorAction.Equals
        }
    }

    return when (event.key) {
        Key.Equals -> CalculatorAction.Equals
        else -> null
    }
}
