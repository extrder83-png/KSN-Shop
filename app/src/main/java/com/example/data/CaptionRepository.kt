package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CaptionCategory
import com.example.model.CaptionItem
import com.example.model.DefaultSeedData
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CaptionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("অ্যাডমিন কাজের আগে Google দিয়ে লগইন করুন।")

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
        return if (cleaned.isNotBlank()) cleaned.take(64) else "cat_${System.currentTimeMillis()}"
    }

    fun observeCategories(): Flow<List<CaptionCategory>> =
        db.collection(COLLECTION_CATEGORIES)
            .orderBy("order", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CaptionCategory::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, COLLECTION_CATEGORIES)
                throw error
            }

    fun observeCaptions(): Flow<List<CaptionItem>> =
        db.collection(COLLECTION_CAPTIONS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CaptionItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, COLLECTION_CAPTIONS)
                throw error
            }

    suspend fun checkAdminRole(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (AuthHelper.isBootstrappedAdminEmail(email, emailVerified)) return true
        if (uid.isBlank()) return false
        return try {
            val doc = db.collection(COLLECTION_ADMINS).document(uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$COLLECTION_ADMINS/$uid")
            false
        }
    }

    suspend fun addCategory(
        name: String,
        emoji: String,
        order: Long,
        preferredId: String? = null,
    ): Result<String> {
        val trimmedName = name.trim()
        val trimmedEmoji = emoji.trim().ifEmpty { "✨" }
        var docPath = COLLECTION_CATEGORIES
        return try {
            val uid = requireUserId()
            require(trimmedName.length in 1..40) { "ক্যাটাগরির নাম ১ থেকে ৪০ অক্ষরের মধ্যে হতে হবে।" }
            require(trimmedEmoji.length in 1..16) { "ইমোজি সঠিক নয়।" }
            val safeOrder = order.coerceIn(0L, 1000L)
            val docRef = if (!preferredId.isNullOrBlank()) {
                db.collection(COLLECTION_CATEGORIES).document(sanitizeDocId(preferredId))
            } else {
                db.collection(COLLECTION_CATEGORIES).document("cat_${System.currentTimeMillis()}")
            }
            docPath = docRef.path
            val payload = mapOf(
                "name" to trimmedName,
                "emoji" to trimmedEmoji,
                "order" to safeOrder,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        var docPath = "$COLLECTION_CATEGORIES/$categoryId"
        return try {
            requireUserId()
            require(categoryId.isNotBlank()) { "ক্যাটাগরি আইডি পাওয়া যায়নি।" }
            val docRef = db.collection(COLLECTION_CATEGORIES).document(categoryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureCategoryExists(category: CaptionCategory): Result<Unit> {
        val docPath = "$COLLECTION_CATEGORIES/${category.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection(COLLECTION_CATEGORIES).document(category.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "name" to category.name.trim().take(40),
                        "emoji" to category.emoji.trim().ifEmpty { "✨" }.take(16),
                        "order" to category.order.coerceIn(0L, 1000L),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCaption(
        category: CaptionCategory,
        text: String,
        gradientId: String,
        imageUrl: String?,
    ): Result<Unit> {
        val trimmedText = text.trim()
        val trimmedUrl = imageUrl?.trim().orEmpty()
        var docPath = COLLECTION_CAPTIONS
        return try {
            val uid = requireUserId()
            require(trimmedText.length in 1..600) { "ক্যাপশন ১ থেকে ৬০০ অক্ষরের মধ্যে হতে হবে।" }
            if (trimmedUrl.isNotEmpty()) {
                require(trimmedUrl.startsWith("https://") && trimmedUrl.length <= 1000) {
                    "ছবির লিংক অবশ্যই https:// দিয়ে শুরু হতে হবে।"
                }
            }
            // Guarantee referenced category exists in Firestore for rules integrity
            ensureCategoryExists(category).getOrThrow()

            val docRef = db.collection(COLLECTION_CAPTIONS).document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "categoryId" to category.id,
                "categoryName" to category.name.take(40),
                "categoryEmoji" to category.emoji.ifEmpty { "✨" }.take(16),
                "text" to trimmedText,
                "gradientId" to gradientId,
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (trimmedUrl.isNotEmpty()) {
                payload["imageUrl"] = trimmedUrl
            }
            @Suppress("UNCHECKED_CAST")
            docRef.set(payload.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCaption(
        captionId: String,
        category: CaptionCategory,
        text: String,
        gradientId: String,
        imageUrl: String?,
    ): Result<Unit> {
        val trimmedText = text.trim()
        val trimmedUrl = imageUrl?.trim().orEmpty()
        var docPath = "$COLLECTION_CAPTIONS/$captionId"
        return try {
            requireUserId()
            require(captionId.isNotBlank()) { "ক্যাপশন আইডি পাওয়া যায়নি।" }
            require(trimmedText.length in 1..600) { "ক্যাপশন ১ থেকে ৬০০ অক্ষরের মধ্যে হতে হবে।" }
            if (trimmedUrl.isNotEmpty()) {
                require(trimmedUrl.startsWith("https://") && trimmedUrl.length <= 1000) {
                    "ছবির লিংক অবশ্যই https:// দিয়ে শুরু হতে হবে।"
                }
            }
            ensureCategoryExists(category).getOrThrow()

            val docRef = db.collection(COLLECTION_CAPTIONS).document(captionId)
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "categoryId" to category.id,
                "categoryName" to category.name.take(40),
                "categoryEmoji" to category.emoji.ifEmpty { "✨" }.take(16),
                "text" to trimmedText,
                "gradientId" to gradientId,
                "imageUrl" to trimmedUrl,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCaption(captionId: String): Result<Unit> {
        var docPath = "$COLLECTION_CAPTIONS/$captionId"
        return try {
            requireUserId()
            require(captionId.isNotBlank()) { "ক্যাপশন আইডি পাওয়া যায়নি।" }
            val docRef = db.collection(COLLECTION_CAPTIONS).document(captionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val existingCategories = db.collection(COLLECTION_CATEGORIES).get().await()
            val existingCategoryIds = existingCategories.documents.map { it.id }.toSet()

            for (cat in DefaultSeedData.categories) {
                if (cat.id !in existingCategoryIds) {
                    db.collection(COLLECTION_CATEGORIES).document(cat.id).set(
                        mapOf(
                            "name" to cat.name,
                            "emoji" to cat.emoji,
                            "order" to cat.order,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            val existingCaptions = db.collection(COLLECTION_CAPTIONS).limit(1).get().await()
            if (existingCaptions.isEmpty) {
                for (caption in DefaultSeedData.captions) {
                    db.collection(COLLECTION_CAPTIONS).document(caption.id).set(
                        mapOf(
                            "categoryId" to caption.categoryId,
                            "categoryName" to caption.categoryName,
                            "categoryEmoji" to caption.categoryEmoji,
                            "text" to caption.text,
                            "gradientId" to caption.gradientId,
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_CATEGORIES/$COLLECTION_CAPTIONS")
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_CATEGORIES = "categories"
        const val COLLECTION_CAPTIONS = "captions"
        const val COLLECTION_ADMINS = "admins"
    }
}
