package com.example.util

/**
 * Represents a single user who has seen a chat message or community post.
 */
data class ChatSeenViewer(
  val uid: String,
  val name: String,
)

/**
 * Parses a Firestore `seenByEntries` item written as `"uid::DisplayName"` (or legacy `"uid:DisplayName"`).
 * Always strips delimiter colons cleanly so display names never start with a stray `:`.
 */
fun parseSeenByEntry(entry: String): ChatSeenViewer? {
  val trimmed = entry.trim()
  if (trimmed.isBlank()) return null
  val doubleIdx = trimmed.indexOf("::")
  return if (doubleIdx >= 0) {
    val uid = trimmed.substring(0, doubleIdx).trim()
    val name = trimmed.substring(doubleIdx + 2).trim()
    if (uid.isBlank()) null else ChatSeenViewer(uid = uid, name = name)
  } else {
    val singleIdx = trimmed.indexOf(':')
    if (singleIdx < 0) {
      null
    } else {
      val uid = trimmed.substring(0, singleIdx).trim()
      val name = trimmed.substring(singleIdx + 1).trim()
      if (uid.isBlank()) null else ChatSeenViewer(uid = uid, name = name)
    }
  }
}

/**
 * Resolves all distinct non-author viewers who have seen a message/post, combining `seenByEntries`
 * and `seenByUids` while preferring live traveler profile names when available.
 */
fun resolveOtherSeenViewers(
  seenByEntries: List<String>,
  seenByUids: List<String>,
  authorUid: String,
  nameLookup: (String) -> String?,
  fallbackLabel: String = "Member",
): List<ChatSeenViewer> {
  val viewersByUid = LinkedHashMap<String, ChatSeenViewer>()
  for (entry in seenByEntries) {
    val parsed = parseSeenByEntry(entry) ?: continue
    if (parsed.uid == authorUid) continue
    val liveName = nameLookup(parsed.uid)?.trim().orEmpty()
    val resolvedName = liveName.ifBlank { parsed.name.ifBlank { fallbackLabel } }
    viewersByUid[parsed.uid] = ChatSeenViewer(uid = parsed.uid, name = resolvedName)
  }
  for (rawUid in seenByUids) {
    val uid = rawUid.trim()
    if (uid.isBlank() || uid == authorUid || uid in viewersByUid) continue
    val resolvedName = nameLookup(uid)?.trim().orEmpty().ifBlank { fallbackLabel }
    viewersByUid[uid] = ChatSeenViewer(uid = uid, name = resolvedName)
  }
  return viewersByUid.values.toList()
}

/**
 * WhatsApp-style group read-receipt check:
 * Returns `true` only when there is at least one other member in the group (`groupMemberUids`
 * excluding `authorUid`) AND every other group member has read the message.
 */
fun isSeenByAllGroupMembers(
  groupMemberUids: List<String>,
  seenByUids: List<String>,
  seenByEntries: List<String>,
  authorUid: String,
): Boolean {
  val otherMembers =
    groupMemberUids
      .map { it.trim() }
      .filter { it.isNotEmpty() && it != authorUid }
      .distinct()
  if (otherMembers.isEmpty()) return false
  val seenSet = buildSet {
    seenByUids.forEach { raw ->
      val uid = raw.trim()
      if (uid.isNotEmpty()) add(uid)
    }
    seenByEntries.forEach { entry ->
      parseSeenByEntry(entry)?.uid?.takeIf { it.isNotEmpty() }?.let { add(it) }
    }
  }
  return otherMembers.all { it in seenSet }
}

