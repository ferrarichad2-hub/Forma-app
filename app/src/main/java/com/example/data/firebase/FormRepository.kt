package com.example.data.firebase

import com.example.data.model.AnswerEntry
import com.example.data.model.FormAccent
import com.example.data.model.FormCategory
import com.example.data.model.FormQuestion
import com.example.data.model.FormResponse
import com.example.data.model.FormStatus
import com.example.data.model.FormTemplate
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FormRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Você precisa entrar com o Google antes de acessar os formulários.")
    }

    fun observeForms(userId: String): Flow<List<FormTemplate>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid/forms"
        emitAll(
            db.collection("users").document(uid).collection("forms")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FormTemplate::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeForm(userId: String, formId: String): Flow<FormTemplate?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        require(formId.isNotBlank()) { "ID do formulário inválido." }
        val path = "users/$uid/forms/$formId"
        emitAll(
            db.collection("users").document(uid).collection("forms").document(formId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FormTemplate::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeResponses(userId: String, formId: String): Flow<List<FormResponse>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        require(formId.isNotBlank()) { "ID do formulário inválido." }
        val path = "users/$uid/forms/$formId/responses"
        emitAll(
            db.collection("users").document(uid).collection("forms").document(formId)
                .collection("responses")
                .orderBy("submittedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FormResponse::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createForm(
        userId: String,
        title: String,
        description: String,
        category: FormCategory,
        accent: FormAccent,
        status: FormStatus,
        questions: List<FormQuestion>
    ): Result<String> {
        var docPath = "users/$userId/forms"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "O título do formulário é obrigatório." }
            val cleanDescription = description.trim().take(500)
            val cleanQuestions = questions.take(30).map { it.toFirestoreMap() }

            val docRef = db.collection("users").document(uid).collection("forms").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to cleanDescription,
                "category" to category.name,
                "accentColorKey" to accent.name,
                "status" to status.name,
                "questions" to cleanQuestions,
                "responseCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateForm(
        userId: String,
        formId: String,
        title: String,
        description: String,
        category: FormCategory,
        accent: FormAccent,
        status: FormStatus,
        questions: List<FormQuestion>
    ): Result<Unit> {
        var docPath = "users/$userId/forms/$formId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            require(formId.isNotBlank()) { "ID do formulário inválido." }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "O título do formulário é obrigatório." }

            val docRef = db.collection("users").document(uid).collection("forms").document(formId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(500),
                    "category" to category.name,
                    "accentColorKey" to accent.name,
                    "status" to status.name,
                    "questions" to questions.take(30).map { it.toFirestoreMap() },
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

    suspend fun updateFormStatus(
        userId: String,
        formId: String,
        status: FormStatus
    ): Result<Unit> {
        var docPath = "users/$userId/forms/$formId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            require(formId.isNotBlank()) { "ID do formulário inválido." }

            val docRef = db.collection("users").document(uid).collection("forms").document(formId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "status" to status.name,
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

    suspend fun duplicateForm(userId: String, source: FormTemplate): Result<String> {
        val copyTitle = "${source.title.take(108)} (Cópia)".trim()
        return createForm(
            userId = userId,
            title = copyTitle,
            description = source.description,
            category = source.formCategory,
            accent = source.formAccent,
            status = FormStatus.DRAFT,
            questions = source.questions
        )
    }

    suspend fun deleteForm(userId: String, formId: String): Result<Unit> {
        var docPath = "users/$userId/forms/$formId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            require(formId.isNotBlank()) { "ID do formulário inválido." }

            val formRef = db.collection("users").document(uid).collection("forms").document(formId)
            docPath = formRef.path

            // Delete subcollection responses first in chunks of 400
            val responsesSnapshot = formRef.collection("responses").get().await()
            if (!responsesSnapshot.isEmpty) {
                responsesSnapshot.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            formRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitResponse(
        userId: String,
        formId: String,
        respondentName: String,
        answers: List<AnswerEntry>,
        completionSeconds: Long
    ): Result<Unit> {
        var docPath = "users/$userId/forms/$formId/responses"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            require(formId.isNotBlank()) { "ID do formulário inválido." }

            val formRef = db.collection("users").document(uid).collection("forms").document(formId)
            val responseRef = formRef.collection("responses").document()
            docPath = responseRef.path

            val cleanName = respondentName.trim().take(100)
            val clampedSeconds = completionSeconds.coerceIn(0L, 86400L)

            val responsePayload = mapOf(
                "userId" to uid,
                "formId" to formId,
                "respondentName" to cleanName,
                "answers" to answers.take(30).map { it.toFirestoreMap() },
                "completionSeconds" to clampedSeconds,
                "submittedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(responseRef, responsePayload)
            batch.update(
                formRef,
                mapOf(
                    "responseCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteResponse(
        userId: String,
        formId: String,
        responseId: String
    ): Result<Unit> {
        var docPath = "users/$userId/forms/$formId/responses/$responseId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            require(formId.isNotBlank() && responseId.isNotBlank()) { "IDs inválidos." }

            val formRef = db.collection("users").document(uid).collection("forms").document(formId)
            val responseRef = formRef.collection("responses").document(responseId)
            docPath = responseRef.path

            db.runTransaction { tx ->
                val formSnap = tx.get(formRef)
                val currentCount = (formSnap.getLong("responseCount") ?: 0L).coerceAtLeast(0L)
                tx.delete(responseRef)
                if (formSnap.exists()) {
                    tx.update(
                        formRef,
                        mapOf(
                            "responseCount" to (currentCount - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
