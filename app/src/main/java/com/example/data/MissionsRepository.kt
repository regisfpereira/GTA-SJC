package com.example.data

import android.content.Context
import com.example.R
import com.example.config.CoupleConfig
import com.example.model.CoupleNames
import com.example.model.DateHelpers
import com.example.model.Mission
import com.example.model.MissionImportance
import com.example.model.MissionRecurrence
import com.example.model.MissionStatus
import com.example.model.MissionType
import com.example.model.Redemption
import com.example.model.Reward
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MissionsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthorizedUid(): String {
        val user = auth.currentUser ?: throw IllegalStateException("Usuário precisa estar autenticado.")
        if (CoupleConfig.resolveSlot(user.email, user.isEmailVerified) == null) {
            throw SecurityException("Acesso restrito aos e-mails autorizados.")
        }
        return user.uid
    }

    private fun nomesDocRef() = db.collection("config").document("nomes")

    fun observeCoupleNames(): Flow<CoupleNames> = flow {
        val uid = requireAuthorizedUid()
        emitAll(
            nomesDocRef()
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        CoupleNames(
                            a = CoupleConfig.DEFAULT_NAME_A,
                            b = CoupleConfig.DEFAULT_NAME_B,
                        )
                    } else {
                        val parsed = snap.toObject(CoupleNames::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        CoupleNames(
                            id = snap.id,
                            a = parsed?.a?.takeIf { it.isNotBlank() } ?: CoupleConfig.DEFAULT_NAME_A,
                            b = parsed?.b?.takeIf { it.isNotBlank() } ?: CoupleConfig.DEFAULT_NAME_B,
                            updatedBySlot = parsed?.updatedBySlot ?: "a",
                            updatedAt = parsed?.updatedAt,
                        )
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, "config/nomes")
                    }
                    throw error
                }
        )
    }

    fun observeMissions(): Flow<List<Mission>> = flow {
        val uid = requireAuthorizedUid()
        emitAll(
            db.collection("missoes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Mission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "missoes")
                    }
                    throw error
                }
        )
    }

    fun observeRewards(): Flow<List<Reward>> = flow {
        val uid = requireAuthorizedUid()
        emitAll(
            db.collection("premios")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Reward::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "premios")
                    }
                    throw error
                }
        )
    }

    fun observeRedemptions(): Flow<List<Redemption>> = flow {
        val uid = requireAuthorizedUid()
        emitAll(
            db.collection("resgates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Redemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "resgates")
                    }
                    throw error
                }
        )
    }

    suspend fun updatePartnerName(
        currentNames: CoupleNames,
        targetSlot: String,
        newName: String,
        actorSlot: String,
    ): Result<Unit> = try {
        requireAuthorizedUid()
        val trimmed = newName.trim().take(30)
        require(trimmed.isNotEmpty()) { "O nome não pode ficar vazio." }
        val updatedA = if (targetSlot == "a") trimmed else currentNames.a.ifBlank { CoupleConfig.DEFAULT_NAME_A }
        val updatedB = if (targetSlot == "b") trimmed else currentNames.b.ifBlank { CoupleConfig.DEFAULT_NAME_B }
        nomesDocRef().set(
            mapOf(
                "a" to updatedA,
                "b" to updatedB,
                "updatedBySlot" to actorSlot,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "config/nomes")
        Result.failure(e)
    }

    suspend fun createMission(
        titulo: String,
        descricao: String,
        tipo: MissionType,
        importancia: MissionImportance,
        prazoIso: String?,
        repeticao: MissionRecurrence,
        recompensa: Int,
        de: String,
        para: String,
        x: Double,
        y: Double,
        bairro: String,
        regiao: String,
    ): Result<Unit> = try {
        val uid = requireAuthorizedUid()
        val cleanTitle = titulo.trim().take(40)
        val cleanDesc = descricao.trim().take(200)
        require(cleanTitle.isNotEmpty()) { "Título obrigatório." }
        require(recompensa in 1..500) { "Recompensa deve estar entre 1 e 500." }

        val payload = buildMap<String, Any> {
            put("titulo", cleanTitle)
            put("descricao", cleanDesc)
            put("tipo", tipo.name)
            put("importancia", importancia.wireValue)
            if (!prazoIso.isNullOrBlank()) {
                put("prazo", prazoIso)
            }
            put("repeticao", repeticao.wireValue)
            put("recompensa", recompensa.toLong())
            put("de", de)
            put("para", para)
            put("x", x)
            put("y", y)
            put("bairro", bairro.take(60))
            put("regiao", regiao.take(60))
            put("status", MissionStatus.PENDING)
            put("updatedBySlot", de)
            put("createdByUid", uid)
            put("criadoEm", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("missoes").document().set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "missoes")
        Result.failure(e)
    }

    suspend fun respondMission(
        missionId: String,
        accept: Boolean,
        actorSlot: String,
    ): Result<Unit> = try {
        requireAuthorizedUid()
        val status = if (accept) MissionStatus.ACCEPTED else MissionStatus.DECLINED
        db.collection("missoes").document(missionId).update(
            mapOf(
                "status" to status,
                "updatedBySlot" to actorSlot,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missoes/$missionId")
        Result.failure(e)
    }

    suspend fun completeMission(
        missionId: String,
        fotoDataUrl: String?,
        actorSlot: String,
    ): Result<Unit> = try {
        requireAuthorizedUid()
        require(fotoDataUrl == null || fotoDataUrl.length <= 700_000) {
            "Foto excede o limite de 700 KB."
        }
        val updates = buildMap<String, Any> {
            put("status", MissionStatus.DONE)
            if (!fotoDataUrl.isNullOrBlank()) {
                put("foto", fotoDataUrl)
            }
            put("completedAt", FieldValue.serverTimestamp())
            put("updatedBySlot", actorSlot)
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("missoes").document(missionId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missoes/$missionId")
        Result.failure(e)
    }

    suspend fun approveMission(
        mission: Mission,
        actorSlot: String,
    ): Result<Unit> = try {
        val uid = requireAuthorizedUid()
        val batch = db.batch()
        batch.update(
            db.collection("missoes").document(mission.id),
            mapOf(
                "status" to MissionStatus.APPROVED,
                "approvedAt" to FieldValue.serverTimestamp(),
                "updatedBySlot" to actorSlot,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )

        if (mission.missionRecurrence == MissionRecurrence.WEEKLY) {
            val nextDue = DateHelpers.addDaysIso(mission.prazo, 7)
            batch.set(
                db.collection("missoes").document(),
                mapOf(
                    "titulo" to mission.titulo,
                    "descricao" to mission.descricao,
                    "tipo" to mission.tipo,
                    "importancia" to mission.importancia,
                    "prazo" to nextDue,
                    "repeticao" to MissionRecurrence.WEEKLY.wireValue,
                    "recompensa" to mission.recompensa,
                    "de" to mission.de,
                    "para" to mission.para,
                    "x" to mission.x,
                    "y" to mission.y,
                    "bairro" to mission.bairro,
                    "regiao" to mission.regiao,
                    "status" to MissionStatus.PENDING,
                    "updatedBySlot" to actorSlot,
                    "createdByUid" to uid,
                    "criadoEm" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missoes/${mission.id}")
        Result.failure(e)
    }

    suspend fun requestRedoMission(
        missionId: String,
        actorSlot: String,
    ): Result<Unit> = try {
        requireAuthorizedUid()
        db.collection("missoes").document(missionId).update(
            mapOf(
                "status" to MissionStatus.ACCEPTED,
                "foto" to FieldValue.delete(),
                "completedAt" to FieldValue.delete(),
                "updatedBySlot" to actorSlot,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "missoes/$missionId")
        Result.failure(e)
    }

    suspend fun deleteMission(missionId: String): Result<Unit> = try {
        requireAuthorizedUid()
        db.collection("missoes").document(missionId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "missoes/$missionId")
        Result.failure(e)
    }

    suspend fun createReward(
        titulo: String,
        custo: Int,
        oferecidoPor: String,
    ): Result<Unit> = try {
        val uid = requireAuthorizedUid()
        val cleanTitle = titulo.trim().take(50)
        require(cleanTitle.isNotEmpty()) { "Nome do prêmio obrigatório." }
        require(custo in 1..2000) { "Custo deve estar entre 1 e 2000." }
        db.collection("premios").document().set(
            mapOf(
                "titulo" to cleanTitle,
                "custo" to custo.toLong(),
                "oferecidoPor" to oferecidoPor,
                "createdByUid" to uid,
                "criadoEm" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "premios")
        Result.failure(e)
    }

    suspend fun deleteReward(rewardId: String): Result<Unit> = try {
        requireAuthorizedUid()
        db.collection("premios").document(rewardId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "premios/$rewardId")
        Result.failure(e)
    }

    suspend fun redeemReward(
        reward: Reward,
        resgatadoPor: String,
    ): Result<Unit> = try {
        val uid = requireAuthorizedUid()
        db.collection("resgates").document().set(
            mapOf(
                "premioId" to reward.id,
                "premioTitulo" to reward.titulo.take(50),
                "custo" to reward.custo,
                "oferecidoPor" to reward.oferecidoPor,
                "resgatadoPor" to resgatadoPor,
                "status" to "waiting",
                "updatedBySlot" to resgatadoPor,
                "createdByUid" to uid,
                "criadoEm" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "resgates")
        Result.failure(e)
    }

    suspend fun markRedemptionDelivered(
        redemptionId: String,
        actorSlot: String,
    ): Result<Unit> = try {
        requireAuthorizedUid()
        db.collection("resgates").document(redemptionId).update(
            mapOf(
                "status" to "delivered",
                "updatedBySlot" to actorSlot,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "resgates/$redemptionId")
        Result.failure(e)
    }
}
