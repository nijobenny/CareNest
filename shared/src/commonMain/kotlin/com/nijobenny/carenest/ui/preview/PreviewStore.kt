package com.nijobenny.carenest.ui.preview

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nijobenny.carenest.data.AuthService
import com.nijobenny.carenest.data.DocStore
import com.nijobenny.carenest.data.InstantFlow
import com.nijobenny.carenest.data.Where
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** In-memory [DocStore] for Compose previews: every read is available synchronously. */
class PreviewDocStore : DocStore {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val state = MutableStateFlow<Map<String, Map<String, JsonObject>>>(emptyMap())

    /** Synchronous write used to build the sample data. */
    fun <T : Any> putNow(path: String, id: String, serializer: KSerializer<T>, value: T) {
        val obj = json.encodeToJsonElement(serializer, value).jsonObject
        val db = state.value
        state.value = db + (path to (db[path].orEmpty() + (id to obj)))
    }

    private fun matches(obj: JsonObject, where: Where?): Boolean {
        if (where == null) return true
        val field = obj[where.field] as? JsonPrimitive ?: return false
        return field.content == where.value.toString()
    }

    private fun <T> listNow(path: String, serializer: KSerializer<T>, where: Where?): List<T> =
        state.value[path].orEmpty().values.filter { matches(it, where) }.mapNotNull { runCatching { json.decodeFromJsonElement(serializer, it) }.getOrNull() }

    private fun <T> docNow(path: String, id: String, serializer: KSerializer<T>): T? =
        state.value[path]?.get(id)?.let { runCatching { json.decodeFromJsonElement(serializer, it) }.getOrNull() }

    override fun <T> observe(path: String, serializer: KSerializer<T>, where: Where?): Flow<List<T>> =
        InstantFlow(listNow(path, serializer, where), state.map { listNow(path, serializer, where) })

    override fun <T> observeDoc(path: String, id: String, serializer: KSerializer<T>): Flow<T?> =
        InstantFlow(docNow(path, id, serializer), state.map { docNow(path, id, serializer) })

    override suspend fun <T> get(path: String, id: String, serializer: KSerializer<T>): T? = docNow(path, id, serializer)

    override suspend fun <T> list(path: String, serializer: KSerializer<T>, where: Where?): List<T> = listNow(path, serializer, where)

    override suspend fun <T : Any> put(path: String, id: String, serializer: KSerializer<T>, value: T) = putNow(path, id, serializer, value)

    override suspend fun delete(path: String, id: String) {
        val db = state.value
        state.value = db + (path to (db[path].orEmpty() - id))
    }
}

/** Nobody is signed in to anything real in a preview. */
object PreviewAuth : AuthService {
    override suspend fun currentUid(): String? = null
    override suspend fun signIn(email: String, password: String): String = "preview"
    override suspend fun signUp(email: String, password: String): String = "preview"
    override suspend fun signOut() {}
}

/** Preferences kept in memory (DataStore needs a file on a real device). */
class MemoryDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val next = transform(state.value)
        state.value = next
        return next
    }
}
