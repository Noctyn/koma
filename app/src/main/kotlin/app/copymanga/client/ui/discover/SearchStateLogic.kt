package app.copymanga.client.ui.discover

internal fun resolveQueryInputState(
    state: CopyMangaSearchScreenModel.State,
    value: String,
): CopyMangaSearchScreenModel.State =
    state.copy(query = value, isQueryDirty = value.trim() != state.lastSearchedQuery)

internal fun resolveClearQueryState(
    state: CopyMangaSearchScreenModel.State,
): CopyMangaSearchScreenModel.State =
    state.copy(
        query = "",
        lastSearchedQuery = "",
        isQueryDirty = false,
        hasSearched = false,
        isLoading = false,
        isRefreshing = false,
        total = 0,
        hasMore = false,
        comics = emptyList(),
        books = emptyList(),
        cartoons = emptyList(),
        portraits = emptyList(),
        error = null,
        paginationError = null,
    )

internal fun resolveRestoreHistoryState(
    state: CopyMangaSearchScreenModel.State,
    snapshot: List<String>,
): CopyMangaSearchScreenModel.State =
    state.copy(history = snapshot.distinct().take(15))

internal fun encodeHistoryOrder(items: List<String>, separator: String = "\u001F"): String =
    items.joinToString(separator)

internal fun decodeHistoryOrder(
    raw: String,
    legacySet: Set<String>,
    separator: String = "\u001F",
): List<String> {
    if (raw.isNotBlank()) {
        return raw.split(separator).map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }
    return legacySet.toList().reversed()
}

internal fun removeHistoryTerm(history: List<String>, target: String): List<String> {
    val cleanTarget = target.trim()
    if (cleanTarget.isEmpty()) return history
    return history.filterNot { it.trim() == cleanTarget }
}
