package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FxyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun verifySession(userId: String) {
        val currentUid = auth.currentUser?.uid
            ?: throw IllegalStateException("Sesi berakhir. Silakan masuk dengan Google kembali.")
        check(currentUid == userId && userId.isNotBlank()) {
            "Akses ditolak: akun aktif tidak sesuai."
        }
    }

    fun currentMonthKey(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    // --- Real-time observations ---

    fun observeProjects(userId: String): Flow<List<FxyProject>> {
        val path = "users/$userId/projects"
        return db.collection("users").document(userId).collection("projects")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FxyProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAssets(userId: String): Flow<List<FxyAsset>> {
        val path = "users/$userId/assets"
        return db.collection("users").document(userId).collection("assets")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FxyAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observeJobs(userId: String): Flow<List<FxyJob>> {
        val path = "users/$userId/jobs"
        return db.collection("users").document(userId).collection("jobs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FxyJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observeUsage(userId: String, monthKey: String = currentMonthKey()): Flow<FxyUsage?> {
        val path = "users/$userId/usage/$monthKey"
        return db.collection("users").document(userId).collection("usage").document(monthKey)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(FxyUsage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, userId, OperationType.GET, path)
                throw error
            }
    }

    private fun logIfActiveFirestoreError(
        error: Throwable,
        expectedUid: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(firestoreError, op, path)
        }
    }

    // --- Projects ---

    suspend fun createProject(
        userId: String,
        title: String,
        studioType: StudioType,
        summary: String,
        prompt: String,
        outputText: String = "",
        status: ProjectStatus = ProjectStatus.DRAFT,
        demoMode: Boolean = false
    ): Result<String> {
        var path = "users/$userId/projects"
        return try {
            verifySession(userId)
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Judul proyek wajib diisi." }
            val docRef = db.collection("users").document(userId).collection("projects").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to userId,
                "title" to safeTitle,
                "studioType" to studioType.name,
                "summary" to summary.trim().take(500),
                "prompt" to prompt.trim().take(6000),
                "outputText" to outputText.take(60000),
                "status" to status.name,
                "demoMode" to demoMode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProject(
        userId: String,
        projectId: String,
        title: String? = null,
        summary: String? = null,
        prompt: String? = null,
        outputText: String? = null,
        status: ProjectStatus? = null,
        demoMode: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId/projects/$projectId"
        return try {
            verifySession(userId)
            require(projectId.isNotBlank()) { "ID proyek tidak valid." }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            title?.let {
                val clean = it.trim().take(120)
                require(clean.isNotEmpty()) { "Judul proyek tidak boleh kosong." }
                updates["title"] = clean
            }
            summary?.let { updates["summary"] = it.trim().take(500) }
            prompt?.let { updates["prompt"] = it.trim().take(6000) }
            outputText?.let { updates["outputText"] = it.take(60000) }
            status?.let { updates["status"] = it.name }
            demoMode?.let { updates["demoMode"] = it }

            db.collection("users").document(userId).collection("projects").document(projectId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(userId: String, projectId: String): Result<Unit> {
        val path = "users/$userId/projects/$projectId"
        return try {
            verifySession(userId)
            require(projectId.isNotBlank()) { "ID proyek tidak valid." }
            db.collection("users").document(userId).collection("projects").document(projectId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Assets ---

    suspend fun createAsset(
        userId: String,
        projectId: String,
        name: String,
        assetType: AssetType,
        studioType: StudioType,
        content: String,
        exportFormat: ExportFormat,
        demoMode: Boolean = false
    ): Result<String> {
        var path = "users/$userId/assets"
        return try {
            verifySession(userId)
            val safeName = name.trim().take(160)
            require(safeName.isNotEmpty()) { "Nama aset wajib diisi." }
            val safeContent = content.take(80000)
            val sizeBytes = safeContent.toByteArray(Charsets.UTF_8).size.toLong().coerceIn(0L, 500000L)
            val docRef = db.collection("users").document(userId).collection("assets").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to userId,
                "projectId" to projectId.take(128),
                "name" to safeName,
                "assetType" to assetType.name,
                "studioType" to studioType.name,
                "content" to safeContent,
                "exportFormat" to exportFormat.name,
                "sizeBytes" to sizeBytes,
                "demoMode" to demoMode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(userId: String, assetId: String): Result<Unit> {
        val path = "users/$userId/assets/$assetId"
        return try {
            verifySession(userId)
            require(assetId.isNotBlank()) { "ID aset tidak valid." }
            db.collection("users").document(userId).collection("assets").document(assetId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Automation Jobs ---

    suspend fun createJob(
        userId: String,
        projectId: String,
        title: String,
        studioType: StudioType,
        steps: List<String>,
        demoMode: Boolean
    ): Result<String> {
        var path = "users/$userId/jobs"
        return try {
            verifySession(userId)
            val safeTitle = title.trim().take(160)
            require(safeTitle.isNotEmpty()) { "Nama tugas wajib diisi." }
            val safeSteps = steps.take(20).map { it.take(160) }
            val docRef = db.collection("users").document(userId).collection("jobs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to userId,
                "projectId" to projectId.take(128),
                "title" to safeTitle,
                "studioType" to studioType.name,
                "status" to JobStatus.QUEUED.name,
                "progress" to 0L,
                "currentStep" to (safeSteps.firstOrNull() ?: "Menunggu antrean..."),
                "steps" to safeSteps,
                "resultSummary" to "",
                "errorMessage" to "",
                "retryCount" to 0L,
                "demoMode" to demoMode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateJob(
        userId: String,
        jobId: String,
        status: JobStatus? = null,
        progress: Long? = null,
        currentStep: String? = null,
        resultSummary: String? = null,
        errorMessage: String? = null,
        retryCount: Long? = null
    ): Result<Unit> {
        val path = "users/$userId/jobs/$jobId"
        return try {
            verifySession(userId)
            require(jobId.isNotBlank()) { "ID tugas tidak valid." }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            status?.let { updates["status"] = it.name }
            progress?.let { updates["progress"] = it.coerceIn(0L, 100L) }
            currentStep?.let { updates["currentStep"] = it.take(240) }
            resultSummary?.let { updates["resultSummary"] = it.take(1000) }
            errorMessage?.let { updates["errorMessage"] = it.take(1000) }
            retryCount?.let { updates["retryCount"] = it.coerceIn(0L, 5L) }
            db.collection("users").document(userId).collection("jobs").document(jobId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJob(userId: String, jobId: String): Result<Unit> {
        val path = "users/$userId/jobs/$jobId"
        return try {
            verifySession(userId)
            require(jobId.isNotBlank()) { "ID tugas tidak valid." }
            db.collection("users").document(userId).collection("jobs").document(jobId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Usage & Settings ---

    suspend fun ensureUsageDoc(userId: String, monthKey: String = currentMonthKey()): Result<Unit> {
        val path = "users/$userId/usage/$monthKey"
        return try {
            verifySession(userId)
            val docRef = db.collection("users").document(userId).collection("usage").document(monthKey)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to userId,
                        "monthKey" to monthKey,
                        "requestsCount" to 0L,
                        "estimatedTokens" to 0L,
                        "monthlyLimit" to 100L,
                        "demoModeEnabled" to false,
                        "preferredModel" to MODEL_HYDROGEN,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAiUsage(
        userId: String,
        estimatedTokensAdded: Long,
        monthKey: String = currentMonthKey()
    ): Result<Unit> {
        val path = "users/$userId/usage/$monthKey"
        return try {
            verifySession(userId)
            ensureUsageDoc(userId, monthKey).getOrThrow()
            val docRef = db.collection("users").document(userId).collection("usage").document(monthKey)
            docRef.update(
                mapOf(
                    "requestsCount" to FieldValue.increment(1L),
                    "estimatedTokens" to FieldValue.increment(estimatedTokensAdded.coerceAtLeast(0L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        userId: String,
        demoModeEnabled: Boolean? = null,
        monthlyLimit: Long? = null,
        preferredModel: String? = null,
        monthKey: String = currentMonthKey()
    ): Result<Unit> {
        val path = "users/$userId/usage/$monthKey"
        return try {
            verifySession(userId)
            ensureUsageDoc(userId, monthKey).getOrThrow()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            demoModeEnabled?.let { updates["demoModeEnabled"] = it }
            monthlyLimit?.let { updates["monthlyLimit"] = it.coerceIn(10L, 10000L) }
            preferredModel?.let {
                if (it == MODEL_HYDROGEN || it == MODEL_FLASH_LITE) {
                    updates["preferredModel"] = it
                }
            }
            db.collection("users").document(userId).collection("usage").document(monthKey)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
