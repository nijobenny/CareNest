package com.nijobenny.carenest.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

private typealias Db = Map<String, Map<String, JsonObject>>

/**
 * Offline [DocStore]: documents live in memory as JSON and are saved to DataStore shortly
 * after each change. Used when no Firebase project is configured, so the app is fully
 * usable straight after cloning the repo.
 */
class LocalDocStore(private val dataStore: DataStore<Preferences>) : DocStore {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val key = stringPreferencesKey("local_db_v1")
    private val state = MutableStateFlow<Db>(emptyMap())
    private val loadLock = Mutex()
    private var loaded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var saveJob: Job? = null
    private val dbSerializer = MapSerializer(String.serializer(), MapSerializer(String.serializer(), JsonObject.serializer()))

    private suspend fun ensureLoaded() {
        if (loaded) return
        loadLock.withLock {
            if (loaded) return
            val raw = dataStore.data.first()[key]
            if (raw != null) {
                runCatching { json.decodeFromString(dbSerializer, raw) }.getOrNull()?.let { state.value = it }
            }
            loaded = true
        }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(300)
            val snapshot = json.encodeToString(dbSerializer, state.value)
            dataStore.edit { it[key] = snapshot }
        }
    }

    private fun matches(obj: JsonObject, where: Where?): Boolean {
        if (where == null) return true
        val field = obj[where.field] as? JsonPrimitive ?: return false
        return field.content == where.value.toString()
    }

    private fun <T> decode(serializer: KSerializer<T>, obj: JsonObject): T? =
        runCatching { json.decodeFromJsonElement(serializer, obj) }.getOrNull()

    override fun <T> observe(path: String, serializer: KSerializer<T>, where: Where?): Flow<List<T>> = flow {
        ensureLoaded()
        emitAll(
            state.map { db -> db[path].orEmpty().values.filter { matches(it, where) } }
                .distinctUntilChanged()
                .map { objects -> objects.mapNotNull { decode(serializer, it) } },
        )
    }

    override fun <T> observeDoc(path: String, id: String, serializer: KSerializer<T>): Flow<T?> = flow {
        ensureLoaded()
        emitAll(state.map { it[path]?.get(id) }.distinctUntilChanged().map { obj -> obj?.let { decode(serializer, it) } })
    }

    override suspend fun <T> get(path: String, id: String, serializer: KSerializer<T>): T? {
        ensureLoaded()
        return state.value[path]?.get(id)?.let { decode(serializer, it) }
    }

    override suspend fun <T> list(path: String, serializer: KSerializer<T>, where: Where?): List<T> {
        ensureLoaded()
        return state.value[path].orEmpty().values.filter { matches(it, where) }.mapNotNull { decode(serializer, it) }
    }

    override suspend fun <T : Any> put(path: String, id: String, serializer: KSerializer<T>, value: T) {
        ensureLoaded()
        val obj = json.encodeToJsonElement(serializer, value).jsonObject
        state.update { db -> db + (path to (db[path].orEmpty() + (id to obj))) }
        scheduleSave()
    }

    override suspend fun delete(path: String, id: String) {
        ensureLoaded()
        state.update { db -> db + (path to (db[path].orEmpty() - id)) }
        scheduleSave()
    }

    /** Wipes everything (Settings → reset demo data). */
    suspend fun clear() {
        ensureLoaded()
        state.value = emptyMap()
        dataStore.edit { it.remove(key) }
    }
}
