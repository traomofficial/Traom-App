package com.example.util

/**
 * Ensures the first non-whitespace character of user input is uppercase.
 * Uses 1:1 char uppercasing (`uppercaseChar()`) so cursor positions in
 * Compose TextFields never drift when typing on soft or hardware keyboards.
 */
fun autoCapitalizeFirstLetter(input: String): String {
  if (input.isEmpty()) return input
  val firstIdx = input.indexOfFirst { !it.isWhitespace() }
  if (firstIdx < 0) return input
  val ch = input[firstIdx]
  if (!ch.isLowerCase()) return input
  val upper = ch.uppercaseChar()
  if (upper == ch) return input
  return buildString(input.length) {
    append(input, 0, firstIdx)
    append(upper)
    if (firstIdx + 1 < input.length) {
      append(input, firstIdx + 1, input.length)
    }
  }
}
