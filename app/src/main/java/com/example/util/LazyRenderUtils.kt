package com.example.util

/**
 * Result of slicing a chronological (oldest -> newest) message list into a bounded visible tail
 * for lazy rendering in chat LazyColumns.
 */
data class PagedMessageWindow<T>(
  val visibleItems: List<T>,
  val hiddenOlderCount: Int,
  val hasOlder: Boolean,
)

/**
 * Returns the latest [visibleLimit] items from [messages] while preserving chronological order.
 * Older messages stay unloaded in the LazyColumn until the user scrolls upward or requests them.
 */
fun <T> computePagedMessageWindow(
  messages: List<T>,
  visibleLimit: Int,
): PagedMessageWindow<T> {
  if (messages.isEmpty() || visibleLimit <= 0) {
    return PagedMessageWindow(
      visibleItems = emptyList(),
      hiddenOlderCount = messages.size,
      hasOlder = messages.isNotEmpty(),
    )
  }
  if (messages.size <= visibleLimit) {
    return PagedMessageWindow(
      visibleItems = messages,
      hiddenOlderCount = 0,
      hasOlder = false,
    )
  }
  val startIndex = messages.size - visibleLimit
  return PagedMessageWindow(
    visibleItems = messages.subList(startIndex, messages.size),
    hiddenOlderCount = startIndex,
    hasOlder = true,
  )
}

/**
 * Returns a progressive batch slice for lazy marker / card rendering so initial frames stay fast.
 */
fun <T> takeLazyBatch(
  items: List<T>,
  loadedLimit: Int,
): List<T> {
  if (loadedLimit <= 0) return emptyList()
  return if (items.size <= loadedLimit) items else items.subList(0, loadedLimit)
}
