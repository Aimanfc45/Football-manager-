package com.example.data.seed

import com.example.data.model.ClubTemplate
import com.example.data.model.FixturePair
import com.example.data.model.PlayerPosition
import com.example.data.model.SquadPlayer
import com.example.data.model.TransferTarget
import kotlin.math.roundToInt
import kotlin.random.Random

object LeagueCatalog {

    const val LEAGUE_NAME = "Liga Nusantara Pro"
    const val TOTAL_MATCHDAYS = 18
    const val MAX_SQUAD_SIZE = 25
    const val MIN_SQUAD_SIZE = 14
    const val SCOUT_FEE_M = 1.0

    val clubs: List<ClubTemplate> = listOf(
        ClubTemplate(
            id = "garuda_fc",
            name = "Garuda FC",
            shortName = "GRD",
            city = "Jakarta",
            stadium = "Stadion Utama Senayan",
            colorHex = "#1ED760",
            strength = 78,
            startingBudgetM = 48.0,
            motto = "Terbang Tinggi Tanpa Batas"
        ),
        ClubTemplate(
            id = "persatuan_bdg",
            name = "Persatuan Bandung",
            shortName = "PBD",
            city = "Bandung",
            stadium = "Arena Lautan Biru",
            colorHex = "#3B82F6",
            strength = 76,
            startingBudgetM = 42.0,
            motto = "Solidaritas Biru di Atas Lapangan"
        ),
        ClubTemplate(
            id = "bintang_sby",
            name = "Bintang Surabaya",
            shortName = "BSB",
            city = "Surabaya",
            stadium = "Gelora Pahlawan",
            colorHex = "#EF4444",
            strength = 75,
            startingBudgetM = 40.0,
            motto = "Nyali Baja Kota Pahlawan"
        ),
        ClubTemplate(
            id = "bali_ombak",
            name = "Bali Ombak",
            shortName = "BOM",
            city = "Denpasar",
            stadium = "Stadion Samudra",
            colorHex = "#14B8A6",
            strength = 74,
            startingBudgetM = 38.0,
            motto = "Tenang Mengalir, Tajam Menyerang"
        ),
        ClubTemplate(
            id = "merdeka_ygy",
            name = "Merdeka United",
            shortName = "MRD",
            city = "Yogyakarta",
            stadium = "Stadion Mataram",
            colorHex = "#F59E0B",
            strength = 73,
            startingBudgetM = 34.0,
            motto = "Sepak Bola Indah & Berjiwa"
        ),
        ClubTemplate(
            id = "sriwijaya_plb",
            name = "Sriwijaya Putra",
            shortName = "SWP",
            city = "Palembang",
            stadium = "Stadion Bumi Sriwijaya",
            colorHex = "#F4C542",
            strength = 72,
            startingBudgetM = 32.0,
            motto = "Kejayaan Emas Nusantara"
        ),
        ClubTemplate(
            id = "arema_mlg",
            name = "Arema Singa",
            shortName = "ARS",
            city = "Malang",
            stadium = "Kandang Singa Arena",
            colorHex = "#6366F1",
            strength = 72,
            startingBudgetM = 30.0,
            motto = "Satu Jiwa, Tak Pernah Gentar"
        ),
        ClubTemplate(
            id = "borneo_smd",
            name = "Borneo Harimau",
            shortName = "BRN",
            city = "Samarinda",
            stadium = "Stadion Mahakam",
            colorHex = "#F97316",
            strength = 71,
            startingBudgetM = 33.0,
            motto = "Ganas di Kandang, Cerdas di Tandang"
        ),
        ClubTemplate(
            id = "laskar_mks",
            name = "Laskar Makassar",
            shortName = "LMK",
            city = "Makassar",
            stadium = "Stadion Phinisi",
            colorHex = "#DC2626",
            strength = 70,
            startingBudgetM = 28.0,
            motto = "Angin Kencang dari Timur"
        ),
        ClubTemplate(
            id = "pesisir_smg",
            name = "Pesisir Semarang",
            shortName = "PSG",
            city = "Semarang",
            stadium = "Stadion Pandanaran",
            colorHex = "#0EA5E9",
            strength = 69,
            startingBudgetM = 26.0,
            motto = "Bangkit Bersama Ombak Utara"
        )
    )

