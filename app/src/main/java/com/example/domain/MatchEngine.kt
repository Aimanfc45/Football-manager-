package com.example.domain

import com.example.data.model.FixturePair
import com.example.data.model.FormationType
import com.example.data.model.MentalityType
import com.example.data.model.PassingStyleType
import com.example.data.model.PlayerPosition
import com.example.data.model.PressingType
import com.example.data.model.SquadPlayer
import com.example.data.model.Standing
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

enum class MatchEventType {
    KICKOFF, GOAL, CHANCE, SAVE, YELLOW_CARD, RED_CARD, INJURY, CORNER, SUB, TACTIC, HALFTIME, FULLTIME
}

data class MatchEvent(
    val minute: Int,
    val type: MatchEventType,
    val isHome: Boolean,
    val text: String,
    val ballX: Float = 0.5f // 0f = home goal, 1f = away goal
)

data class TeamRatings(
    val attack: Int,
    val midfield: Int,
    val defense: Int,
    val overall: Int
)

data class LiveMatchState(
    val matchday: Int = 1,
    val season: Int = 1,
    val homeClubId: String = "",
    val homeName: String = "",
    val homeShort: String = "",
    val homeColorHex: String = "#1ED760",
    val awayClubId: String = "",
    val awayName: String = "",
    val awayShort: String = "",
    val awayColorHex: String = "#3B82F6",
    val userIsHome: Boolean = true,
    val minute: Int = 0,
    val addedTime: Int = 0,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val homeOnTarget: Int = 0,
    val awayOnTarget: Int = 0,
    val homeCorners: Int = 0,
    val awayCorners: Int = 0,
    val homeFouls: Int = 0,
    val awayFouls: Int = 0,
    val homePossession: Int = 50,
    val ballX: Float = 0.5f,
    val momentum: Float = 0.5f, // 0 = away dominating, 1 = home dominating
    val currentMentality: MentalityType = MentalityType.BALANCED,
    val currentPressing: PressingType = PressingType.MEDIUM,
    val currentPassing: PassingStyleType = PassingStyleType.MIXED,
    val activeStarters: List<SquadPlayer> = emptyList(),
    val availableBench: List<SquadPlayer> = emptyList(),
    val subsUsed: Int = 0,
    val playedPlayerIds: Set<String> = emptySet(),
    val goalsByPlayer: Map<String, Int> = emptyMap(),
    val assistsByPlayer: Map<String, Int> = emptyMap(),
    val yellowsByPlayer: Map<String, Int> = emptyMap(),
    val injuredPlayerIds: Set<String> = emptySet(),
    val events: List<MatchEvent> = emptyList(),
    val finished: Boolean = false,
    val speedMultiplier: Int = 1, // 0 = paused, 1 = 1x, 2 = 2x, 4 = 4x
    val manOfTheMatch: String = "",
    val userStrength: Int = 75,
    val oppStrength: Int = 74,
    val userRedCards: Int = 0,
    val oppRedCards: Int = 0,
    val persisted: Boolean = false
)

object MatchEngine {

    fun calculateTeamRatings(
        starters: List<SquadPlayer>,
        formation: FormationType,
        mentality: MentalityType,
        pressing: PressingType
    ): TeamRatings {
        if (starters.isEmpty()) return TeamRatings(65, 65, 65, 65)
        fun effectiveOvr(p: SquadPlayer): Double {
            val fatigueFactor = when {
                p.stamina >= 80 -> 1.0
                p.stamina >= 60 -> 0.94
                p.stamina >= 40 -> 0.86
                else -> 0.78
            }
            val moraleFactor = 0.92 + (p.morale / 100.0) * 0.14
            val captainBonus = if (p.captain) 1.5 else 0.0
            return p.overall * fatigueFactor * moraleFactor + captainBonus
        }

        val gks = starters.filter { it.posEnum == PlayerPosition.GK }
        val defs = starters.filter { it.posEnum == PlayerPosition.DEF }
        val mids = starters.filter { it.posEnum == PlayerPosition.MID }
        val fwds = starters.filter { it.posEnum == PlayerPosition.FWD }

        val rawDef = ((defs + gks).takeIf { it.isNotEmpty() }?.map { effectiveOvr(it) }?.average()
            ?: starters.map { effectiveOvr(it) }.average()) * mentality.defenseMod * pressing.bonusMod
        val rawMid = (mids.takeIf { it.isNotEmpty() }?.map { effectiveOvr(it) }?.average()
            ?: starters.map { effectiveOvr(it) }.average()) * pressing.bonusMod
        val rawAtk = (fwds.takeIf { it.isNotEmpty() }?.map { effectiveOvr(it) }?.average()
            ?: starters.map { effectiveOvr(it) }.average()) * mentality.attackMod

        val bonus = when (formation) {
            FormationType.F_433 -> 0.6
            FormationType.F_4231 -> 0.8
            FormationType.F_442 -> 0.4
            FormationType.F_352 -> 0.5
            FormationType.F_532 -> 0.3
        }

        val def = (rawDef + bonus).roundToInt().coerceIn(45, 99)
        val mid = (rawMid + bonus).roundToInt().coerceIn(45, 99)
        val atk = (rawAtk + bonus).roundToInt().coerceIn(45, 99)
        val ovr = ((atk * 0.32) + (mid * 0.36) + (def * 0.32)).roundToInt().coerceIn(45, 99)
        return TeamRatings(atk, mid, def, ovr)
    }

