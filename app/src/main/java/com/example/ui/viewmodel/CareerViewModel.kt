package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CareerRepository
import com.example.data.model.AppTab
import com.example.data.model.Career
import com.example.data.model.ClubTemplate
import com.example.data.model.FixturePair
import com.example.data.model.FormationType
import com.example.data.model.MatchRecord
import com.example.data.model.MentalityType
import com.example.data.model.PassingStyleType
import com.example.data.model.PressingType
import com.example.data.model.SquadPlayer
import com.example.data.model.Standing
import com.example.data.model.TransferTarget
import com.example.data.model.UiState
import com.example.data.seed.LeagueCatalog
import com.example.domain.LiveMatchState
import com.example.domain.MatchEngine
import com.example.domain.MatchEvent
import com.example.domain.MatchEventType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CareerViewModel(
    private val repository: CareerRepository,
    private val currentUserId: String
) : ViewModel() {

    val careerState: StateFlow<UiState<Career?>> = repository.observeCareer(currentUserId)
        .map<Career?, UiState<Career?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing career", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuat data karier."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    val squadState: StateFlow<List<SquadPlayer>> = repository.observeSquad(currentUserId)
        .catch { error -> handleNonFatalStream("squad", error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val standingsState: StateFlow<List<Standing>> = repository.observeStandings(currentUserId)
        .map { MatchEngine.sortStandings(it) }
        .catch { error -> handleNonFatalStream("standings", error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val matchesState: StateFlow<List<MatchRecord>> = repository.observeMatches(currentUserId)
        .catch { error -> handleNonFatalStream("matches", error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val transfersState: StateFlow<List<TransferTarget>> = repository.observeTransfers(currentUserId)
        .catch { error -> handleNonFatalStream("transfers", error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _liveMatch = MutableStateFlow<LiveMatchState?>(null)
    val liveMatch: StateFlow<LiveMatchState?> = _liveMatch.asStateFlow()

    private var matchLoopJob: Job? = null

    private fun handleNonFatalStream(name: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing $name", firestoreError ?: error)
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun getNextFixture(career: Career): FixturePair? {
        if (career.seasonStatus == "FINISHED") return null
        val fixtures = LeagueCatalog.generateSeasonFixtures(career.season)[career.currentMatchday] ?: return null
        return fixtures.firstOrNull { it.homeClubId == career.clubId || it.awayClubId == career.clubId }
    }

    fun startNewCareer(club: ClubTemplate, managerName: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createNewCareer(club, managerName)
            _isBusy.value = false
            res.onSuccess {
                _selectedTab.value = AppTab.HOME
                _toastMessage.value = "Selamat datang di ${club.name}, Coach ${managerName.ifBlank { "Pelatih" }}!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Gagal memulai karier."
            }
        }
    }

    fun resetCareer() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteCareer()
            _isBusy.value = false
            res.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Gagal mengatur ulang karier."
            }
        }
    }

    fun updateTactics(
        formation: FormationType,
        mentality: MentalityType,
        pressing: PressingType,
        passingStyle: PassingStyleType
    ) {
        viewModelScope.launch {
            val res = repository.updateTactics(
                formation = formation.code,
                mentality = mentality.code,
                pressing = pressing.code,
                passingStyle = passingStyle.code
            )
            res.onSuccess {
                _toastMessage.value = "Taktik ${formation.code} (${mentality.labelId}) disimpan."
            }.onFailure {
                _toastMessage.value = "Gagal menyimpan taktik."
            }
        }
    }

    fun swapSquadPlayers(a: SquadPlayer, b: SquadPlayer) {
        viewModelScope.launch {
            val res = repository.swapPlayers(a, b)
            res.onSuccess {
                _toastMessage.value = "${a.name} bertukar posisi dengan ${b.name}."
            }.onFailure {
                _toastMessage.value = "Gagal menukar pemain."
            }
        }
    }

    fun setCaptain(player: SquadPlayer) {
        val all = squadState.value
        viewModelScope.launch {
            val res = repository.setCaptain(player.id, all)
            res.onSuccess {
                _toastMessage.value = "${player.name} ditunjuk sebagai Kapten tim!"
            }.onFailure {
                _toastMessage.value = "Gagal mengganti kapten."
            }
        }
    }

    fun trainTeam(career: Career) {
        if (career.lastTrainingMatchday >= career.currentMatchday) {
            _toastMessage.value = "Tim sudah berlatih untuk pekan ini."
            return
        }
        val squad = squadState.value
        if (squad.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.trainTeam(career.currentMatchday, squad)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Sesi latihan selesai! Kebugaran & moral tim meningkat."
            }.onFailure {
                _toastMessage.value = "Gagal melaksanakan latihan."
            }
        }
    }

    fun trainSinglePlayer(career: Career, player: SquadPlayer) {
        val cost = 1.5
        if (career.budgetM < cost) {
            _toastMessage.value = "Anggaran tidak cukup (butuh ${MatchEngine.formatMoney(cost)})."
            return
        }
        if (player.overall >= 95) {
            _toastMessage.value = "${player.name} sudah berada di puncak performa."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.trainSinglePlayer(player, career.budgetM, cost)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "${player.name} naik +1 OVR melalui latihan khusus!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Gagal melatih pemain."
            }
        }
    }

    fun buyTransferTarget(career: Career, target: TransferTarget) {
        val squad = squadState.value
        if (career.budgetM < target.askingPriceM) {
            _toastMessage.value = "Anggaran tidak cukup untuk merekrut ${target.name}."
            return
        }
        if (squad.size >= LeagueCatalog.MAX_SQUAD_SIZE) {
            _toastMessage.value = "Skuad penuh (maks ${LeagueCatalog.MAX_SQUAD_SIZE} pemain)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.buyPlayer(target, career.budgetM, squad)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Resmi! ${target.name} bergabung ke ${career.clubName}!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Gagal merekrut pemain."
            }
        }
    }

    fun sellPlayer(career: Career, player: SquadPlayer) {
        val squad = squadState.value
        if (squad.size <= LeagueCatalog.MIN_SQUAD_SIZE) {
            _toastMessage.value = "Minimal ${LeagueCatalog.MIN_SQUAD_SIZE} pemain harus tersisa di skuad."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sellPlayer(player, career.budgetM, squad)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "${player.name} dijual seharga ${MatchEngine.formatMoney(player.marketValueM)}."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Gagal menjual pemain."
            }
        }
    }

    fun scoutNewTargets(career: Career) {
        if (career.budgetM < LeagueCatalog.SCOUT_FEE_M) {
            _toastMessage.value = "Butuh ${MatchEngine.formatMoney(LeagueCatalog.SCOUT_FEE_M)} untuk mengirim pemandu bakat."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.refreshTransferMarket(
                currentBudgetM = career.budgetM,
                clubStrength = career.reputation,
                existingTargets = transfersState.value
            )
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Daftar bursa transfer diperbarui dengan 12 pemain baru!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Gagal memperbarui bursa."
            }
        }
    }

    fun launchMatch(career: Career) {
        val fix = getNextFixture(career) ?: run {
            _toastMessage.value = "Tidak ada pertandingan tersisa musim ini."
            return
        }
        val squad = squadState.value
        val starters = squad.filter { it.starter && it.available }
            .ifEmpty { squad.filter { it.available }.take(11) }
            .sortedBy { it.pitchSlot }
            .take(11)
        val starterIds = starters.map { it.id }.toSet()
        val bench = squad.filter { it.id !in starterIds && it.available }
            .sortedByDescending { it.overall }

        val formation = FormationType.fromCode(career.formation)
        val mentality = MentalityType.fromCode(career.mentality)
        val pressing = PressingType.fromCode(career.pressing)
        val passing = PassingStyleType.fromCode(career.passingStyle)

        val homeStanding = standingsState.value.firstOrNull { it.id == fix.homeClubId }
        val awayStanding = standingsState.value.firstOrNull { it.id == fix.awayClubId }
        val homeTemplate = LeagueCatalog.getClubById(fix.homeClubId)
        val awayTemplate = LeagueCatalog.getClubById(fix.awayClubId)

        val userIsHome = fix.homeClubId == career.clubId
        val ratings = MatchEngine.calculateTeamRatings(starters, formation, mentality, pressing)
        val oppStrength = if (userIsHome) (awayStanding?.strength ?: awayTemplate.strength) else (homeStanding?.strength ?: homeTemplate.strength)

        val initialState = LiveMatchState(
            matchday = career.currentMatchday,
            season = career.season,
            homeClubId = fix.homeClubId,
            homeName = homeStanding?.clubName ?: homeTemplate.name,
            homeShort = homeStanding?.shortName ?: homeTemplate.shortName,
            homeColorHex = homeStanding?.colorHex ?: homeTemplate.colorHex,
            awayClubId = fix.awayClubId,
            awayName = awayStanding?.clubName ?: awayTemplate.name,
            awayShort = awayStanding?.shortName ?: awayTemplate.shortName,
            awayColorHex = awayStanding?.colorHex ?: awayTemplate.colorHex,
            userIsHome = userIsHome,
            currentMentality = mentality,
            currentPressing = pressing,
            currentPassing = passing,
            activeStarters = starters,
            availableBench = bench,
            playedPlayerIds = starterIds,
            userStrength = ratings.overall,
            oppStrength = oppStrength,
            speedMultiplier = 1
        )
        _liveMatch.value = initialState
        startMatchLoop(career)
    }

    private fun startMatchLoop(career: Career) {
        matchLoopJob?.cancel()
        matchLoopJob = viewModelScope.launch {
            while (true) {
                val state = _liveMatch.value ?: break
                if (state.finished) {
                    if (!state.persisted) {
                        persistFinishedMatch(career, state)
                    }
                    break
                }
                if (state.speedMultiplier <= 0) {
                    delay(180L)
                    continue
                }
                val delayMs = when (state.speedMultiplier) {
                    1 -> 420L
                    2 -> 190L
                    else -> 80L
                }
                delay(delayMs)
                val updated = MatchEngine.stepMinute(state)
                _liveMatch.value = updated
                if (updated.finished && !updated.persisted) {
                    persistFinishedMatch(career, updated)
                    break
                }
            }
        }
    }

    fun setMatchSpeed(speed: Int) {
        _liveMatch.value = _liveMatch.value?.copy(speedMultiplier = speed)
    }

    fun skipMatchToEnd(career: Career) {
        val state = _liveMatch.value ?: return
        if (state.finished) return
        matchLoopJob?.cancel()
        val finalState = MatchEngine.simulateToEnd(state)
        _liveMatch.value = finalState
        viewModelScope.launch {
            persistFinishedMatch(career, finalState)
        }
    }

    fun changeLiveMentality(mentality: MentalityType) {
        val state = _liveMatch.value ?: return
        if (state.finished) return
        val newEvent = MatchEvent(
            minute = state.minute.coerceAtLeast(1),
            type = MatchEventType.TACTIC,
            isHome = state.userIsHome,
            text = "Instruksi taktis! Mentalitas tim diubah menjadi ${mentality.labelId}.",
            ballX = state.ballX
        )
        _liveMatch.value = state.copy(
            currentMentality = mentality,
            events = (listOf(newEvent) + state.events).take(28)
        )
    }

    fun makeSubstitution(outPlayer: SquadPlayer, inPlayer: SquadPlayer) {
        val state = _liveMatch.value ?: return
        if (state.finished || state.subsUsed >= 3) return
        val updatedStarters = state.activeStarters.map { if (it.id == outPlayer.id) inPlayer else it }
        val updatedBench = state.availableBench.filterNot { it.id == inPlayer.id }
        val subEvent = MatchEvent(
            minute = state.minute.coerceAtLeast(1),
            type = MatchEventType.SUB,
            isHome = state.userIsHome,
            text = "Pergantian pemain: ${inPlayer.name} masuk menggantikan ${outPlayer.name}.",
            ballX = state.ballX
        )
        val delta = ((inPlayer.overall - outPlayer.overall) * 0.15).toInt()
        _liveMatch.value = state.copy(
            activeStarters = updatedStarters,
            availableBench = updatedBench,
            subsUsed = state.subsUsed + 1,
            playedPlayerIds = state.playedPlayerIds + inPlayer.id,
            userStrength = (state.userStrength + delta).coerceIn(50, 96),
            events = (listOf(subEvent) + state.events).take(28)
        )
    }

    private suspend fun persistFinishedMatch(career: Career, finalState: LiveMatchState) {
        if (finalState.persisted) return
        _liveMatch.value = finalState.copy(persisted = true)

        val fixtures = LeagueCatalog.generateSeasonFixtures(career.season)[career.currentMatchday].orEmpty()
        val updatedStandings = MatchEngine.applyMatchdayToStandings(
            currentStandings = standingsState.value,
            fixtures = fixtures,
            userClubId = career.clubId,
            userHomeGoals = finalState.homeGoals,
            userAwayGoals = finalState.awayGoals
        )

        val userGoals = if (finalState.userIsHome) finalState.homeGoals else finalState.awayGoals
        val oppGoals = if (finalState.userIsHome) finalState.awayGoals else finalState.homeGoals
        val userWon = userGoals > oppGoals
        val userDrew = userGoals == oppGoals

        val seasonFinished = career.currentMatchday >= career.totalMatchdays
        val userRank = updatedStandings.indexOfFirst { it.id == career.clubId } + 1
        val wonTrophy = seasonFinished && userRank == 1

        val prize = MatchEngine.calculateMatchPrize(userWon, userDrew, career.reputation) +
            if (wonTrophy) 15.0 else 0.0

        val moraleDelta = when {
            userWon -> 6
            userDrew -> 1
            else -> -5
        }
        val pressDrain = finalState.currentPressing.staminaDrain

        val updatedPlayers = squadState.value.map { p ->
            val played = p.id in finalState.playedPlayerIds
            val newStamina = if (played) (p.stamina - pressDrain).coerceIn(25, 100) else (p.stamina + 12).coerceIn(0, 100)
            val newInjured = when {
                p.id in finalState.injuredPlayerIds -> (1..3).random()
                p.injuredMatches > 0 -> (p.injuredMatches - 1).coerceAtLeast(0)
                else -> 0
            }
            p.copy(
                stamina = newStamina,
                morale = (p.morale + moraleDelta).coerceIn(30, 100),
                injuredMatches = newInjured,
                goals = p.goals + (finalState.goalsByPlayer[p.id] ?: 0),
                assists = p.assists + (finalState.assistsByPlayer[p.id] ?: 0),
                yellowCards = p.yellowCards + (finalState.yellowsByPlayer[p.id] ?: 0),
                apps = p.apps + if (played) 1 else 0
            )
        }

        val record = MatchRecord(
            season = career.season,
            matchday = career.currentMatchday,
            homeClubId = finalState.homeClubId,
            homeName = finalState.homeName,
            awayClubId = finalState.awayClubId,
            awayName = finalState.awayName,
            homeGoals = finalState.homeGoals,
            awayGoals = finalState.awayGoals,
            possessionHome = finalState.homePossession,
            shotsHome = finalState.homeShots,
            shotsAway = finalState.awayShots,
            manOfTheMatch = finalState.manOfTheMatch,
            events = finalState.events.take(20).map { "${it.minute}' ${it.text}" }
        )

        repository.commitMatchdayResults(
            career = career,
            matchRecord = record,
            updatedPlayers = updatedPlayers,
            updatedStandings = updatedStandings,
            prizeMoneyM = prize,
            userWon = userWon,
            userDrew = userDrew,
            seasonFinished = seasonFinished,
            wonTrophy = wonTrophy
        ).onFailure {
            _toastMessage.value = "Gagal menyimpan hasil pertandingan ke cloud."
        }
    }

    fun closeMatchScreen() {
        matchLoopJob?.cancel()
        _liveMatch.value = null
    }

    fun startNextSeason(career: Career) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.startNextSeason(
                career = career,
                squad = squadState.value,
                standings = standingsState.value,
                existingTransfers = transfersState.value
            )
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Musim ${career.season + 1} dimulai! Bonus €18,0 Jt ditambahkan."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Gagal memulai musim baru."
            }
        }
    }

    override fun onCleared() {
        matchLoopJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val TAG = "CareerVM"
        const val STOP_TIMEOUT = 5000L
    }
}