    private val firstNames = listOf(
        "Rizky", "Bagas", "Dimas", "Pratama", "Arif", "Fajar", "Hendra", "Rendra",
        "Galih", "Bayu", "Dafa", "Naufal", "Alvin", "Kevin", "Rafael", "Lucas",
        "Mateo", "Ilham", "Surya", "Yusuf", "Taufik", "Wawan", "Bima", "Satria",
        "Zaki", "Farhan", "Adit", "Gilang", "Evan", "Jordi", "Nico", "Raka",
        "Reza", "Sandro", "Tariq", "Vino", "Yohan", "Andra", "Fikri", "Diaz"
    )

    private val lastNames = listOf(
        "Pratama", "Saputra", "Wijaya", "Kurniawan", "Santoso", "Hidayat", "Putra",
        "Ramadhan", "Maulana", "Firmansyah", "Nugroho", "Setiawan", "Gunawan",
        "Syahputra", "Rahman", "Siregar", "Hakim", "Kusuma", "Silva", "Mendes",
        "Kovac", "Santos", "Alvarez", "Lubis", "Purnomo", "Permana", "Darwis",
        "Mulyadi", "Nasution", "Pangestu", "Suharto", "Wibowo", "Tanjung", "Fauzi"
    )

    private val originClubs = listOf(
        "Akademi Nusantara", "KL City Stars", "Bangkok United B", "Osaka Youth SC",
        "Porto Atletico B", "Sevilla Promesas", "Melbourne FC", "Seoul Rangers",
        "Cebu Harbor", "Johor Athletic", "Lisbon Sporting B", "Utrecht Jong"
    )

    fun getClubById(id: String): ClubTemplate =
        clubs.firstOrNull { it.id == id } ?: clubs.first()

    /**
     * Generates a deterministic double round-robin schedule for all 10 clubs (18 matchdays).
     */
    fun generateSeasonFixtures(season: Int): Map<Int, List<FixturePair>> {
        val baseIds = clubs.map { it.id }.toMutableList()
        // Rotate slightly per season so fixtures feel fresh
        val rotateOffset = (season - 1) % (baseIds.size - 1)
        val rotating = baseIds.drop(1).toMutableList()
        repeat(rotateOffset) {
            rotating.add(0, rotating.removeAt(rotating.lastIndex))
        }
        val ordered = listOf(baseIds.first()) + rotating

        val n = ordered.size
        val rounds = n - 1
        val result = mutableMapOf<Int, MutableList<FixturePair>>()

        val pool = ordered.toMutableList()
        for (round in 0 until rounds) {
            val mdFirst = round + 1
            val mdSecond = round + 1 + rounds
            val listFirst = mutableListOf<FixturePair>()
            val listSecond = mutableListOf<FixturePair>()
            for (i in 0 until n / 2) {
                val a = pool[i]
                val b = pool[n - 1 - i]
                if ((round + i) % 2 == 0) {
                    listFirst.add(FixturePair(mdFirst, a, b))
                    listSecond.add(FixturePair(mdSecond, b, a))
                } else {
                    listFirst.add(FixturePair(mdFirst, b, a))
                    listSecond.add(FixturePair(mdSecond, a, b))
                }
            }
            result[mdFirst] = listFirst
            result[mdSecond] = listSecond

            // Circle rotation keeping index 0 fixed
            val last = pool.removeAt(pool.lastIndex)
            pool.add(1, last)
        }
        return result
    }

