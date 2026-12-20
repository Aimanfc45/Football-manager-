package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PlayerPosition(val code: String, val labelId: String) {
    GK("GK", "Kiper"),
    DEF("DEF", "Bek"),
    MID("MID", "Gelandang"),
    FWD("FWD", "Penyerang");

    companion object {
        fun fromCode(raw: String): PlayerPosition =
            entries.firstOrNull { it.code == raw } ?: MID
    }
}

enum class FormationType(val code: String, val defCount: Int, val midCount: Int, val fwdCount: Int) {
    F_433("4-3-3", 4, 3, 3),
    F_442("4-4-2", 4, 4, 2),
    F_4231("4-2-3-1", 4, 5, 1),
    F_352("3-5-2", 3, 5, 2),
    F_532("5-3-2", 5, 3, 2);

    companion object {
        fun fromCode(raw: String): FormationType =
            entries.firstOrNull { it.code == raw } ?: F_433
    }
}

enum class MentalityType(val code: String, val labelId: String, val attackMod: Float, val defenseMod: Float) {
    DEFENSIVE("DEFENSIVE", "Bertahan", 0.86f, 1.16f),
    BALANCED("BALANCED", "Seimbang", 1.0f, 1.0f),
    ATTACKING("ATTACKING", "Menyerang", 1.14f, 0.90f),
    ALL_OUT("ALL_OUT", "Total Attack", 1.26f, 0.78f);

    companion object {
        fun fromCode(raw: String): MentalityType =
            entries.firstOrNull { it.code == raw } ?: BALANCED
    }
}

enum class PressingType(val code: String, val labelId: String, val staminaDrain: Int, val bonusMod: Float) {
    LOW("LOW", "Rendah", 6, 0.96f),
    MEDIUM("MEDIUM", "Sedang", 10, 1.02f),
    HIGH("HIGH", "Tinggi", 15, 1.08f);

    companion object {
        fun fromCode(raw: String): PressingType =
            entries.firstOrNull { it.code == raw } ?: MEDIUM
    }
}

enum class PassingStyleType(val code: String, val labelId: String, val possessionBonus: Int) {
    SHORT("SHORT", "Pendek", 5),
    MIXED("MIXED", "Campuran", 0),
    DIRECT("DIRECT", "Langsung", -4);

    companion object {
        fun fromCode(raw: String): PassingStyleType =
            entries.firstOrNull { it.code == raw } ?: MIXED
    }
}

@Keep
@IgnoreExtraProperties
data class Career(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val clubShort: String = "",
    val clubColorHex: String = "#1ED760",
    val managerName: String = "",
    val season: Int = 1,
    val currentMatchday: Int = 1,
    val totalMatchdays: Int = 18,
    val budgetM: Double = 30.0,
    val reputation: Int = 70,
    val formation: String = "4-3-3",
    val mentality: String = "BALANCED",
    val pressing: String = "MEDIUM",
    val passingStyle: String = "MIXED",
    val seasonStatus: String = "ACTIVE",
    val lastTrainingMatchday: Int = 0,
    val trophies: Int = 0,
    val winsTotal: Int = 0,
    val drawsTotal: Int = 0,
    val lossesTotal: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadPlayer(
    @DocumentId val id: String = "",
    val name: String = "",
    val position: String = "MID",
    val overall: Int = 70,
    val pace: Int = 70,
    val shooting: Int = 70,
    val passing: Int = 70,
    val defending: Int = 70,
    val stamina: Int = 95,
    val morale: Int = 80,
    val age: Int = 24,
    val marketValueM: Double = 5.0,
    val wageK: Int = 25,
    val starter: Boolean = false,
    val captain: Boolean = false,
    val injuredMatches: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val yellowCards: Int = 0,
    val apps: Int = 0,
    val jerseyNumber: Int = 10,
    val pitchSlot: Int = -1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val posEnum: PlayerPosition get() = PlayerPosition.fromCode(position)
    val available: Boolean get() = injuredMatches <= 0
}

@Keep
@IgnoreExtraProperties
data class Standing(
    @DocumentId val id: String = "",
    val clubName: String = "",
    val shortName: String = "",
    val colorHex: String = "#1ED760",
    val strength: Int = 72,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0,
    val userClub: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val goalDiff: Int get() = goalsFor - goalsAgainst
}

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val season: Int = 1,
    val matchday: Int = 1,
    val homeClubId: String = "",
    val homeName: String = "",
    val awayClubId: String = "",
    val awayName: String = "",
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val possessionHome: Int = 50,
    val shotsHome: Int = 0,
    val shotsAway: Int = 0,
    val manOfTheMatch: String = "",
    val events: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransferTarget(
    @DocumentId val id: String = "",
    val name: String = "",
    val clubOrigin: String = "",
    val position: String = "MID",
    val overall: Int = 75,
    val pace: Int = 75,
    val shooting: Int = 75,
    val passing: Int = 75,
    val defending: Int = 75,
    val age: Int = 23,
    val askingPriceM: Double = 8.0,
    val wageK: Int = 35,
    val sold: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val posEnum: PlayerPosition get() = PlayerPosition.fromCode(position)
}

data class ClubTemplate(
    val id: String,
    val name: String,
    val shortName: String,
    val city: String,
    val stadium: String,
    val colorHex: String,
    val strength: Int,
    val startingBudgetM: Double,
    val motto: String
)

data class FixturePair(
    val matchday: Int,
    val homeClubId: String,
    val awayClubId: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppTab(val route: String) {
    HOME("home"),
    SQUAD("squad"),
    TACTICS("tactics"),
    TRANSFERS("transfers"),
    TABLE("table")
}
