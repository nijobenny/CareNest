package com.nijobenny.carenest.data

import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer

/** Equality filter on one field. Values must be String, Int, Long or Boolean. */
data class Where(val field: String, val value: Any)

/**
 * A minimal document database: collections addressed by path ("users/abc/vitals"),
 * documents by id. Implemented by Cloud Firestore and by an offline on-device store,
 * so every screen works the same with or without a Firebase project.
 */
interface DocStore {
    fun <T> observe(path: String, serializer: KSerializer<T>, where: Where? = null): Flow<List<T>>
    fun <T> observeDoc(path: String, id: String, serializer: KSerializer<T>): Flow<T?>
    suspend fun <T> get(path: String, id: String, serializer: KSerializer<T>): T?
    suspend fun <T> list(path: String, serializer: KSerializer<T>, where: Where? = null): List<T>
    suspend fun <T : Any> put(path: String, id: String, serializer: KSerializer<T>, value: T)
    suspend fun delete(path: String, id: String)
}

private const val ID_CHARS = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"

/** Random 20-character document id, like Firestore's auto ids. */
fun newId(): String = buildString { repeat(20) { append(ID_CHARS[kotlin.random.Random.nextInt(ID_CHARS.length)]) } }

/**
 * A flow that also knows its current value. The preview store returns these, so screens can
 * draw real data in the very first frame of a Compose preview (where effects never run).
 */
@OptIn(ExperimentalForInheritanceCoroutinesApi::class)
class InstantFlow<T>(val current: T, private val upstream: Flow<T>) : Flow<T> by upstream

/** [map] that keeps an [InstantFlow]'s current value. */
fun <A, B> Flow<A>.mapNow(transform: (A) -> B): Flow<B> =
    if (this is InstantFlow<A>) InstantFlow(transform(current), map { transform(it) }) else map { transform(it) }