    fun generateStartingSquad(club: ClubTemplate, seed: Int = club.id.hashCode()): List<SquadPlayer> {
        val rng = Random(seed)
        val baseOvr = club.strength
        val usedNames = mutableSetOf<String>()
        val usedJerseys = mutableSetOf<Int>()

        fun pickName(): String {
            repeat(40) {
                val candidate = "${firstNames[rng.nextInt(firstNames.size)]} ${lastNames[rng.nextInt(lastNames.size)]}"
                if (usedNames.add(candidate)) return candidate
            }
            return "Pemain ${rng.nextInt(10, 99)}"
        }

        fun pickJersey(preferred: Int): Int {
            if (usedJerseys.add(preferred)) return preferred
            for (num in 1..99) {
                if (usedJerseys.add(num)) return num
            }
            return 99
        }

        // Default 4-3-3 layout: 1 GK, 4 DEF, 3 MID, 3 FWD starters + 7 bench (total 18)
        data class Spec(val pos: PlayerPosition, val starter: Boolean, val slot: Int, val jersey: Int, val ovrDelta: Int)
        val specs = listOf(
            // Starters (11)
            Spec(PlayerPosition.GK, true, 0, 1, 1),
            Spec(PlayerPosition.DEF, true, 1, 2, 0),
            Spec(PlayerPosition.DEF, true, 2, 4, 2),
            Spec(PlayerPosition.DEF, true, 3, 5, 1),
            Spec(PlayerPosition.DEF, true, 4, 3, -1),
            Spec(PlayerPosition.MID, true, 5, 6, 1),
            Spec(PlayerPosition.MID, true, 6, 8, 3),
            Spec(PlayerPosition.MID, true, 7, 10, 2),
            Spec(PlayerPosition.FWD, true, 8, 7, 1),
            Spec(PlayerPosition.FWD, true, 9, 9, 4),
            Spec(PlayerPosition.FWD, true, 10, 11, 0),
            // Bench (7)
            Spec(PlayerPosition.GK, false, -1, 12, -6),
            Spec(PlayerPosition.DEF, false, -1, 14, -4),
            Spec(PlayerPosition.DEF, false, -1, 15, -5),
            Spec(PlayerPosition.MID, false, -1, 16, -3),
            Spec(PlayerPosition.MID, false, -1, 18, -5),
            Spec(PlayerPosition.FWD, false, -1, 19, -3),
            Spec(PlayerPosition.FWD, false, -1, 21, -6)
        )

        return specs.mapIndexed { idx, spec ->
            val ovr = (baseOvr + spec.ovrDelta + rng.nextInt(-2, 3)).coerceIn(58, 92)
            val age = when {
                spec.starter && idx == 2 -> rng.nextInt(26, 31)
                spec.starter -> rng.nextInt(21, 29)
                else -> rng.nextInt(18, 25)
            }
            val attrs = generateAttributes(spec.pos, ovr, rng)
            SquadPlayer(
                id = "p_${String.format("%02d", idx + 1)}",
                name = pickName(),
                position = spec.pos.code,
                overall = ovr,
                pace = attrs.pace,
                shooting = attrs.shooting,
                passing = attrs.passing,
                defending = attrs.defending,
                stamina = rng.nextInt(90, 100),
                morale = rng.nextInt(76, 92),
                age = age,
                marketValueM = calcMarketValueM(ovr, age),
                wageK = calcWageK(ovr),
                starter = spec.starter,
                captain = (idx == 6), // Star central midfielder starts as captain
                injuredMatches = 0,
                goals = 0,
                assists = 0,
                yellowCards = 0,
                apps = 0,
                jerseyNumber = pickJersey(spec.jersey),
                pitchSlot = spec.slot
            )
        }
    }

