package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Career
import com.example.data.model.ClubTemplate
import com.example.data.model.MatchRecord
import com.example.data.model.SquadPlayer
import com.example.data.model.Standing
import com.example.data.model.TransferTarget
import com.example.data.seed.LeagueCatalog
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
import kotlin.math.roundToInt

class CareerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val CAREER_ID = "main"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun careerDoc(uid: String) =
        db.collection("users").document(uid).collection("careers").document(CAREER_ID)

    fun observeCareer(uid: String): Flow<Career?> = flow {
        val path = "users/$uid/careers/$CAREER_ID"
        emitAll(
            careerDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(Career::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeSquad(uid: String): Flow<List<SquadPlayer>> = flow {
        val path = "users/$uid/careers/$CAREER_ID/players"
        emitAll(
            careerDoc(uid).collection("players")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStandings(uid: String): Flow<List<Standing>> = flow {
        val path = "users/$uid/careers/$CAREER_ID/standings"
        emitAll(
            careerDoc(uid).collection("standings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Standing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMatches(uid: String): Flow<List<MatchRecord>> = flow {
        val path = "users/$uid/careers/$CAREER_ID/matches"
        emitAll(
            careerDoc(uid).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTransfers(uid: String): Flow<List<TransferTarget>> = flow {
        val path = "users/$uid/careers/$CAREER_ID/transfers"
        emitAll(
            careerDoc(uid).collection("transfers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TransferTarget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun createNewCareer(club: ClubTemplate, managerName: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID"
        return try {
            val uid = requireUserId()
            val safeManager = managerName.trim().ifBlank { "Pelatih" }.take(40)
            val cRef = careerDoc(uid)
            path = cRef.path

            // Delete any existing subcollection docs first if resetting
            deleteSubcollections(uid)

            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            val careerPayload = mapOf(
                "clubId" to club.id,
                "clubName" to club.name,
                "clubShort" to club.shortName,
                "clubColorHex" to club.colorHex,
                "managerName" to safeManager,
                "season" to 1,
                "currentMatchday" to 1,
                "totalMatchdays" to LeagueCatalog.TOTAL_MATCHDAYS,
                "budgetM" to club.startingBudgetM,
                "reputation" to club.strength.coerceIn(0, 100),
                "formation" to "4-3-3",
                "mentality" to "BALANCED",
                "pressing" to "MEDIUM",
                "passingStyle" to "MIXED",
                "seasonStatus" to "ACTIVE",
                "lastTrainingMatchday" to 0,
                "trophies" to 0,
                "winsTotal" to 0,
                "drawsTotal" to 0,
                "lossesTotal" to 0,
                "createdAt" to now,
                "updatedAt" to now
            )
            batch.set(cRef, careerPayload)

            val squad = LeagueCatalog.generateStartingSquad(club)
            squad.forEach { player ->
                val pRef = cRef.collection("players").document(player.id)
                batch.set(pRef, playerToCreateMap(player))
            }

            LeagueCatalog.clubs.forEach { c ->
                val sRef = cRef.collection("standings").document(c.id)
                batch.set(
                    sRef,
                    mapOf(
                        "clubName" to c.name,
                        "shortName" to c.shortName,
                        "colorHex" to c.colorHex,
                        "strength" to c.strength,
                        "played" to 0,
                        "won" to 0,
                        "drawn" to 0,
                        "lost" to 0,
                        "goalsFor" to 0,
                        "goalsAgainst" to 0,
                        "points" to 0,
                        "userClub" to (c.id == club.id),
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            val market = LeagueCatalog.generateTransferMarket(count = 12, targetStrength = club.strength + 1)
            market.forEach { t ->
                val tRef = cRef.collection("transfers").document(t.id)
                batch.set(tRef, transferToCreateMap(t))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubcollections(uid: String) {
        val cRef = careerDoc(uid)
        val names = listOf("players", "standings", "matches", "transfers")
        for (name in names) {
            val snap = cRef.collection(name).get().await()
            if (snap.isEmpty) continue
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    suspend fun deleteCareer(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID"
        return try {
            val uid = requireUserId()
            val cRef = careerDoc(uid)
            path = cRef.path
            deleteSubcollections(uid)
            cRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTactics(
        formation: String,
        mentality: String,
        pressing: String,
        passingStyle: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID"
        return try {
            val uid = requireUserId()
            val cRef = careerDoc(uid)
            path = cRef.path
            cRef.update(
                mapOf(
                    "formation" to formation,
                    "mentality" to mentality,
                    "pressing" to pressing,
                    "passingStyle" to passingStyle,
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

    suspend fun swapPlayers(playerA: SquadPlayer, playerB: SquadPlayer): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID/players"
        return try {
            val uid = requireUserId()
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()
            batch.update(
                cRef.collection("players").document(playerA.id),
                mapOf(
                    "starter" to playerB.starter,
                    "pitchSlot" to playerB.pitchSlot,
                    "updatedAt" to now
                )
            )
            batch.update(
                cRef.collection("players").document(playerB.id),
                mapOf(
                    "starter" to playerA.starter,
                    "pitchSlot" to playerA.pitchSlot,
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setCaptain(newCaptainId: String, allPlayers: List<SquadPlayer>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID/players"
        return try {
            val uid = requireUserId()
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()
            allPlayers.filter { it.captain || it.id == newCaptainId }.forEach { p ->
                batch.update(
                    cRef.collection("players").document(p.id),
                    mapOf(
                        "captain" to (p.id == newCaptainId),
                        "updatedAt" to now
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun trainTeam(matchday: Int, squad: List<SquadPlayer>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID"
        return try {
            val uid = requireUserId()
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()
            batch.update(
                cRef,
                mapOf(
                    "lastTrainingMatchday" to matchday.coerceIn(0, 40),
                    "updatedAt" to now
                )
            )
            squad.forEach { p ->
                val boostedStamina = (p.stamina + 8).coerceIn(0, 100)
                val boostedMorale = (p.morale + 6).coerceIn(0, 100)
                val youngBoost = if (p.age <= 22 && p.overall < 92) 1 else 0
                val newOvr = (p.overall + youngBoost).coerceIn(40, 99)
                batch.update(
                    cRef.collection("players").document(p.id),
                    mapOf(
                        "stamina" to boostedStamina,
                        "morale" to boostedMorale,
                        "overall" to newOvr,
                        "passing" to (p.passing + youngBoost).coerceIn(30, 99),
                        "updatedAt" to now
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun trainSinglePlayer(
        player: SquadPlayer,
        currentBudgetM: Double,
        costM: Double = 1.5
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID/players/${player.id}"
        return try {
            val uid = requireUserId()
            require(currentBudgetM >= costM) { "Anggaran tidak cukup." }
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()
            val newOvr = (player.overall + 1).coerceIn(40, 99)
            val newVal = LeagueCatalog.calcMarketValueM(newOvr, player.age)
            batch.update(
                cRef,
                mapOf(
                    "budgetM" to round1(currentBudgetM - costM),
                    "updatedAt" to now
                )
            )
            batch.update(
                cRef.collection("players").document(player.id),
                mapOf(
                    "overall" to newOvr,
                    "pace" to (player.pace + 1).coerceIn(30, 99),
                    "shooting" to (player.shooting + 1).coerceIn(30, 99),
                    "passing" to (player.passing + 1).coerceIn(30, 99),
                    "defending" to (player.defending + 1).coerceIn(30, 99),
                    "morale" to (player.morale + 5).coerceIn(0, 100),
                    "marketValueM" to newVal,
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyPlayer(
        target: TransferTarget,
        currentBudgetM: Double,
        existingPlayers: List<SquadPlayer>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID/transfers/${target.id}"
        return try {
            val uid = requireUserId()
            require(!target.sold) { "Pemain sudah direkrut." }
            require(currentBudgetM >= target.askingPriceM) { "Anggaran transfer tidak cukup." }
            require(existingPlayers.size < LeagueCatalog.MAX_SQUAD_SIZE) { "Skuad sudah penuh." }

            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            val usedJerseys = existingPlayers.map { it.jerseyNumber }.toSet()
            val jersey = (1..99).firstOrNull { it !in usedJerseys } ?: 99
            val newPlayerId = "p_${System.currentTimeMillis() % 1000000}"

            val newPlayer = SquadPlayer(
                id = newPlayerId,
                name = target.name,
                position = target.position,
                overall = target.overall,
                pace = target.pace,
                shooting = target.shooting,
                passing = target.passing,
                defending = target.defending,
                stamina = 96,
                morale = 88,
                age = target.age,
                marketValueM = target.askingPriceM,
                wageK = target.wageK,
                starter = false,
                captain = false,
                injuredMatches = 0,
                goals = 0,
                assists = 0,
                yellowCards = 0,
                apps = 0,
                jerseyNumber = jersey,
                pitchSlot = -1
            )

            batch.set(cRef.collection("players").document(newPlayerId), playerToCreateMap(newPlayer))
            batch.update(
                cRef.collection("transfers").document(target.id),
                mapOf("sold" to true, "updatedAt" to now)
            )
            batch.update(
                cRef,
                mapOf(
                    "budgetM" to round1((currentBudgetM - target.askingPriceM).coerceAtLeast(0.0)),
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sellPlayer(
        player: SquadPlayer,
        currentBudgetM: Double,
        allPlayers: List<SquadPlayer>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID/players/${player.id}"
        return try {
            val uid = requireUserId()
            require(allPlayers.size > LeagueCatalog.MIN_SQUAD_SIZE) { "Minimal 14 pemain harus tersisa di skuad." }
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            // If selling a starter, promote the best available bench player
            if (player.starter) {
                val replacement = allPlayers
                    .filter { !it.starter && it.id != player.id && it.available }
                    .sortedByDescending { (if (it.position == player.position) 10 else 0) + it.overall }
                    .firstOrNull()
                if (replacement != null) {
                    batch.update(
                        cRef.collection("players").document(replacement.id),
                        mapOf(
                            "starter" to true,
                            "pitchSlot" to player.pitchSlot.coerceIn(0, 10),
                            "captain" to (replacement.captain || player.captain),
                            "updatedAt" to now
                        )
                    )
                }
            }

            batch.delete(cRef.collection("players").document(player.id))
            batch.update(
                cRef,
                mapOf(
                    "budgetM" to round1((currentBudgetM + player.marketValueM).coerceAtMost(5000.0)),
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun refreshTransferMarket(
        currentBudgetM: Double,
        clubStrength: Int,
        existingTargets: List<TransferTarget>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID/transfers"
        return try {
            val uid = requireUserId()
            require(currentBudgetM >= LeagueCatalog.SCOUT_FEE_M) { "Anggaran scouting tidak cukup." }
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()
            existingTargets.forEach { batch.delete(cRef.collection("transfers").document(it.id)) }
            val newTargets = LeagueCatalog.generateTransferMarket(count = 12, targetStrength = clubStrength + 2)
            newTargets.forEach { t ->
                batch.set(cRef.collection("transfers").document(t.id), transferToCreateMap(t))
            }
            batch.update(
                cRef,
                mapOf(
                    "budgetM" to round1((currentBudgetM - LeagueCatalog.SCOUT_FEE_M).coerceAtLeast(0.0)),
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun commitMatchdayResults(
        career: Career,
        matchRecord: MatchRecord,
        updatedPlayers: List<SquadPlayer>,
        updatedStandings: List<Standing>,
        prizeMoneyM: Double,
        userWon: Boolean,
        userDrew: Boolean,
        seasonFinished: Boolean,
        wonTrophy: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID"
        return try {
            val uid = requireUserId()
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            val matchDocId = "s${career.season}_m${career.currentMatchday}"
            batch.set(
                cRef.collection("matches").document(matchDocId),
                mapOf(
                    "season" to matchRecord.season,
                    "matchday" to matchRecord.matchday,
                    "homeClubId" to matchRecord.homeClubId,
                    "homeName" to matchRecord.homeName,
                    "awayClubId" to matchRecord.awayClubId,
                    "awayName" to matchRecord.awayName,
                    "homeGoals" to matchRecord.homeGoals,
                    "awayGoals" to matchRecord.awayGoals,
                    "possessionHome" to matchRecord.possessionHome.coerceIn(0, 100),
                    "shotsHome" to matchRecord.shotsHome,
                    "shotsAway" to matchRecord.shotsAway,
                    "manOfTheMatch" to matchRecord.manOfTheMatch.take(60).ifBlank { "-" },
                    "events" to matchRecord.events.take(30),
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            updatedStandings.forEach { s ->
                batch.update(
                    cRef.collection("standings").document(s.id),
                    mapOf(
                        "played" to s.played,
                        "won" to s.won,
                        "drawn" to s.drawn,
                        "lost" to s.lost,
                        "goalsFor" to s.goalsFor,
                        "goalsAgainst" to s.goalsAgainst,
                        "points" to s.points,
                        "updatedAt" to now
                    )
                )
            }

            updatedPlayers.forEach { p ->
                batch.update(
                    cRef.collection("players").document(p.id),
                    mapOf(
                        "stamina" to p.stamina.coerceIn(0, 100),
                        "morale" to p.morale.coerceIn(0, 100),
                        "injuredMatches" to p.injuredMatches.coerceIn(0, 30),
                        "goals" to p.goals,
                        "assists" to p.assists,
                        "yellowCards" to p.yellowCards,
                        "apps" to p.apps,
                        "updatedAt" to now
                    )
                )
            }

            val nextMatchday = if (seasonFinished) career.totalMatchdays else (career.currentMatchday + 1).coerceAtMost(career.totalMatchdays)
            batch.update(
                cRef,
                mapOf(
                    "currentMatchday" to nextMatchday,
                    "budgetM" to round1((career.budgetM + prizeMoneyM).coerceAtMost(5000.0)),
                    "seasonStatus" to if (seasonFinished) "FINISHED" else "ACTIVE",
                    "trophies" to career.trophies + if (wonTrophy) 1 else 0,
                    "winsTotal" to career.winsTotal + if (userWon) 1 else 0,
                    "drawsTotal" to career.drawsTotal + if (userDrew) 1 else 0,
                    "lossesTotal" to career.lossesTotal + if (!userWon && !userDrew) 1 else 0,
                    "reputation" to (career.reputation + when {
                        wonTrophy -> 4
                        userWon -> 1
                        !userDrew -> -1
                        else -> 0
                    }).coerceIn(50, 99),
                    "updatedAt" to now
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun startNextSeason(
        career: Career,
        squad: List<SquadPlayer>,
        standings: List<Standing>,
        existingTransfers: List<TransferTarget>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/careers/$CAREER_ID"
        return try {
            val uid = requireUserId()
            val cRef = careerDoc(uid)
            path = cRef.path
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            val nextSeason = career.season + 1
            batch.update(
                cRef,
                mapOf(
                    "season" to nextSeason,
                    "currentMatchday" to 1,
                    "seasonStatus" to "ACTIVE",
                    "lastTrainingMatchday" to 0,
                    "budgetM" to round1((career.budgetM + 18.0).coerceAtMost(5000.0)),
                    "updatedAt" to now
                )
            )

            standings.forEach { s ->
                val strengthAdjust = if (!s.userClub) (s.strength + (-1..2).random()).coerceIn(66, 90) else s.strength
                batch.update(
                    cRef.collection("standings").document(s.id),
                    mapOf(
                        "strength" to strengthAdjust,
                        "played" to 0,
                        "won" to 0,
                        "drawn" to 0,
                        "lost" to 0,
                        "goalsFor" to 0,
                        "goalsAgainst" to 0,
                        "points" to 0,
                        "updatedAt" to now
                    )
                )
            }

            squad.forEach { p ->
                val aged = (p.age + 1).coerceIn(16, 45)
                val ovrDelta = when {
                    aged <= 23 -> 2
                    aged <= 27 -> 1
                    aged >= 32 -> -1
                    else -> 0
                }
                val newOvr = (p.overall + ovrDelta).coerceIn(55, 96)
                batch.update(
                    cRef.collection("players").document(p.id),
                    mapOf(
                        "age" to aged,
                        "overall" to newOvr,
                        "stamina" to 100,
                        "morale" to 85,
                        "injuredMatches" to 0,
                        "goals" to 0,
                        "assists" to 0,
                        "yellowCards" to 0,
                        "apps" to 0,
                        "marketValueM" to LeagueCatalog.calcMarketValueM(newOvr, aged),
                        "wageK" to LeagueCatalog.calcWageK(newOvr),
                        "updatedAt" to now
                    )
                )
            }

            existingTransfers.forEach { batch.delete(cRef.collection("transfers").document(it.id)) }
            val freshMarket = LeagueCatalog.generateTransferMarket(count = 12, targetStrength = career.reputation + 2)
            freshMarket.forEach { t ->
                batch.set(cRef.collection("transfers").document(t.id), transferToCreateMap(t))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun playerToCreateMap(p: SquadPlayer): Map<String, Any> = mapOf(
        "name" to p.name.take(60),
        "position" to p.position,
        "overall" to p.overall.coerceIn(40, 99),
        "pace" to p.pace.coerceIn(30, 99),
        "shooting" to p.shooting.coerceIn(30, 99),
        "passing" to p.passing.coerceIn(30, 99),
        "defending" to p.defending.coerceIn(30, 99),
        "stamina" to p.stamina.coerceIn(0, 100),
        "morale" to p.morale.coerceIn(0, 100),
        "age" to p.age.coerceIn(16, 45),
        "marketValueM" to round1(p.marketValueM.coerceAtLeast(0.1)),
        "wageK" to p.wageK.coerceAtLeast(1),
        "starter" to p.starter,
        "captain" to p.captain,
        "injuredMatches" to p.injuredMatches.coerceIn(0, 30),
        "goals" to p.goals.coerceAtLeast(0),
        "assists" to p.assists.coerceAtLeast(0),
        "yellowCards" to p.yellowCards.coerceAtLeast(0),
        "apps" to p.apps.coerceAtLeast(0),
        "jerseyNumber" to p.jerseyNumber.coerceIn(1, 99),
        "pitchSlot" to p.pitchSlot.coerceIn(-1, 10),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun transferToCreateMap(t: TransferTarget): Map<String, Any> = mapOf(
        "name" to t.name.take(60),
        "clubOrigin" to t.clubOrigin.take(60),
        "position" to t.position,
        "overall" to t.overall.coerceIn(40, 99),
        "pace" to t.pace.coerceIn(30, 99),
        "shooting" to t.shooting.coerceIn(30, 99),
        "passing" to t.passing.coerceIn(30, 99),
        "defending" to t.defending.coerceIn(30, 99),
        "age" to t.age.coerceIn(16, 45),
        "askingPriceM" to round1(t.askingPriceM.coerceAtLeast(0.1)),
        "wageK" to t.wageK.coerceAtLeast(1),
        "sold" to t.sold,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
}
