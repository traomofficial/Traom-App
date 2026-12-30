package com.example.util

/**
 * Splits a raw search query into normalized lowercase non-blank tokens.
 */
fun tokenizeChatSearchQuery(query: String): List<String> =
  query
    .trim()
    .split(Regex("\\s+"))
    .map { it.trim().lowercase() }
    .filter { it.isNotEmpty() }

/**
 * Returns true if every whitespace-separated token in [query] matches (case-insensitively)
 * at least one of the provided [fields]. Empty/blank queries always match.
 */
fun matchesChatSearchQuery(
  query: String,
  vararg fields: String,
): Boolean {
  val tokens = tokenizeChatSearchQuery(query)
  if (tokens.isEmpty()) return true
  val normalizedFields = fields.map { it.lowercase() }
  return tokens.all { token ->
    normalizedFields.any { field -> field.contains(token) }
  }
}

/**
 * Computes sorted, merged, non-overlapping [IntRange] character spans in [text] matching any
 * token in [query] (case-insensitively). Safe with arbitrary punctuation/special characters.
 */
fun findSearchHighlightRanges(
  text: String,
  query: String,
): List<IntRange> {
  if (text.isEmpty()) return emptyList()
  val tokens = tokenizeChatSearchQuery(query).distinct()
  if (tokens.isEmpty()) return emptyList()

  val lowerText = text.lowercase()
  val rawRanges = mutableListOf<IntRange>()
  for (token in tokens) {
    var startIndex = 0
    while (startIndex <= lowerText.length - token.length) {
      val found = lowerText.indexOf(token, startIndex)
      if (found < 0) break
      rawRanges.add(found until (found + token.length))
      startIndex = found + token.length
    }
  }
  if (rawRanges.isEmpty()) return emptyList()

  rawRanges.sortWith(compareBy<IntRange> { it.first }.thenBy { it.last })
  val merged = mutableListOf<IntRange>()
  for (range in rawRanges) {
    val prev = merged.lastOrNull()
    if (prev == null || range.first > prev.last + 1) {
      merged.add(range)
    } else if (range.last > prev.last) {
      merged[merged.lastIndex] = prev.first..range.last
    }
  }
  return merged
}