    fun generateTransferMarket(
        count: Int = 12,
        targetStrength: Int = 76,
        seed: Int = Random.nextInt()
    ): List<TransferTarget> {
        val rng = Random(seed)
        val positions = listOf(
            PlayerPosition.GK, PlayerPosition.DEF, PlayerPosition.DEF, PlayerPosition.DEF,
            PlayerPosition.MID, PlayerPosition.MID, PlayerPosition.MID, PlayerPosition.MID,
            PlayerPosition.FWD, PlayerPosition.FWD, PlayerPosition.FWD, PlayerPosition.GK
        )
        val used = mutableSetOf<String>()
        return (0 until count).map { idx ->
            val pos = positions[idx % positions.size]
            val ovr = (targetStrength + rng.nextInt(-6, 10)).coerceIn(64, 91)
            val age = rng.nextInt(18, 30)
            val attrs = generateAttributes(pos, ovr, rng)
            val name = generateSequence {
                "${firstNames[rng.nextInt(firstNames.size)]} ${lastNames[rng.nextInt(lastNames.size)]}"
            }.first { used.add(it) }
            val asking = (calcMarketValueM(ovr, age) * rng.nextDouble(0.92, 1.18))
                .let { (it * 10).roundToInt() / 10.0 }
                .coerceAtLeast(1.2)
            TransferTarget(
                id = "t_${System.currentTimeMillis() % 100000}_${idx}",
                name = name,
                clubOrigin = originClubs[rng.nextInt(originClubs.size)],
                position = pos.code,
                overall = ovr,
                pace = attrs.pace,
                shooting = attrs.shooting,
                passing = attrs.passing,
                defending = attrs.defending,
                age = age,
                askingPriceM = asking,
                wageK = calcWageK(ovr),
                sold = false
            )
        }
    }

    data class PlayerAttrs(val pace: Int, val shooting: Int, val passing: Int, val defending: Int)

    private fun generateAttributes(pos: PlayerPosition, ovr: Int, rng: Random): PlayerAttrs = when (pos) {
        PlayerPosition.GK -> PlayerAttrs(
            pace = (ovr - 18 + rng.nextInt(-4, 5)).coerceIn(38, 76),
            shooting = (ovr - 30 + rng.nextInt(-4, 5)).coerceIn(32, 60),
            passing = (ovr - 6 + rng.nextInt(-5, 6)).coerceIn(48, 86),
            defending = (ovr + 4 + rng.nextInt(-3, 4)).coerceIn(58, 95)
        )
        PlayerPosition.DEF -> PlayerAttrs(
            pace = (ovr - 2 + rng.nextInt(-6, 7)).coerceIn(48, 92),
            shooting = (ovr - 18 + rng.nextInt(-6, 6)).coerceIn(36, 75),
            passing = (ovr - 4 + rng.nextInt(-5, 6)).coerceIn(46, 88),
            defending = (ovr + 4 + rng.nextInt(-2, 4)).coerceIn(56, 95)
        )
        PlayerPosition.MID -> PlayerAttrs(
            pace = (ovr + rng.nextInt(-5, 6)).coerceIn(52, 93),
            shooting = (ovr - 4 + rng.nextInt(-5, 7)).coerceIn(48, 90),
            passing = (ovr + 4 + rng.nextInt(-2, 5)).coerceIn(58, 96),
            defending = (ovr - 6 + rng.nextInt(-7, 7)).coerceIn(45, 88)
        )
        PlayerPosition.FWD -> PlayerAttrs(
            pace = (ovr + 4 + rng.nextInt(-3, 6)).coerceIn(58, 97),
            shooting = (ovr + 5 + rng.nextInt(-2, 5)).coerceIn(60, 96),
            passing = (ovr - 4 + rng.nextInt(-5, 6)).coerceIn(50, 90),
            defending = (ovr - 24 + rng.nextInt(-6, 6)).coerceIn(32, 65)
        )
    }

    fun calcMarketValueM(overall: Int, age: Int): Double {
        val base = when {
            overall >= 88 -> 42.0
            overall >= 84 -> 26.0
            overall >= 80 -> 15.0
            overall >= 76 -> 9.0
            overall >= 72 -> 5.2
            overall >= 68 -> 2.8
            else -> 1.5
        }
        val ageFactor = when {
            age <= 21 -> 1.32
            age <= 25 -> 1.15
            age <= 28 -> 1.0
            age <= 31 -> 0.78
            else -> 0.55
        }
        return ((base * ageFactor) * 10.0).roundToInt() / 10.0
    }

    fun calcWageK(overall: Int): Int = when {
        overall >= 88 -> 120
        overall >= 84 -> 85
        overall >= 80 -> 58
        overall >= 76 -> 40
        overall >= 72 -> 28
        overall >= 68 -> 19
        else -> 12
    }
}
