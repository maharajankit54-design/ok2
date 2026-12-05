package com.vedicpanchang.core.astrology

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

enum class LunarMonthSystem { PURNIMANTA, AMANTA }
enum class EkadashiTradition { SMARTA, VAISHNAVA }
enum class TrafficLightStatus { SHUBH, MADHYAM, SAVDHANI }
enum class BhadraLoka(val labelHi: String, val isInauspicious: Boolean) {
    PRITHVI("पृथ्वी लोक (अशुभ)", true),
    SWARGA("स्वर्ग लोक (सामान्य/परिहार्य)", false),
    PATALA("पाताल लोक (सामान्य/परिहार्य)", false)
}

data class CityLocation(
    val id: Int = 1,
    val nameEn: String = "Guna",
    val nameHi: String = "गुना",
    val stateHi: String = "मध्य प्रदेश",
    val latitude: Double = 24.6464,
    val longitude: Double = 77.3113,
    val timezoneId: String = "Asia/Kolkata"
) {
    val zoneId: ZoneId get() = ZoneId.of(timezoneId)
}

data class AngaWindow(
    val index: Int, // 1-based
    val nameHi: String,
    val endTime: ZonedDateTime,
    val nextNameHi: String
)

data class ChoghadiyaSlot(
    val index: Int, // 1..8
    val nameHi: String,
    val isDay: Boolean,
    val startTime: ZonedDateTime,
    val endTime: ZonedDateTime,
    val tone: TrafficLightStatus,
    val isVaraVela: Boolean = false
)

data class MuhuratWindow(
    val nameHi: String,
    val startTime: ZonedDateTime,
    val endTime: ZonedDateTime,
    val isAuspicious: Boolean,
    val noteHi: String = ""
)

data class LiveMuhuratStatus(
    val status: TrafficLightStatus,
    val headlineHi: String,
    val sublineHi: String,
    val currentChoghadiya: ChoghadiyaSlot,
    val remainingMinutes: Long,
    val overriddenByRahukaal: Boolean,
    val overriddenByVaraVela: Boolean,
    val nextShubhSlot: ChoghadiyaSlot?
)

data class BhadraInterval(
    val startTime: ZonedDateTime,
    val endTime: ZonedDateTime,
    val loka: BhadraLoka,
    val moonRashiIndex: Int,
    val moonRashiHi: String,
    val mukhStart: ZonedDateTime,
    val mukhEnd: ZonedDateTime,
    val punchhStart: ZonedDateTime,
    val punchhEnd: ZonedDateTime
)

data class PanchakInfo(
    val isActive: Boolean,
    val typeHi: String,
    val startTime: ZonedDateTime?,
    val endTime: ZonedDateTime?,
    val restrictedTasksHi: List<String> = listOf(
        "दक्षिण दिशा की यात्रा",
        "चारपाई या पलंग बुनवाना",
        "छत डलवाना",
        "ईंधन/लकड़ी एकत्र करना",
        "शव दाह (शास्त्रीय विधि से शांति आवश्यक)"
    )
)

data class DishaShoolInfo(
    val directionHi: String,
    val pariharHi: String
)

data class PanchangDay(
    val date: LocalDate,
    val city: CityLocation,
    val vedicWeekday: Int, // 0=Sunday .. 6=Saturday
    val vaarHi: String,
    val sunrise: ZonedDateTime,
    val sunset: ZonedDateTime,
    val nextSunrise: ZonedDateTime,
    val tithi: AngaWindow,
    val pakshaHi: String,
    val nakshatra: AngaWindow,
    val yoga: AngaWindow,
    val karana: AngaWindow,
    val moonRashiIndex: Int, // 1..12
    val moonRashiHi: String,
    val sunRashiIndex: Int,
    val sunRashiHi: String,
    val masaPurnimantaHi: String,
    val masaAmantaHi: String,
    val isAdhikaMasa: Boolean,
    val vikramSamvat: Int,
    val rituHi: String,
    val ayanaHi: String,
    val dayChoghadiya: List<ChoghadiyaSlot>,
    val nightChoghadiya: List<ChoghadiyaSlot>,
    val rahukaal: MuhuratWindow,
    val yamaganda: MuhuratWindow,
    val gulika: MuhuratWindow,
    val abhijit: MuhuratWindow?,
    val abhijitNoteHi: String,
    val dishaShool: DishaShoolInfo,
    val bhadraIntervals: List<BhadraInterval>,
    val panchak: PanchakInfo
)