    fun stepMinute(state: LiveMatchState, rng: Random = Random): LiveMatchState {
        if (state.finished) return state

        val nextMin = state.minute + 1
        val events = state.events.toMutableList()

        if (state.minute == 0) {
            events.add(
                0,
                MatchEvent(
                    minute = 1,
                    type = MatchEventType.KICKOFF,
                    isHome = true,
                    text = "Peluit kick-off dibunyikan! ${state.homeName} berhadapan dengan ${state.awayName}.",
                    ballX = 0.5f
                )
            )
        }

        // Compute dynamic strengths
        val userMent = state.currentMentality
        val homeAdvantage = 3.0
        val userBase = state.userStrength + (if (state.userIsHome) homeAdvantage else 0.0)
        val oppBase = state.oppStrength + (if (!state.userIsHome) homeAdvantage else 0.0)

        val userEff = userBase * (if (state.userRedCards > 0) 0.82 else 1.0) * state.currentPressing.bonusMod
        val oppEff = oppBase * (if (state.oppRedCards > 0) 0.82 else 1.0)

        val homeEff = if (state.userIsHome) userEff else oppEff
        val awayEff = if (state.userIsHome) oppEff else userEff

        val diff = (homeEff - awayEff).coerceIn(-25.0, 25.0)
        val targetHomePoss = (50.0 + diff * 0.9 + (if (state.userIsHome) state.currentPassing.possessionBonus else -state.currentPassing.possessionBonus))
            .coerceIn(30.0, 72.0)
        val nextPoss = ((state.homePossession * 0.92) + (targetHomePoss * 0.08)).roundToInt().coerceIn(28, 74)

        var homeGoals = state.homeGoals
        var awayGoals = state.awayGoals
        var homeShots = state.homeShots
        var awayShots = state.awayShots
        var homeOnTarget = state.homeOnTarget
        var awayOnTarget = state.awayOnTarget
        var homeCorners = state.homeCorners
        var awayCorners = state.awayCorners
        var homeFouls = state.homeFouls
        var awayFouls = state.awayFouls
        var userRed = state.userRedCards
        var oppRed = state.oppRedCards

        val goalsMap = state.goalsByPlayer.toMutableMap()
        val assistsMap = state.assistsByPlayer.toMutableMap()
        val yellowsMap = state.yellowsByPlayer.toMutableMap()
        val injuredSet = state.injuredPlayerIds.toMutableSet()

        // Chance probability per minute
        val homeAtkProb = (0.045 + diff * 0.0018 + (if (state.userIsHome) (userMent.attackMod - 1.0) * 0.05 else 0.0)).coerceIn(0.015, 0.14)
        val awayAtkProb = (0.042 - diff * 0.0018 + (if (!state.userIsHome) (userMent.attackMod - 1.0) * 0.05 else 0.0)).coerceIn(0.015, 0.14)

        var ballX = (0.5f + ((nextPoss - 50) / 100f) + rng.nextFloat() * 0.36f - 0.18f).coerceIn(0.1f, 0.9f)
        var momentum = (state.momentum * 0.85f + (nextPoss / 100f) * 0.15f).coerceIn(0.12f, 0.88f)

        val homeEventRoll = rng.nextDouble()
        val awayEventRoll = rng.nextDouble()

        fun pickScorer(): SquadPlayer? {
            val outfield = state.activeStarters.filter { it.posEnum != PlayerPosition.GK }
            if (outfield.isEmpty()) return state.activeStarters.firstOrNull()
            val weighted = outfield.flatMap { p ->
                val w = when (p.posEnum) {
                    PlayerPosition.FWD -> 6
                    PlayerPosition.MID -> 3
                    PlayerPosition.DEF -> 1
                    else -> 0
                } + (p.shooting / 25)
                List(w.coerceAtLeast(1)) { p }
            }
            return weighted[rng.nextInt(weighted.size)]
        }

        fun pickAssister(scorerId: String?): SquadPlayer? {
            val pool = state.activeStarters.filter { it.id != scorerId && it.posEnum != PlayerPosition.GK }
            if (pool.isEmpty()) return null
            val weighted = pool.flatMap { p ->
                val w = when (p.posEnum) {
                    PlayerPosition.MID -> 5
                    PlayerPosition.FWD -> 3
                    PlayerPosition.DEF -> 2
                    else -> 0
                }
                List(w) { p }
            }
            return weighted[rng.nextInt(weighted.size)]
        }

        fun pickOpponentLastName(): String {
            val names = listOf("Hendra", "Santoso", "Mendes", "Santos", "Putra", "Nugroho", "Fauzi", "Kovac", "Darwis", "Wibowo", "Alvarez", "Setiawan")
            return names[rng.nextInt(names.size)]
        }

        // Home attack event
        if (homeEventRoll < homeAtkProb) {
            homeShots++
            ballX = rng.nextFloat() * 0.18f + 0.78f
            momentum = (momentum + 0.12f).coerceAtMost(0.92f)
            val userAttacking = state.userIsHome
            val goalChance = (0.28 + diff * 0.008).coerceIn(0.14, 0.45)
            val roll = rng.nextDouble()
            if (roll < goalChance) {
                homeGoals++
                homeOnTarget++
                val text = if (userAttacking) {
                    val scorer = pickScorer()
                    val assister = pickAssister(scorer?.id)
                    if (scorer != null) goalsMap[scorer.id] = (goalsMap[scorer.id] ?: 0) + 1
                    if (assister != null && rng.nextDouble() < 0.72) {
                        assistsMap[assister.id] = (assistsMap[assister.id] ?: 0) + 1
                        "GOL! ${scorer?.name ?: state.homeName} menjebol gawang lawan memanfaatkan umpan ${assister.name}!"
                    } else {
                        "GOL! Penyelesaian klinis dari ${scorer?.name ?: state.homeName} membawa ${state.homeName} unggul!"
                    }
                } else {
                    "GOL! ${pickOpponentLastName()} mencetak gol untuk ${state.homeName}!"
                }
                events.add(0, MatchEvent(nextMin, MatchEventType.GOAL, true, text, 0.96f))
            } else if (roll < goalChance + 0.34) {
                homeOnTarget++
                val desc = if (userAttacking) {
                    val s = pickScorer()
                    "Peluang emas! Tembakan keras ${s?.name ?: state.homeName} ditepis gemilang kiper lawan."
                } else {
                    "Penyelamatan penting! Kiper kita menggagalkan sepakan berbahaya ${state.homeName}."
                }
                events.add(0, MatchEvent(nextMin, MatchEventType.SAVE, true, desc, 0.88f))
            } else if (roll < goalChance + 0.62) {
                homeCorners++
                events.add(0, MatchEvent(nextMin, MatchEventType.CORNER, true, "Tendangan sudut untuk ${state.homeName} menekan pertahanan lawan.", 0.90f))
            } else {
                events.add(0, MatchEvent(nextMin, MatchEventType.CHANCE, true, "Sepakan ${state.homeName} melenceng tipis di sisi gawang.", 0.86f))
            }
        } else if (awayEventRoll < awayAtkProb) {
            // Away attack event
            awayShots++
            ballX = rng.nextFloat() * 0.18f + 0.04f
            momentum = (momentum - 0.12f).coerceAtLeast(0.08f)
            val userAttacking = !state.userIsHome
            val goalChance = (0.28 - diff * 0.008).coerceIn(0.14, 0.45)
            val roll = rng.nextDouble()
            if (roll < goalChance) {
                awayGoals++
                awayOnTarget++
                val text = if (userAttacking) {
                    val scorer = pickScorer()
                    val assister = pickAssister(scorer?.id)
                    if (scorer != null) goalsMap[scorer.id] = (goalsMap[scorer.id] ?: 0) + 1
                    if (assister != null && rng.nextDouble() < 0.72) {
                        assistsMap[assister.id] = (assistsMap[assister.id] ?: 0) + 1
                        "GOL! ${scorer?.name ?: state.awayName} mencetak gol berkat umpan terobosan ${assister.name}!"
                    } else {
                        "GOL! Tendangan akurat ${scorer?.name ?: state.awayName} menggetarkan jala tuan rumah!"
                    }
                } else {
                    "GOL! ${pickOpponentLastName()} sukses mencetak gol untuk ${state.awayName}."
                }
                events.add(0, MatchEvent(nextMin, MatchEventType.GOAL, false, text, 0.04f))
            } else if (roll < goalChance + 0.34) {
                awayOnTarget++
                val desc = if (userAttacking) {
                    val s = pickScorer()
                    "Nyaris gol! Tembakan ${s?.name ?: state.awayName} berhasil dihalau kiper tuan rumah."
                } else {
                    "Aksi brilian! Kiper kita terbang menepis tembakan berbahaya ${state.awayName}."
                }
                events.add(0, MatchEvent(nextMin, MatchEventType.SAVE, false, desc, 0.12f))
            } else if (roll < goalChance + 0.62) {
                awayCorners++
                events.add(0, MatchEvent(nextMin, MatchEventType.CORNER, false, "Tendangan sudut didapatkan ${state.awayName}.", 0.10f))
            } else {
                events.add(0, MatchEvent(nextMin, MatchEventType.CHANCE, false, "Serangan cepat ${state.awayName} gagal menemui sasaran.", 0.14f))
            }
        }

        // Occasional discipline / injury events
        val foulRoll = rng.nextDouble()
        if (foulRoll < 0.055) {
            val isHomeFoul = rng.nextBoolean()
            if (isHomeFoul) homeFouls++ else awayFouls++
            val userFoul = (isHomeFoul == state.userIsHome)
            val cardRoll = rng.nextDouble()
            if (cardRoll < 0.25) {
                if (userFoul) {
                    val p = state.activeStarters.randomOrNull(rng)
                    if (p != null) {
                        yellowsMap[p.id] = (yellowsMap[p.id] ?: 0) + 1
                        events.add(0, MatchEvent(nextMin, MatchEventType.YELLOW_CARD, isHomeFoul, "Kartu kuning untuk ${p.name} usai melakukan pelanggaran taktis.", 0.5f))
                    }
                } else {
                    events.add(0, MatchEvent(nextMin, MatchEventType.YELLOW_CARD, isHomeFoul, "Wasit mengacungkan kartu kuning kepada pemain ${if (isHomeFoul) state.homeName else state.awayName}.", 0.5f))
                }
            } else if (cardRoll < 0.268 && nextMin > 20) {
                if (userFoul && userRed == 0) {
                    userRed++
                    events.add(0, MatchEvent(nextMin, MatchEventType.RED_CARD, isHomeFoul, "KARTU MERAH! Tekel keras memaksa pemain kita keluar lapangan!", 0.5f))
                } else if (!userFoul && oppRed == 0) {
                    oppRed++
                    events.add(0, MatchEvent(nextMin, MatchEventType.RED_CARD, isHomeFoul, "KARTU MERAH! Pemain ${if (isHomeFoul) state.homeName else state.awayName} diusir wasit!", 0.5f))
                }
            }
        } else if (foulRoll > 0.994 && nextMin in 18..80 && injuredSet.isEmpty()) {
            val p = state.activeStarters.filter { it.posEnum != PlayerPosition.GK }.randomOrNull(rng)
            if (p != null) {
                injuredSet.add(p.id)
                events.add(0, MatchEvent(nextMin, MatchEventType.INJURY, state.userIsHome, "${p.name} mengalami cedera ringan. Pertimbangkan pergantian pemain!", 0.5f))
            }
        }

        // Halftime marker
        if (nextMin == 45) {
            events.add(0, MatchEvent(45, MatchEventType.HALFTIME, true, "Turun minum! Skor sementara ${state.homeName} $homeGoals - $awayGoals ${state.awayName}.", 0.5f))
        }

        val added = if (nextMin == 90) rng.nextInt(1, 5) else state.addedTime
        val isDone = nextMin >= 90 + added

        val motm = if (isDone) {
            val topScorerId = goalsMap.maxByOrNull { it.value }?.key
            val topAssisterId = assistsMap.maxByOrNull { it.value }?.key
            val chosen = state.activeStarters.firstOrNull { it.id == topScorerId }
                ?: state.activeStarters.firstOrNull { it.id == topAssisterId }
                ?: state.activeStarters.maxByOrNull { it.overall }
            chosen?.name ?: state.homeName
        } else state.manOfTheMatch

        if (isDone) {
            events.add(0, MatchEvent(nextMin, MatchEventType.FULLTIME, true, "Peluit panjang berbunyi! Skor akhir ${state.homeName} $homeGoals - $awayGoals ${state.awayName}. MOTM: $motm.", 0.5f))
        }

        return state.copy(
            minute = nextMin,
            addedTime = added,
            homeGoals = homeGoals,
            awayGoals = awayGoals,
            homeShots = homeShots,
            awayShots = awayShots,
            homeOnTarget = homeOnTarget,
            awayOnTarget = awayOnTarget,
            homeCorners = homeCorners,
            awayCorners = awayCorners,
            homeFouls = homeFouls,
            awayFouls = awayFouls,
            homePossession = nextPoss,
            ballX = ballX,
            momentum = momentum,
            goalsByPlayer = goalsMap,
            assistsByPlayer = assistsMap,
            yellowsByPlayer = yellowsMap,
            injuredPlayerIds = injuredSet,
            events = events.take(28),
            finished = isDone,
            manOfTheMatch = motm,
            userRedCards = userRed,
            oppRedCards = oppRed
        )
    }

