package com.example.util

import java.util.Stack
import java.util.regex.Pattern

/**
 * Evaluates inline arithmetic expressions entered by the user in financial amount fields.
 * Supports +, -, *, /, decimals, and parentheses.
 * e.g. "450 + 120 * 2" -> 690.0
 *      "1500 - 300"     -> 1200.0
 *      "2500 / 2"       -> 1250.0
 */
object ArithmeticEvaluator {

  fun hasOperator(input: String): Boolean {
    val clean = input.trim()
    return clean.contains("+") ||
      clean.contains("*") ||
      clean.contains("/") ||
      (clean.indexOf("-") > 0) // '-' not at the very start
  }

  fun evaluate(expression: String): Double? {
    val clean = expression.replace(" ", "").replace(",", "")
    if (clean.isBlank()) return null

    // If it's already a plain number, parse directly
    clean.toDoubleOrNull()?.let { return it }

    return try {
      val tokens = tokenize(clean)
      if (tokens.isEmpty()) return null
      val postfix = infixToPostfix(tokens)
      evaluatePostfix(postfix)
    } catch (e: Exception) {
      null
    }
  }

  private fun tokenize(expr: String): List<String> {
    val tokens = mutableListOf<String>()
    var i = 0
    while (i < expr.length) {
      val c = expr[i]
      if (c in "+-*/()") {
        // Handle unary minus: if at start or immediately after another operator or '('
        if (c == '-' && (tokens.isEmpty() || tokens.last() in "+-*/(")) {
          // Unary minus attached to next number
          val sb = StringBuilder("-")
          i++
          while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
            sb.append(expr[i])
            i++
          }
          tokens.add(sb.toString())
          continue
        } else {
          tokens.add(c.toString())
          i++
        }
      } else if (c.isDigit() || c == '.') {
        val sb = StringBuilder()
        while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
          sb.append(expr[i])
          i++
        }
        tokens.add(sb.toString())
      } else {
        i++ // ignore unexpected chars
      }
    }
    return tokens
  }

  private fun precedence(op: String): Int = when (op) {
    "+", "-" -> 1
    "*", "/" -> 2
    else -> 0
  }

  private fun infixToPostfix(tokens: List<String>): List<String> {
    val output = mutableListOf<String>()
    val stack = Stack<String>()

    for (token in tokens) {
      when {
        token.toDoubleOrNull() != null -> output.add(token)
        token == "(" -> stack.push(token)
        token == ")" -> {
          while (stack.isNotEmpty() && stack.peek() != "(") {
            output.add(stack.pop())
          }
          if (stack.isNotEmpty() && stack.peek() == "(") {
            stack.pop()
          }
        }
        token in listOf("+", "-", "*", "/") -> {
          while (stack.isNotEmpty() && precedence(stack.peek()) >= precedence(token)) {
            output.add(stack.pop())
          }
          stack.push(token)
        }
      }
    }

    while (stack.isNotEmpty()) {
      output.add(stack.pop())
    }
    return output
  }

  private fun evaluatePostfix(postfix: List<String>): Double? {
    val stack = Stack<Double>()
    for (token in postfix) {
      val num = token.toDoubleOrNull()
      if (num != null) {
        stack.push(num)
      } else if (token in listOf("+", "-", "*", "/")) {
        if (stack.size < 2) return null
        val b = stack.pop()
        val a = stack.pop()
        val res = when (token) {
          "+" -> a + b
          "-" -> a - b
          "*" -> a * b
          "/" -> if (b == 0.0) return null else a / b
          else -> return null
        }
        stack.push(res)
      }
    }
    return if (stack.size == 1) stack.pop() else null
  }
}
