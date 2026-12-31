package com.example.data.repository

import com.example.data.model.ChantType
import com.example.data.model.ChatMessage
import com.example.data.model.SupporterProfile
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing fan chat.")
    }

    fun observeProfile(userId: String): Flow<SupporterProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Profile stream user mismatch." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        SupporterProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUsername(username: String): Result<Unit> {
        val cleanName = username.trim()
        if (cleanName.length !in 2..24) {
            return Result.failure(IllegalArgumentException("Handle must be between 2 and 24 characters."))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "username" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to cleanName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    fun observeMessages(currentUserId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId) { "Chat stream user mismatch." }
        val path = "chat_messages"
        emitAll(
            db.collection(path)
                .whereEqualTo("roomId", ChatMessage.ROOM_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<ChatMessage>(
                            { it.createdAt?.toDate()?.time ?: Timestamp.now().toDate().time },
                            { it.id }
                        )
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        authorName: String,
        authorType: String,
        text: String
    ): Result<Unit> {
        val cleanName = authorName.trim().take(32)
        val cleanText = text.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Set a supporter handle (at least 2 characters) first."))
        }
        if (cleanText.isEmpty() || cleanText.length > 1500) {
            return Result.failure(IllegalArgumentException("Message must be between 1 and 1500 characters."))
        }
        if (authorType != ChatMessage.AUTHOR_FAN && authorType != ChatMessage.AUTHOR_PUNDIT) {
            return Result.failure(IllegalArgumentException("Invalid author type."))
        }
        var docPath = "chat_messages"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("chat_messages").document()
            docPath = docRef.path
            val payload = mapOf(
                "roomId" to ChatMessage.ROOM_ID,
                "senderId" to uid,
                "authorName" to cleanName,
                "authorType" to authorType,
                "text" to cleanText,
                "chantJoyCount" to 0L,
                "chantSabujCount" to 0L,
                "chantMarinersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reactWithChant(messageId: String, chant: ChantType): Result<Unit> {
        if (messageId.isBlank()) {
            return Result.failure(IllegalArgumentException("Message ID must not be blank."))
        }
        var docPath = "chat_messages/$messageId"
        return try {
            requireUserId()
            val docRef = db.collection("chat_messages").document(messageId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    chant.fieldName to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> {
        if (messageId.isBlank()) {
            return Result.failure(IllegalArgumentException("Message ID must not be blank."))
        }
        var docPath = "chat_messages/$messageId"
        return try {
            requireUserId()
            val docRef = db.collection("chat_messages").document(messageId)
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
}