    fun simulateToEnd(state: LiveMatchState): LiveMatchState {
        var current = state
        var guard = 0
        while (!current.finished && guard < 120) {
            current = stepMinute(current)
            guard++
        }
        return current
    }

    /**
     * Simulates all AI-vs-AI fixtures in the matchday and returns updated Standings list.
     */
    fun applyMatchdayToStandings(
        currentStandings: List<Standing>,
        fixtures: List<FixturePair>,
        userClubId: String,
        userHomeGoals: Int,
        userAwayGoals: Int,
        rng: Random = Random
    ): List<Standing> {
        val map = currentStandings.associateBy { it.id }.toMutableMap()

        fixtures.forEach { fix ->
            val home = map[fix.homeClubId] ?: return@forEach
            val away = map[fix.awayClubId] ?: return@forEach

            val (hg, ag) = if (fix.homeClubId == userClubId || fix.awayClubId == userClubId) {
                userHomeGoals to userAwayGoals
            } else {
                val diff = (home.strength + 2 - away.strength).coerceIn(-20, 20)
                val hLambda = (1.35 + diff * 0.055).coerceIn(0.4, 3.0)
                val aLambda = (1.15 - diff * 0.050).coerceIn(0.3, 2.8)
                sampleGoals(hLambda, rng) to sampleGoals(aLambda, rng)
            }

            map[home.id] = home.copy(
                played = home.played + 1,
                won = home.won + if (hg > ag) 1 else 0,
                drawn = home.drawn + if (hg == ag) 1 else 0,
                lost = home.lost + if (hg < ag) 1 else 0,
                goalsFor = home.goalsFor + hg,
                goalsAgainst = home.goalsAgainst + ag,
                points = home.points + when {
                    hg > ag -> 3
                    hg == ag -> 1
                    else -> 0
                }
            )
            map[away.id] = away.copy(
                played = away.played + 1,
                won = away.won + if (ag > hg) 1 else 0,
                drawn = away.drawn + if (hg == ag) 1 else 0,
                lost = away.lost + if (ag < hg) 1 else 0,
                goalsFor = away.goalsFor + ag,
                goalsAgainst = away.goalsAgainst + hg,
                points = away.points + when {
                    ag > hg -> 3
                    hg == ag -> 1
                    else -> 0
                }
            )
        }

        return sortStandings(map.values.toList())
    }