enum class PlanetId(val hindiName: String, val shortHi: String) {
    SUN("सूर्य", "सू"),
    MOON("चंद्र", "चं"),
    MARS("मंगल", "मं"),
    MERCURY("बुध", "बु"),
    JUPITER("गुरु", "गु"),
    VENUS("शुक्र", "शु"),
    SATURN("शनि", "श"),
    RAHU("राहु", "रा"),
    KETU("केतु", "के")
}

enum class PlanetDignity(val symbol: String, val labelHi: String) {
    EXALTED("↑", "उच्च"),
    DEBILITATED("↓", "नीच"),
    OWN("", "स्वराशि"),
    NEUTRAL("", "सामान्य")
}

data class PlanetPosition(
    val planet: PlanetId,
    val siderealLongitude: Double,
    val rashiIndex: Int, // 1..12
    val rashiHi: String,
    val degreeInRashi: Double,
    val nakshatraIndex: Int, // 1..27
    val nakshatraHi: String,
    val pada: Int, // 1..4
    val houseFromLagna: Int, // 1..12
    val navamshaRashiIndex: Int, // 1..12
    val isRetrograde: Boolean,
    val isCombust: Boolean,
    val dignity: PlanetDignity
) {
    fun formatDms(): String {
        val d = degreeInRashi.toInt()
        val m = ((degreeInRashi - d) * 60.0).toInt()
        return "%02d°%02d'".format(d, m)
    }

    fun shortChartLabel(): String {
        val sb = StringBuilder(planet.shortHi)
        if (isRetrograde && planet != PlanetId.RAHU && planet != PlanetId.KETU) sb.append("(व)")
        if (isCombust) sb.append("*")
        if (dignity.symbol.isNotEmpty()) sb.append(dignity.symbol)
        return sb.toString()
    }
}

data class AvakahadaChakra(
    val payaHi: String,
    val varnaHi: String,
    val yoniHi: String,
    val ganaHi: String,
    val nadiHi: String,
    val lagnaHi: String,
    val rashiHi: String,
    val nakshatraPadaHi: String
)

data class AntardashaPeriod(
    val lordHi: String,
    val startDate: LocalDate,
    val endDate: LocalDate
)

data class MahadashaPeriod(
    val lordHi: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val antardashas: List<AntardashaPeriod>
)

data class SadeSatiPhase(
    val phaseNameHi: String, // उदय (12वाँ), शिखर (1ला), अस्त (2रा), ढैय्या (4था/8वाँ)
    val startDate: LocalDate,
    val endDate: LocalDate,
    val isRetrogradeReentry: Boolean = false
)

data class KundaliReport(
    val nativeName: String,
    val birthDateTime: ZonedDateTime,
    val city: CityLocation,
    val birthTimeUnknown: Boolean,
    val ayanamsaDeg: Double,
    val lagnaLongitude: Double,
    val lagnaRashiIndex: Int,
    val lagnaRashiHi: String,
    val navamshaLagnaRashiIndex: Int,
    val planets: List<PlanetPosition>,
    val avakahada: AvakahadaChakra,
    val birthPanchang: PanchangDay,
    val mahadashas: List<MahadashaPeriod>,
    val sadeSatiPhases: List<SadeSatiPhase>
)

data class TarabalResult(
    val taraNumber: Int, // 1..9
    val taraNameHi: String,
    val isFavorable: Boolean
)

data class ChandrabalResult(
    val relativeHouse: Int, // 1..12
    val isFavorable: Boolean
)

data class DailyPersonalGuidance(
    val tarabal: TarabalResult,
    val chandrabal: ChandrabalResult,
    val activeDashaSummaryHi: String,
    val guidanceLineHi: String,
    val simpleRemedyHi: String
)

data class EkadashiEvent(
    val date: LocalDate,
    val nameHi: String,
    val pakshaHi: String,
    val tradition: EkadashiTradition,
    val paranaStart: ZonedDateTime,
    val paranaEnd: ZonedDateTime,
    val hariVasaraEnd: ZonedDateTime
)

data class FamilyTithiOccurrence(
    val year: Int,
    val englishDate: LocalDate,
    val masaHi: String,
    val pakshaHi: String,
    val tithiHi: String,
    val isAdhikaMasa: Boolean
)
