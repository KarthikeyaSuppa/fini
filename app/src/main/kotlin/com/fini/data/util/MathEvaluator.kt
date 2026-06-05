package com.fini.data.util

class MathException(msg: String) : Exception(msg)

object MathEvaluator {
    fun evaluate(expr: String): Double {
        val cleaned = expr.trim()
            .replace(",", "")       // strip Indian digit separators
            .replace("×", "*")
            .replace("÷", "/")
            .replace("x", "*")
        return Parser(cleaned).parseExpression()
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun parseExpression(): Double {
            var result = parseTerm()
            while (pos < input.length) {
                when {
                    eat('+') -> result += parseTerm()
                    eat('-') -> result -= parseTerm()
                    else -> break
                }
            }
            return result
        }

        private fun parseTerm(): Double {
            var result = parseFactor()
            while (pos < input.length) {
                when {
                    eat('*') -> result *= parseFactor()
                    eat('/') -> {
                        val d = parseFactor()
                        if (d == 0.0) throw MathException("Division by zero")
                        result /= d
                    }
                    eat('%') -> {
                        val d = parseFactor()
                        if (d == 0.0) throw MathException("Division by zero")
                        result %= d
                    }
                    else -> break
                }
            }
            return result
        }

        private fun parseFactor(): Double {
            skipSpaces()
            if (eat('(')) {
                val result = parseExpression()
                if (!eat(')')) throw MathException("Expected ')'")
                return result
            }
            val negate = eat('-')
            if (eat('+')) { /* ignore unary plus */ }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            if (pos == start) throw MathException("Unexpected char '${input.getOrElse(pos) { '?' }}'")
            val value = input.substring(start, pos).toDoubleOrNull()
                ?: throw MathException("Invalid number: ${input.substring(start, pos)}")
            val powered = if (eat('^')) {
                Math.pow(value, parseFactor())
            } else value
            return if (negate) -powered else powered
        }

        private fun skipSpaces() { while (pos < input.length && input[pos] == ' ') pos++ }
        private fun eat(c: Char): Boolean {
            skipSpaces()
            return if (pos < input.length && input[pos] == c) { pos++; true } else false
        }
    }
}