    fun sortStandings(list: List<Standing>): List<Standing> =
        list.sortedWith(
            compareByDescending<Standing> { it.points }
                .thenByDescending { it.goalDiff }
                .thenByDescending { it.goalsFor }
                .thenBy { it.clubName }
        )

    private fun sampleGoals(lambda: Double, rng: Random): Int {
        // Simple Poisson approximation
        val l = kotlin.math.exp(-lambda)
        var k = 0
        var p = 1.0
        do {
            k++
            p *= rng.nextDouble()
        } while (p > l && k < 7)
        return (k - 1).coerceIn(0, 6)
    }

    fun getPitchSlotsForFormation(formation: FormationType): List<Pair<Float, Float>> {
        // Coordinates normalized (x = 0..1 left-right, y = 0..1 top=attack, bottom=GK)
        return when (formation) {
            FormationType.F_433 -> listOf(
                0.50f to 0.89f, // 0 GK
                0.15f to 0.72f, 0.38f to 0.75f, 0.62f to 0.75f, 0.85f to 0.72f, // 1..4 DEF
                0.24f to 0.48f, 0.50f to 0.53f, 0.76f to 0.48f, // 5..7 MID
                0.18f to 0.22f, 0.50f to 0.16f, 0.82f to 0.22f  // 8..10 FWD
            )
            FormationType.F_442 -> listOf(
                0.50f to 0.89f,
                0.15f to 0.72f, 0.38f to 0.75f, 0.62f to 0.75f, 0.85f to 0.72f,
                0.15f to 0.48f, 0.38f to 0.51f, 0.62f to 0.51f, 0.85f to 0.48f,
                0.35f to 0.20f, 0.65f to 0.20f
            )
            FormationType.F_4231 -> listOf(
                0.50f to 0.89f,
                0.15f to 0.73f, 0.38f to 0.76f, 0.62f to 0.76f, 0.85f to 0.73f,
                0.35f to 0.56f, 0.65f to 0.56f,
                0.20f to 0.36f, 0.50f to 0.34f, 0.80f to 0.36f,
                0.50f to 0.15f
            )
            FormationType.F_352 -> listOf(
                0.50f to 0.89f,
                0.25f to 0.75f, 0.50f to 0.77f, 0.75f to 0.75f,
                0.12f to 0.49f, 0.32f to 0.53f, 0.50f to 0.47f, 0.68f to 0.53f, 0.88f to 0.49f,
                0.35f to 0.19f, 0.65f to 0.19f
            )
            FormationType.F_532 -> listOf(
                0.50f to 0.89f,
                0.10f to 0.68f, 0.30f to 0.75f, 0.50f to 0.77f, 0.70f to 0.75f, 0.90f to 0.68f,
                0.25f to 0.49f, 0.50f to 0.51f, 0.75f to 0.49f,
                0.35f to 0.20f, 0.65f to 0.20f
            )
        }
    }

