package com.flxrs.dankchat.utils.extensions

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.transformLatest

inline fun <T, R> Flow<T?>.flatMapLatestOrDefault(
    defaultValue: R,
    crossinline transform: suspend (value: T) -> Flow<R>,
): Flow<R> = transformLatest {
    when (it) {
        null -> emit(defaultValue)
        else -> emitAll(transform(it))
    }
}

inline val <T> SharedFlow<T>.firstValue: T
    get() = replayCache.first()

inline val <T> SharedFlow<T>.firstValueOrNull: T?
    get() = replayCache.firstOrNull()
