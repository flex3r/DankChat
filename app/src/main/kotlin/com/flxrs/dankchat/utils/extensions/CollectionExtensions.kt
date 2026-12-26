package com.flxrs.dankchat.utils.extensions

fun <T> MutableCollection<T>.replaceAll(values: Collection<T>) {
    clear()
    addAll(values)
}

inline fun <T> Collection<T>.replaceIf(
    replacement: T,
    predicate: (T) -> Boolean,
): List<T> = map { if (predicate(it)) replacement else it }

@Suppress("DoubleMutabilityForCollection")
inline fun <T> List<T>.chunkedBy(
    maxSize: Int,
    selector: (T) -> Int,
): List<List<T>> {
    val result = mutableListOf<List<T>>()
    var currentChunk = mutableListOf<T>()
    var currentChunkSize = 0
    for (index in indices) {
        val item = get(index)
        val itemSize = selector(item)
        if (currentChunkSize + itemSize > maxSize && currentChunk.isNotEmpty()) {
            result += currentChunk
            currentChunk = mutableListOf()
            currentChunkSize = 0
        }

        currentChunk.add(item)
        currentChunkSize += itemSize
    }

    if (currentChunk.isNotEmpty()) {
        result += currentChunk
    }

    return result
}
