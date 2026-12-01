package com.nijobenny.carenest.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.Query
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer

/** [DocStore] backed by Cloud Firestore (real-time listeners, offline cache included). */
class FirestoreDocStore : DocStore {
    private val db get() = Firebase.firestore

    private fun query(path: String, where: Where?): Query {
        val collection = db.collection(path)
        return if (where == null) collection else collection.where { where.field equalTo where.value }
    }

    override fun <T> observe(path: String, serializer: KSerializer<T>, where: Where?): Flow<List<T>> =
        query(path, where).snapshots.map { snapshot ->
            snapshot.documents.mapNotNull { doc -> runCatching { doc.data(serializer) }.getOrNull() }
        }

    override fun <T> observeDoc(path: String, id: String, serializer: KSerializer<T>): Flow<T?> =
        db.collection(path).document(id).snapshots.map { doc ->
            if (doc.exists) runCatching { doc.data(serializer) }.getOrNull() else null
        }

    override suspend fun <T> get(path: String, id: String, serializer: KSerializer<T>): T? {
        val doc = db.collection(path).document(id).get()
        return if (doc.exists) doc.data(serializer) else null
    }

    override suspend fun <T> list(path: String, serializer: KSerializer<T>, where: Where?): List<T> =
        query(path, where).get().documents.mapNotNull { doc -> runCatching { doc.data(serializer) }.getOrNull() }

    override suspend fun <T : Any> put(path: String, id: String, serializer: KSerializer<T>, value: T) {
        db.collection(path).document(id).set(serializer, value)
    }

    override suspend fun delete(path: String, id: String) {
        db.collection(path).document(id).delete()
    }
}
