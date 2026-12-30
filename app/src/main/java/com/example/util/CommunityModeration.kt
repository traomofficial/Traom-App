package com.example.util

import java.text.Normalizer

object CommunityModeration {

  const val COMMUNITY_BAN_DURATION_MS: Long = 2L * 60L * 1000L

  data class ModerationResult(
    val isAbusive: Boolean,
    val matchedTerm: String = "",
  )

  private val EXACT_ABUSE_WORDS: Set<String> =
    setOf(
      // English profanity & severe abuse
      "fuck",
      "fucker",
      "fuckers",
      "fucking",
      "fucked",
      "fucks",
      "fuckoff",
      "fuk",
      "fck",
      "fvck",
      "phuck",
      "motherfucker",
      "motherfucking",
      "mf",
      "mofo",
      "shit",
      "shitty",
      "bullshit",
      "dipshit",
      "horseshit",
      "bitch",
      "bitches",
      "bitching",
      "biatch",
      "asshole",
      "arsehole",
      "dumbass",
      "jackass",
      "bastard",
      "bastards",
      "dick",
      "dickhead",
      "dicks",
      "cock",
      "cocks",
      "cocksucker",
      "pussy",
      "cunt",
      "cunts",
      "whore",
      "slut",
      "sluts",
      "prick",
      "wanker",
      "tosser",
      "douche",
      "douchebag",
      "nigger",
      "nigga",
      "fag",
      "faggot",
      "retard",
      "retarded",
      "wtf",
      "stfu",
      "kys",
      "porn",
      "blowjob",
      "handjob",
      // Hindi / Hinglish abusive words & common shorthands
      "mc",
      "bc",
      "bkl",
      "mkc",
      "bkc",
      "bsdk",
      "madarchod",
      "maadarchod",
      "mdrchd",
      "bhenchod",
      "behenchod",
      "bhnchd",
      "behnchod",
      "chutiya",
      "chutiye",
      "chutiyapa",
      "chtiya",
      "chtya",
      "bhosdike",
      "bhosadike",
      "bhosdi",
      "bhosda",
      "bhosad",
      "gandu",
      "gaandu",
      "gaand",
      "gand",
      "gandmara",
      "lund",
      "lauda",
      "lavda",
      "laude",
      "lawda",
      "lawde",
      "lodu",
      "laudu",
      "chut",
      "choot",
      "chootiya",
      "randi",
      "raand",
      "harami",
      "haramkhor",
      "haramzada",
      "haramzadi",
      "kamina",
      "kamine",
      "kaminey",
      "kutta",
      "kutti",
      "kutte",
      "saala",
      "saale",
      "saali",
      "chinal",
      "chinaal",
      "jhatu",
      "jhaatu",
      "tatti",
      "suar",
      "suwar",
      "betichod",
      "bhadwa",
      "bhadwe",
      "chakka",
      "hijra",
      "tatte",
    )

  // Unambiguous multi-character abuse roots safe for substring checks without triggering on place names
  private val SUBSTRING_ABUSE_ROOTS: List<String> =
    listOf(
      "motherfuck",
      "fuck",
      "bitch",
      "asshole",
      "arsehole",
      "bastard",
      "bullshit",
      "dipshit",
      "cocksucker",
      "dickhead",
      "douchebag",
      "faggot",
      "nigger",
      "nigga",
      "madarchod",
      "maadarchod",
      "bhenchod",
      "behenchod",
      "behnchod",
      "betichod",
      "bhosdike",
      "bhosadike",
      "bhosda",
      "chutiya",
      "chutiyapa",
      "haramkhor",
      "haramzada",
      "haramzadi",
      "gandu",
      "gaandu",
      "gandmara",
    )

  private val MULTI_WORD_ABUSE_PHRASES: List<String> =
    listOf(
      "maa ki chut",
      "ma ki chut",
      "teri maa",
      "teri ma",
      "behen ki",
      "bhen ki",
      "tera baap",
      "ullu ka pattha",
      "son of a bitch",
      "piece of shit",
      "go fuck yourself",
      "fuck you",
      "fuck off",
      "suck my dick",
    )

  private val DEVANAGARI_ABUSE_WORDS: List<String> =
    listOf(
      "चूतिया",
      "मादरचोद",
      "बहनचोद",
      "भोसड़ीके",
      "गांडू",
      "रंडी",
      "हरामी",
      "कमीना",
      "लौड़ा",
      "लंड",
    )

  private val SPLIT_WHITESPACE_REGEX = Regex("\\s+")
  private val TRIM_PUNCTUATION_REGEX = Regex("^[^a-z0-9@!$*+]+|[^a-z0-9@!$*+]+$")
  private val NON_ALNUM_REGEX = Regex("[^a-z0-9]")
  private val COLLAPSE_3PLUS_REGEX = Regex("(.)\\1{2,}")
  private val COLLAPSE_ALL_REPEATS_REGEX = Regex("(.)\\1+")

  fun inspect(vararg fields: String): ModerationResult {
    for (raw in fields) {
      val result = inspectSingle(raw)
      if (result.isAbusive) return result
    }
    return ModerationResult(isAbusive = false)
  }

  fun containsAbusiveLanguage(text: String): Boolean = inspectSingle(text).isAbusive

