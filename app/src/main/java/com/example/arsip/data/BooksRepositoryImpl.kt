// File: data/BooksRepositoryImpl.kt

package com.example.arsip.data

import android.net.Uri
import com.example.arsip.upload.ImageUploader
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject

class BooksRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val uploader: ImageUploader
) : BooksRepository {

    private fun DocumentSnapshot.toBookSafe(): Book? {
        if (!exists()) return null
        return runCatching {
            val rawCreated = get("createdAt")
            val ts = when (rawCreated) {
                is Timestamp -> rawCreated
                is Date -> Timestamp(rawCreated)
                is Long -> Timestamp(Date(rawCreated))
                else -> Timestamp.now()
            }
            @Suppress("UNCHECKED_CAST")
            val urls = (get("imageUrls") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            Book(
                id = id,
                title = getString("title") ?: "",
                author = getString("author") ?: "",
                desc = getString("desc") ?: "",
                imageUrls = urls,
                ownerId = getString("ownerId") ?: "",
                ownerName = getString("ownerName") ?: "",
                ownerPhone = getString("ownerPhone") ?: "",
                ownerPhotoUrl = getString("ownerPhotoUrl") ?: "",
                category = getString("category") ?: "",
                addressText = getString("addressText") ?: "",
                isAvailable = getBoolean("isAvailable") ?: true,
                lat = (get("lat") as? Number)?.toDouble(),
                lng = (get("lng") as? Number)?.toDouble(),
                createdAt = ts
            )
        }.getOrNull()
    }

    override fun myBooksFlow(): Flow<List<Book>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        var last = emptyList<Book>()

        val reg = db.collection("books")
            .whereEqualTo("ownerId", uid)
            .addSnapshotListener { snap, e ->
                if (e != null) {
                    trySend(last)
                    return@addSnapshotListener
                }
                val items = snap?.documents?.mapNotNull { doc ->
                    doc.toBookSafe()
                }.orEmpty()
                    .sortedByDescending { it.createdAt.toDate().time }

                last = items
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    override fun allBooksFlow(): Flow<List<Book>> = callbackFlow {
        var last = emptyList<Book>()

        val reg = db.collection("books")
            .addSnapshotListener { snap, e ->
                if (e != null) {
                    trySend(last)
                    return@addSnapshotListener
                }
                val items = snap?.documents?.mapNotNull { doc ->
                    doc.toBookSafe()
                }.orEmpty()
                    .sortedByDescending { it.createdAt.toDate().time }

                last = items
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun addBook(
        title: String,
        author: String,
        desc: String,
        category: String,
        images: List<Uri>,
        addressText: String,
        lat: Double?, lng: Double?
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("User belum login")
        val userDoc = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
        val ownerName = userDoc?.getString("displayName").orEmpty()
        val ownerPhone = (userDoc?.get("phoneNumber") ?: userDoc?.get("phone") ?: userDoc?.get("whatsapp"))?.toString().orEmpty()
        val ownerPhotoUrl = userDoc?.getString("photoUrl").orEmpty()

        val urls = images.map { uploader.uploadOne(it) }
        val entity = Book(
            title = title,
            author = author,
            desc = desc,
            category = category,
            imageUrls = urls,
            ownerId = uid,
            ownerName = ownerName,
            ownerPhone = ownerPhone,
            ownerPhotoUrl = ownerPhotoUrl,
            addressText = addressText,
            lat = lat,
            lng = lng
        )
        db.collection("books").add(entity).await()
    }

    override suspend fun updateBook(
        bookId: String,
        title: String,
        author: String,
        desc: String,
        category: String,
        addressText: String,
        lat: Double?,
        lng: Double?
    ) {
        db.collection("books").document(bookId).update(
            mapOf(
                "title" to title,
                "author" to author,
                "desc" to desc,
                "category" to category,
                "addressText" to addressText,
                "lat" to lat,
                "lng" to lng
            )
        ).await()
    }

    override suspend fun getMyAddress(): Triple<String, Double?, Double?> {
        val uid = auth.currentUser?.uid ?: return Triple("", null, null)
        return runCatching {
            val d = db.collection("users").document(uid).get().await()
            val t = d.getString("addressText") ?: ""
            val la = (d.get("lat") as? Number)?.toDouble()
            val ln = (d.get("lng") as? Number)?.toDouble()
            Triple(t, la, ln)
        }.getOrElse { Triple("", null, null) }
    }

    override fun getBook(id: String): Flow<Book?> = callbackFlow {
        if (id.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val reg = db.collection("books").document(id)
            .addSnapshotListener { snap, e ->
                if (e != null || snap == null || !snap.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snap.toBookSafe())
            }
        awaitClose { reg.remove() }
    }

    override suspend fun updateAvailability(id: String, isAvailable: Boolean) {
        db.collection("books").document(id).update("isAvailable", isAvailable).await()
    }

    override suspend fun deleteBook(id: String) {
        db.collection("books").document(id).delete().await()
    }

    override fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }
}