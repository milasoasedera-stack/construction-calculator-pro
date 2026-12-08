package com.constructioncalculator.pro.engine

/**
 * Evaluates the arithmetic left after unit conversion
 * (digits, + - * / ** . parentheses and spaces).
 *
 * It follows the rules the web app got from JavaScript, so a calculation
 * that fails or succeeds there does the same here:
 *  - ** is the power operator (typed as × ×) and is right-associative;
 *  - a sign right before ** is a syntax error (-2 ** 2);
 *  - ++ and -- are syntax errors, as are a double slash and slash-star (comments in JS);
 *  - a number with a leading zero (07, 00.5) is a syntax error;
 *  - two values side by side (5 6, 5(2), (2)(3)) are an error.
 * Returns null on any error; division by zero gives Infinity (rejected by the caller).
 */
object Evaluator {

    private class SyntaxError : Exception()

    private const val NUM = 0
    private const val PLUS = 1
    private const val MINUS = 2
    private const val MUL = 3
    private const val DIV = 4
    private const val POW = 5
    private const val LPAREN = 6
    private const val RPAREN = 7

    private class Tok(val type: Int, val value: Double = 0.0)

    fun evaluate(expression: String): Double? {
        return try {
            val tokens = tokenize(expression)
            if (tokens.isEmpty()) return null
            val parser = Parser(tokens)
            val result = parser.parseExpression()
            if (parser.pos != tokens.size) throw SyntaxError()
            result
        } catch (e: SyntaxError) {
            null
        }
    }

    private fun isSpace(c: Char) = c == ' ' || c == '\t' || c == '\n' || c == '\r' ||
        c == ' ' || c == '\u000B' || c == '\u000C' || c == '﻿'

    private fun tokenize(s: String): List<Tok> {
        val out = ArrayList<Tok>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                isSpace(c) -> i++
                c.isAsciiDigit() || c == '.' -> {
                    val start = i
                    while (i < s.length && s[i].isAsciiDigit()) i++
                    if (i < s.length && s[i] == '.') {
                        i++
                        while (i < s.length && s[i].isAsciiDigit()) i++
                    }
                    val text = s.substring(start, i)
                    if (text == ".") throw SyntaxError()
                    // Leading zero (07, 00.5) is not allowed in strict mode
                    if (text.length > 1 && text[0] == '0' && text[1].isAsciiDigit()) throw SyntaxError()
                    // 5.5.5 or 5..5
                    if (i < s.length && (s[i] == '.' || s[i].isAsciiDigit())) throw SyntaxError()
                    out.add(Tok(NUM, text.toDouble()))
                }
                c == '+' -> {
                    if (i + 1 < s.length && s[i + 1] == '+') throw SyntaxError()
                    out.add(Tok(PLUS)); i++
                }
                c == '-' -> {
                    if (i + 1 < s.length && s[i + 1] == '-') throw SyntaxError()
                    out.add(Tok(MINUS)); i++
                }
                c == '*' -> {
                    if (i + 1 < s.length && s[i + 1] == '*') {
                        out.add(Tok(POW)); i += 2
                    } else {
                        out.add(Tok(MUL)); i++
                    }
                }
                c == '/' -> {
                    if (i + 1 < s.length && (s[i + 1] == '/' || s[i + 1] == '*')) throw SyntaxError()
                    out.add(Tok(DIV)); i++
                }
                c == '(' -> { out.add(Tok(LPAREN)); i++ }
                c == ')' -> { out.add(Tok(RPAREN)); i++ }
                else -> throw SyntaxError()
            }
        }
        return out
    }

    private fun Char.isAsciiDigit() = this in '0'..'9'

    private class Parser(val tokens: List<Tok>) {
        var pos = 0

        private fun peek(): Int = if (pos < tokens.size) tokens[pos].type else -1

        fun parseExpression(): Double {
            var left = parseTerm()
            while (peek() == PLUS || peek() == MINUS) {
                val op = tokens[pos++].type
                val right = parseTerm()
                left = if (op == PLUS) left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseExponent()
            while (peek() == MUL || peek() == DIV) {
                val op = tokens[pos++].type
                val right = parseExponent()
                left = if (op == MUL) left * right else left / right
            }
            return left
        }

        private fun parseExponent(): Double {
            if (peek() == PLUS || peek() == MINUS) {
                val value = parseUnary()
                if (peek() == POW) throw SyntaxError()
                return value
            }
            val base = parsePrimary()
            if (peek() == POW) {
                pos++
                val exponent = parseExponent()
                return Math.pow(base, exponent)
            }
            return base
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                PLUS -> { pos++; parseUnary() }
                MINUS -> { pos++; -parseUnary() }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            val t = peek()
            if (t == NUM) {
                val value = tokens[pos++].value
                if (peek() == NUM || peek() == LPAREN) throw SyntaxError()
                return value
            }
            if (t == LPAREN) {
                pos++
                val value = parseExpression()
                if (peek() != RPAREN) throw SyntaxError()
                pos++
                // (2)(3) is a call in JS: an error here
                if (peek() == NUM || peek() == LPAREN) throw SyntaxError()
                return value
            }
            throw SyntaxError()
        }
    }
}