    fun slotLabel(slot: Int, formation: FormationType): String {
        if (slot == 0) return "GK"
        return when (formation) {
            FormationType.F_433 -> when (slot) {
                1, 4 -> "FB"
                2, 3 -> "CB"
                5, 6, 7 -> "CM"
                8, 10 -> "WG"
                else -> "ST"
            }
            FormationType.F_442 -> when (slot) {
                1, 4 -> "FB"
                2, 3 -> "CB"
                5, 8 -> "WM"
                6, 7 -> "CM"
                else -> "ST"
            }
            FormationType.F_4231 -> when (slot) {
                1, 4 -> "FB"
                2, 3 -> "CB"
                5, 6 -> "DM"
                7, 9 -> "AM"
                8 -> "CAM"
                else -> "ST"
            }
            FormationType.F_352 -> when (slot) {
                1, 2, 3 -> "CB"
                4, 8 -> "WB"
                5, 6, 7 -> "CM"
                else -> "ST"
            }
            FormationType.F_532 -> when (slot) {
                1, 5 -> "WB"
                2, 3, 4 -> "CB"
                6, 7, 8 -> "CM"
                else -> "ST"
            }
        }
    }

    fun formatMoney(amountM: Double): String {
        val rounded = (amountM * 10.0).roundToInt() / 10.0
        return "€${String.format("%.1f", rounded).replace('.', ',')} Jt"
    }

    fun calculateMatchPrize(won: Boolean, drew: Boolean, clubRep: Int): Double {
        val base = when {
            won -> 2.8
            drew -> 1.2
            else -> 0.5
        }
        return ((base + (clubRep - 65) * 0.03) * 10.0).roundToInt() / 10.0
    }

    fun getPositionOrder(p: SquadPlayer): Int = when (p.posEnum) {
        PlayerPosition.GK -> 0
        PlayerPosition.DEF -> 1
        PlayerPosition.MID -> 2
        PlayerPosition.FWD -> 3
    }

    fun isSameDayResult(a: Int, b: Int): Boolean = abs(a - b) == 0
}