  fun formatBanCountdown(remainingSeconds: Long): String {
    val safeSec = remainingSeconds.coerceAtLeast(0L)
    val mins = safeSec / 60L
    val secs = safeSec % 60L
    return "%02d:%02d".format(mins, secs)
  }

  private fun inspectSingle(raw: String): ModerationResult {
    if (raw.isBlank()) return ModerationResult(isAbusive = false)

    for (hindiTerm in DEVANAGARI_ABUSE_WORDS) {
      if (raw.contains(hindiTerm)) {
        return ModerationResult(isAbusive = true, matchedTerm = hindiTerm)
      }
    }

    val strippedAccents =
      Normalizer.Form.NFD
        .let { form -> Normalizer.normalize(raw, form) }
        .replace(Regex("\\p{M}+"), "")
        .lowercase()

    val rawTokens =
      strippedAccents
        .split(SPLIT_WHITESPACE_REGEX)
        .map { it.replace(TRIM_PUNCTUATION_REGEX, "") }
        .filter { it.isNotEmpty() }

    val normalizedTokens = mutableListOf<String>()
    val shortFragmentBuffer = StringBuilder()
    val collapsedFragments = mutableListOf<String>()

    for (token in rawTokens) {
      // Split internal punctuation separators like slash or hyphen so "goa/fuck" or "mc-bc" is tokenized too
      val subParts = token.split(Regex("[-_/\\\\,;:|]+")).filter { it.isNotBlank() }
      for (part in subParts) {
        val leetMapped = mapLeet(part)
        val alphaNumOnly = leetMapped.replace(NON_ALNUM_REGEX, "")
        if (alphaNumOnly.isEmpty()) continue

        // Variant where '*' inside a masked word is also checked (e.g., f*ck -> fck, or common vowel mask)
        val starVariants = expandMaskedWord(part)

        val candidates =
          buildList {
            add(alphaNumOnly)
            add(alphaNumOnly.replace(COLLAPSE_3PLUS_REGEX, "$1$1"))
            add(alphaNumOnly.replace(COLLAPSE_ALL_REPEATS_REGEX, "$1"))
            addAll(starVariants)
          }.distinct()

        for (candidate in candidates) {
          if (candidate in EXACT_ABUSE_WORDS) {
            return ModerationResult(isAbusive = true, matchedTerm = candidate)
          }
          for (root in SUBSTRING_ABUSE_ROOTS) {
            if (candidate.contains(root)) {
              return ModerationResult(isAbusive = true, matchedTerm = root)
            }
          }
        }

        normalizedTokens.add(alphaNumOnly)

        // Track consecutive single-character tokens like "f u c k" or "m c"
        if (alphaNumOnly.length == 1 && alphaNumOnly[0].isLetter()) {
          shortFragmentBuffer.append(alphaNumOnly)
        } else {
          if (shortFragmentBuffer.length >= 2) {
            collapsedFragments.add(shortFragmentBuffer.toString())
          }
          shortFragmentBuffer.clear()
        }
      }
    }
    if (shortFragmentBuffer.length >= 2) {
      collapsedFragments.add(shortFragmentBuffer.toString())
    }

    for (joined in collapsedFragments) {
      val joinedSingle = joined.replace(COLLAPSE_ALL_REPEATS_REGEX, "$1")
      if (joined in EXACT_ABUSE_WORDS || joinedSingle in EXACT_ABUSE_WORDS) {
        return ModerationResult(isAbusive = true, matchedTerm = joined)
      }
      for (root in SUBSTRING_ABUSE_ROOTS) {
        if (joined.contains(root) || joinedSingle.contains(root)) {
          return ModerationResult(isAbusive = true, matchedTerm = root)
        }
      }
    }

    if (normalizedTokens.size >= 2) {
      val normalizedSentence = normalizedTokens.joinToString(" ")
      for (phrase in MULTI_WORD_ABUSE_PHRASES) {
        if (normalizedSentence.contains(phrase)) {
          return ModerationResult(isAbusive = true, matchedTerm = phrase)
        }
      }
    }

    return ModerationResult(isAbusive = false)
  }

  private fun expandMaskedWord(part: String): List<String> {
    if (!part.contains('*') && !part.contains('.')) return emptyList()
    val results = mutableListOf<String>()
    val stripped = mapLeet(part).replace(NON_ALNUM_REGEX, "")
    if (stripped.isNotEmpty()) results.add(stripped)
    // Common single-character masking like "f*ck", "sh*t", "b*tch", "g*ndu", "l*nd", "c*nt"
    if (part.count { it == '*' } == 1) {
      for (vowel in listOf('a', 'e', 'i', 'o', 'u')) {
        val filled = mapLeet(part.replace('*', vowel)).replace(NON_ALNUM_REGEX, "")
        if (filled.isNotEmpty()) results.add(filled)
      }
    }
    return results
  }

  private fun mapLeet(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      sb.append(
        when (ch) {
          '@' -> 'a'
          '4' -> 'a'
          '3' -> 'e'
          '1', '!' -> 'i'
          '0' -> 'o'
          '$', '5' -> 's'
          '7', '+' -> 't'
          else -> ch
        }
      )
    }
    return sb.toString()
  }
}
