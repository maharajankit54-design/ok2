package com.vedicpanchang.core.astrology

import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.floor

object PanchangCalculator {

    private fun tithiAngle(jd: Double): Double =
        Ephemeris.norm360(Ephemeris.moonTropicalLongitude(jd) - Ephemeris.sunTropicalLongitude(jd))

    private fun yogaAngle(jd: Double): Double =
        Ephemeris.norm360(
            Ephemeris.planetSiderealLongitude(PlanetId.SUN, jd) +
                Ephemeris.planetSiderealLongitude(PlanetId.MOON, jd)
        )

    private fun findCrossingAfter(
        startJd: Double,
        targetDeg: Double,
        maxSearchDays: Double,
        angleFn: (Double) -> Double
    ): Double {
        val step = 0.04 // ~57 minutes
        var prevJd = startJd
        var prevDiff = BrentSolver.signedAngleDiff(angleFn(prevJd), targetDeg)
        var t = startJd + step
        while (t <= startJd + maxSearchDays) {
            val curDiff = BrentSolver.signedAngleDiff(angleFn(t), targetDeg)
            if (prevDiff <= 0.0 && curDiff >= 0.0 && (curDiff - prevDiff) < 120.0) {
                return BrentSolver.findRoot(prevJd, t) { jd ->
                    BrentSolver.signedAngleDiff(angleFn(jd), targetDeg)
                }
            }
            prevJd = t
            prevDiff = curDiff
            t += step
        }
        return startJd + 1.0
    }

    fun karanaNameForHalfTithi(halfTithiIndex0: Int): String {
        return when (halfTithiIndex0) {
            0 -> "किंस्तुघ्न"
            57 -> "शकुनि"
            58 -> "चतुष्पाद"
            59 -> "नाग"
            else -> VedicConstants.MOVABLE_KARANA_HI[(halfTithiIndex0 - 1) % 7]
        }
    }

    /** Java DayOfWeek (1=Mon..7=Sun) -> Vedic weekday (0=Sun..6=Sat). */
    fun toVedicWeekday(date: LocalDate): Int = date.dayOfWeek.value % 7

    fun calculatePanchang(date: LocalDate, city: CityLocation): PanchangDay {
        val (sunrise, sunset) = Ephemeris.calculateSunriseSunset(date, city)
        val (nextSunrise, _) = Ephemeris.calculateSunriseSunset(date.plusDays(1), city)
        val zone = city.zoneId
        val srJd = Ephemeris.zonedToJd(sunrise)
        val vedicWeekday = toVedicWeekday(date)

        // 1. Tithi (12 deg each)
        val tAngle = tithiAngle(srJd)
        val tithiIdx0 = floor(tAngle / 12.0).toInt().coerceIn(0, 29)
        val tithiTarget = Ephemeris.norm360((tithiIdx0 + 1) * 12.0)
        val tithiEndJd = findCrossingAfter(srJd, tithiTarget, 1.5, ::tithiAngle)
        val nextTithiIdx0 = (tithiIdx0 + 1) % 30
        val tithiWindow = AngaWindow(
            index = tithiIdx0 + 1,
            nameHi = VedicConstants.TITHI_NAMES_HI[tithiIdx0],
            endTime = Ephemeris.jdToZoned(tithiEndJd, zone),
            nextNameHi = VedicConstants.TITHI_NAMES_HI[nextTithiIdx0]
        )
        val pakshaHi = if (tithiIdx0 < 15) "शुक्ल पक्ष" else "कृष्ण पक्ष"

        // 2. Nakshatra (13°20' = 360/27 deg each)
        val moonSid = Ephemeris.planetSiderealLongitude(PlanetId.MOON, srJd)
        val nakStep = 360.0 / 27.0
        val nakIdx0 = floor(moonSid / nakStep).toInt().coerceIn(0, 26)
        val nakTarget = Ephemeris.norm360((nakIdx0 + 1) * nakStep)
        val nakEndJd = findCrossingAfter(srJd, nakTarget, 1.5) { jd ->
            Ephemeris.planetSiderealLongitude(PlanetId.MOON, jd)
        }
        val nakWindow = AngaWindow(
            index = nakIdx0 + 1,
            nameHi = VedicConstants.NAKSHATRA_NAMES_HI[nakIdx0],
            endTime = Ephemeris.jdToZoned(nakEndJd, zone),
            nextNameHi = VedicConstants.NAKSHATRA_NAMES_HI[(nakIdx0 + 1) % 27]
        )

        // 3. Yoga (360/27 deg each)
        val yAngle = yogaAngle(srJd)
        val yogaIdx0 = floor(yAngle / nakStep).toInt().coerceIn(0, 26)
        val yogaTarget = Ephemeris.norm360((yogaIdx0 + 1) * nakStep)
        val yogaEndJd = findCrossingAfter(srJd, yogaTarget, 1.5, ::yogaAngle)
        val yogaWindow = AngaWindow(
            index = yogaIdx0 + 1,
            nameHi = VedicConstants.YOGA_NAMES_HI[yogaIdx0],
            endTime = Ephemeris.jdToZoned(yogaEndJd, zone),
            nextNameHi = VedicConstants.YOGA_NAMES_HI[(yogaIdx0 + 1) % 27]
        )

        // 4. Karana (6 deg each)
        val karanaIdx0 = floor(tAngle / 6.0).toInt().coerceIn(0, 59)
        val karanaTarget = Ephemeris.norm360((karanaIdx0 + 1) * 6.0)
        val karanaEndJd = findCrossingAfter(srJd, karanaTarget, 1.0, ::tithiAngle)
        val karanaWindow = AngaWindow(
            index = karanaIdx0 + 1,
            nameHi = karanaNameForHalfTithi(karanaIdx0),
            endTime = Ephemeris.jdToZoned(karanaEndJd, zone),
            nextNameHi = karanaNameForHalfTithi((karanaIdx0 + 1) % 60)
        )

        // Moon & Sun Rashi
        val moonRashiIdx = floor(moonSid / 30.0).toInt().coerceIn(0, 11) + 1
        val sunSid = Ephemeris.planetSiderealLongitude(PlanetId.SUN, srJd)
        val sunRashiIdx = floor(sunSid / 30.0).toInt().coerceIn(0, 11) + 1

        // Lunar Masa (Amanta & Purnimanta) + Adhika Masa detection
        val (masaAmantaIdx, isAdhika) = computeLunarMasa(srJd)
        val masaPurnimantaIdx = if (tithiIdx0 >= 15) (masaAmantaIdx + 1) % 12 else masaAmantaIdx
        val adhikaPrefix = if (isAdhika) "अधिक " else ""
        val masaAmantaHi = adhikaPrefix + VedicConstants.MASA_NAMES_HI[masaAmantaIdx]
        val masaPurnimantaHi = adhikaPrefix + VedicConstants.MASA_NAMES_HI[masaPurnimantaIdx]

        // Vikram Samvat (transitions at Chaitra Shukla Pratipada)
        val vikramSamvat = if (date.monthValue < 3 || (date.monthValue == 3 && masaAmantaIdx == 11)) {
            date.year + 56
        } else {
            date.year + 57
        }

        val rituHi = when (sunRashiIdx) {
            12, 1 -> "वसंत"
            2, 3 -> "ग्रीष्म"
            4, 5 -> "वर्षा"
            6, 7 -> "शरद"
            8, 9 -> "हेमंत"
            else -> "शिशिर"
        }
        val ayanaHi = if (sunRashiIdx in 10..12 || sunRashiIdx in 1..3) "उत्तरायण" else "दक्षिणायन"

        // Day & Night Choghadiya (8 equal parts each)
        val dayDurationSec = Duration.between(sunrise, sunset).seconds
        val nightDurationSec = Duration.between(sunset, nextSunrise).seconds
        val daySlotSec = dayDurationSec / 8.0
        val nightSlotSec = nightDurationSec / 8.0

        val dayChoghadiya = (0 until 8).map { i ->
            val name = VedicConstants.DAY_CHOGHADIYA[vedicWeekday][i]
            val start = sunrise.plusSeconds((i * daySlotSec).toLong())
            val end = sunrise.plusSeconds(((i + 1) * daySlotSec).toLong())
            ChoghadiyaSlot(
                index = i + 1,
                nameHi = name,
                isDay = true,
                startTime = start,
                endTime = end,
                tone = choghadiyaTone(name),
                isVaraVela = (i + 1) == VedicConstants.VARA_VELA_SLOT[vedicWeekday]
            )
        }

        val nightChoghadiya = (0 until 8).map { i ->
            val name = VedicConstants.NIGHT_CHOGHADIYA[vedicWeekday][i]
            val start = sunset.plusSeconds((i * nightSlotSec).toLong())
            val end = sunset.plusSeconds(((i + 1) * nightSlotSec).toLong())
            ChoghadiyaSlot(
                index = i + 1,
                nameHi = name,
                isDay = false,
                startTime = start,
                endTime = end,
                tone = choghadiyaTone(name),
                isVaraVela = false
            )
        }

        // Rahukaal, Yamaganda, Gulika, Abhijit
        fun daySlotWindow(slot1Based: Int, title: String): MuhuratWindow {
            val s = sunrise.plusSeconds(((slot1Based - 1) * daySlotSec).toLong())
            val e = sunrise.plusSeconds((slot1Based * daySlotSec).toLong())
            return MuhuratWindow(title, s, e, isAuspicious = false)
        }
        val rahukaal = daySlotWindow(VedicConstants.RAHUKAAL_SLOT[vedicWeekday], "राहुकाल")
        val yamaganda = daySlotWindow(VedicConstants.YAMAGANDA_SLOT[vedicWeekday], "यमगंड")
        val gulika = daySlotWindow(VedicConstants.GULIKA_SLOT[vedicWeekday], "गुलिक काल")

        val abhijitSlotSec = dayDurationSec / 15.0
        val abhijit = if (vedicWeekday == 3) {
            null
        } else {
            MuhuratWindow(
                nameHi = "अभिजित मुहूर्त",
                startTime = sunrise.plusSeconds((7 * abhijitSlotSec).toLong()),
                endTime = sunrise.plusSeconds((8 * abhijitSlotSec).toLong()),
                isAuspicious = true,
                noteHi = "सर्वश्रेष्ठ मध्याह्न शुभ मुहूर्त"
            )
        }
        val abhijitNote = if (vedicWeekday == 3) "बुधवार को अभिजित मुहूर्त वर्जित माना जाता है" else "शुभ कार्य हेतु उत्तम"

        // Smart Bhadra (with mid-Vishti Moon Rashi split)
        val bhadraIntervals = computeBhadraForVedicDay(srJd, Ephemeris.zonedToJd(nextSunrise), zone)

        // Smart Panchak (Moon 300..360 deg, typed by starting Vedic weekday)
        val panchak = computePanchak(srJd, city)

        return PanchangDay(
            date = date,
            city = city,
            vedicWeekday = vedicWeekday,
            vaarHi = VedicConstants.VAAR_NAMES_HI[vedicWeekday],
            sunrise = sunrise,
            sunset = sunset,
            nextSunrise = nextSunrise,
            tithi = tithiWindow,
            pakshaHi = pakshaHi,
            nakshatra = nakWindow,
            yoga = yogaWindow,
            karana = karanaWindow,
            moonRashiIndex = moonRashiIdx,
            moonRashiHi = VedicConstants.RASHI_NAMES_HI[moonRashiIdx - 1],
            sunRashiIndex = sunRashiIdx,
            sunRashiHi = VedicConstants.RASHI_NAMES_HI[sunRashiIdx - 1],
            masaPurnimantaHi = masaPurnimantaHi,
            masaAmantaHi = masaAmantaHi,
            isAdhikaMasa = isAdhika,
            vikramSamvat = vikramSamvat,
            rituHi = rituHi,
            ayanaHi = ayanaHi,
            dayChoghadiya = dayChoghadiya,
            nightChoghadiya = nightChoghadiya,
            rahukaal = rahukaal,
            yamaganda = yamaganda,
            gulika = gulika,
            abhijit = abhijit,
            abhijitNoteHi = abhijitNote,
            dishaShool = VedicConstants.DISHA_SHOOL[vedicWeekday],
            bhadraIntervals = bhadraIntervals,
            panchak = panchak
        )
    }

    private fun choghadiyaTone(name: String): TrafficLightStatus = when (name) {
        "अमृत", "शुभ", "लाभ" -> TrafficLightStatus.SHUBH
        "चर" -> TrafficLightStatus.MADHYAM
        else -> TrafficLightStatus.SAVDHANI
    }

    /**
     * Evaluates the Live Traffic-Light Hero Card at `now`, respecting Sunrise-to-Sunrise Vedic day
     * and auto-overriding to SAVDHANI if Rahukaal or Vara Vela overlaps the current Choghadiya.
     */
    fun evaluateLiveMuhurat(now: ZonedDateTime, city: CityLocation): LiveMuhuratStatus {
        val today = now.toLocalDate()
        val todayPanchang = calculatePanchang(today, city)
        val activePanchang = if (now.isBefore(todayPanchang.sunrise)) {
            calculatePanchang(today.minusDays(1), city)
        } else {
            todayPanchang
        }
        val allSlots = activePanchang.dayChoghadiya + activePanchang.nightChoghadiya
        val current = allSlots.firstOrNull { !now.isBefore(it.startTime) && now.isBefore(it.endTime) }
            ?: allSlots.last()

        val inRahukaal = !now.isBefore(activePanchang.rahukaal.startTime) &&
            now.isBefore(activePanchang.rahukaal.endTime)
        val inVaraVela = current.isDay && current.isVaraVela

        val effectiveTone = when {
            inRahukaal || inVaraVela -> TrafficLightStatus.SAVDHANI
            else -> current.tone
        }

        val headline = when {
            inRahukaal -> "सावधानी — अभी राहुकाल चल रहा है"
            inVaraVela -> "सावधानी — वार वेला (${current.nameHi} चौघड़िया)"
            effectiveTone == TrafficLightStatus.SHUBH -> "शुभ समय — ${current.nameHi} चौघड़िया"
            effectiveTone == TrafficLightStatus.MADHYAM -> "सामान्य समय — ${current.nameHi} चौघड़िया"
            else -> "सावधानी — ${current.nameHi} चौघड़िया"
        }

        val subline = when {
            inRahukaal -> "नए शुभ कार्य व यात्रा प्रारंभ करने से बचें; नियमित कार्य व नाम जप कर सकते हैं।"
            inVaraVela -> "वार वेला के कारण नया मांगलिक कार्य टालना उचित है।"
            effectiveTone == TrafficLightStatus.SHUBH -> "नए कार्य, लेन-देन और यात्रा प्रारंभ करने के लिए अनुकूल समय।"
            effectiveTone == TrafficLightStatus.MADHYAM -> "चल कार्यों और यात्रा के लिए उपयुक्त सामान्य समय।"
            else -> "महत्वपूर्ण नया कार्य अगले शुभ चौघड़िया तक टालें।"
        }

        val remainingMin = Duration.between(now, current.endTime).toMinutes().coerceAtLeast(1)
        val nextShubh = allSlots.firstOrNull {
            it.startTime.isAfter(now) && it.tone == TrafficLightStatus.SHUBH && !it.isVaraVela
        }

        return LiveMuhuratStatus(
            status = effectiveTone,
            headlineHi = headline,
            sublineHi = subline,
            currentChoghadiya = current,
            remainingMinutes = remainingMin,
            overriddenByRahukaal = inRahukaal,
            overriddenByVaraVela = inVaraVela,
            nextShubhSlot = nextShubh
        )
    }

    /** Detects Amanta lunar month index (0=Chaitra..11=Phalguna) and Adhika Masa. */
    private fun computeLunarMasa(jd: Double): Pair<Int, Boolean> {
        val tAngle = tithiAngle(jd)
        // Approximate previous and next New Moon (Amavasya = 0 deg)
        val daysSinceNm = tAngle / 12.19075
        val approxPrevNm = jd - daysSinceNm
        val prevNmJd = findCrossingAfter(approxPrevNm - 1.0, 0.0, 2.5, ::tithiAngle)
        val nextNmJd = findCrossingAfter(prevNmJd + 28.0, 0.0, 3.0, ::tithiAngle)

        val sunAtPrev = floor(Ephemeris.planetSiderealLongitude(PlanetId.SUN, prevNmJd) / 30.0).toInt()
        val sunAtNext = floor(Ephemeris.planetSiderealLongitude(PlanetId.SUN, nextNmJd) / 30.0).toInt()
        val isAdhika = (sunAtPrev == sunAtNext)
        // Chaitra = Sun in Meena (11) at New Moon -> (sunAtPrev + 1) % 12
        val masaIdx = (sunAtPrev + 1) % 12
        return masaIdx to isAdhika
    }

    /**
     * Computes all Vishti (Bhadra) Karana intervals overlapping [srJd, nextSrJd],
     * splitting into 2 BhadraIntervals if Moon crosses a 30-deg Rashi boundary mid-Vishti.
     */
    private fun computeBhadraForVedicDay(
        srJd: Double,
        nextSrJd: Double,
        zone: java.time.ZoneId
    ): List<BhadraInterval> {
        // Vishti occurs at 0-based half-tithi indices: 7, 14, 21, 28, 35, 42, 49, 56
        val vishtiIndices = setOf(7, 14, 21, 28, 35, 42, 49, 56)
        val result = mutableListOf<BhadraInterval>()

        val startAngle = tithiAngle(srJd)
        val endAngle = tithiAngle(nextSrJd)
        val startIdx = floor(startAngle / 6.0).toInt()
        val candidateIndices = (0..4).map { (startIdx + it) % 60 }.filter { it in vishtiIndices }

        for (idx in candidateIndices) {
            val startDeg = Ephemeris.norm360(idx * 6.0)
            val endDeg = Ephemeris.norm360((idx + 1) * 6.0)
            val vStartJd = if (floor(startAngle / 6.0).toInt() == idx) {
                // Already inside Vishti at sunrise; search backwards
                findCrossingAfter(srJd - 0.6, startDeg, 0.7, ::tithiAngle)
            } else {
                findCrossingAfter(srJd, startDeg, 1.1, ::tithiAngle)
            }
            val vEndJd = findCrossingAfter(vStartJd, endDeg, 0.7, ::tithiAngle)
            if (vEndJd < srJd || vStartJd > nextSrJd) continue

            val durationDays = (vEndJd - vStartJd).coerceAtLeast(0.01)
            // Bhadra Punchh (last 3/20 to 1/5) & Mukh (last 1/5 to end)
            val punchhStart = Ephemeris.jdToZoned(vStartJd + durationDays * 0.65, zone)
            val punchhEnd = Ephemeris.jdToZoned(vStartJd + durationDays * 0.78, zone)
            val mukhStart = Ephemeris.jdToZoned(vStartJd + durationDays * 0.78, zone)
            val mukhEnd = Ephemeris.jdToZoned(vEndJd, zone)

            val rashiStart = floor(Ephemeris.planetSiderealLongitude(PlanetId.MOON, vStartJd) / 30.0).toInt() + 1
            val rashiEnd = floor(Ephemeris.planetSiderealLongitude(PlanetId.MOON, vEndJd) / 30.0).toInt() + 1

            if (rashiStart == rashiEnd) {
                result += BhadraInterval(
                    startTime = Ephemeris.jdToZoned(vStartJd, zone),
                    endTime = Ephemeris.jdToZoned(vEndJd, zone),
                    loka = bhadraLokaForRashi(rashiStart),
                    moonRashiIndex = rashiStart,
                    moonRashiHi = VedicConstants.RASHI_NAMES_HI[rashiStart - 1],
                    mukhStart = mukhStart,
                    mukhEnd = mukhEnd,
                    punchhStart = punchhStart,
                    punchhEnd = punchhEnd
                )
            } else {
                // Mid-Vishti Rashi boundary split
                val boundaryDeg = Ephemeris.norm360(rashiStart * 30.0)
                val splitJd = findCrossingAfter(vStartJd, boundaryDeg, durationDays + 0.05) { jd ->
                    Ephemeris.planetSiderealLongitude(PlanetId.MOON, jd)
                }
                result += BhadraInterval(
                    startTime = Ephemeris.jdToZoned(vStartJd, zone),
                    endTime = Ephemeris.jdToZoned(splitJd, zone),
                    loka = bhadraLokaForRashi(rashiStart),
                    moonRashiIndex = rashiStart,
                    moonRashiHi = VedicConstants.RASHI_NAMES_HI[rashiStart - 1],
                    mukhStart = mukhStart,
                    mukhEnd = mukhEnd,
                    punchhStart = punchhStart,
                    punchhEnd = punchhEnd
                )
                result += BhadraInterval(
                    startTime = Ephemeris.jdToZoned(splitJd, zone),
                    endTime = Ephemeris.jdToZoned(vEndJd, zone),
                    loka = bhadraLokaForRashi(rashiEnd),
                    moonRashiIndex = rashiEnd,
                    moonRashiHi = VedicConstants.RASHI_NAMES_HI[rashiEnd - 1],
                    mukhStart = mukhStart,
                    mukhEnd = mukhEnd,
                    punchhStart = punchhStart,
                    punchhEnd = punchhEnd
                )
            }
        }
        return result
    }

    private fun bhadraLokaForRashi(rashi1To12: Int): BhadraLoka = when (rashi1To12) {
        in VedicConstants.BHADRA_PRITHVI_RASHIS -> BhadraLoka.PRITHVI
        in VedicConstants.BHADRA_SWARGA_RASHIS -> BhadraLoka.SWARGA
        else -> BhadraLoka.PATALA
    }

    /** Panchak: Moon sidereal longitude between 300 deg (Dhanishtha 3rd pada) and 360 deg (Revati end). */
    private fun computePanchak(srJd: Double, city: CityLocation): PanchakInfo {
        val moonAtSr = Ephemeris.planetSiderealLongitude(PlanetId.MOON, srJd)
        val moonAtNext = Ephemeris.planetSiderealLongitude(PlanetId.MOON, srJd + 1.0)
        val active = (moonAtSr >= 300.0) || (moonAtNext >= 300.0 && moonAtSr < 300.0)
        if (!active) return PanchakInfo(isActive = false, typeHi = "", startTime = null, endTime = null)

        val startSearch = if (moonAtSr >= 300.0) srJd - 5.5 else srJd
        val startJd = findCrossingAfter(startSearch, 300.0, 6.0) { jd ->
            Ephemeris.planetSiderealLongitude(PlanetId.MOON, jd)
        }
        val endJd = findCrossingAfter(startJd + 3.5, 0.0, 3.0) { jd ->
            Ephemeris.planetSiderealLongitude(PlanetId.MOON, jd)
        }
        val startZdt = Ephemeris.jdToZoned(startJd, city.zoneId)
        val endZdt = Ephemeris.jdToZoned(endJd, city.zoneId)
        val (srOnStartDay, _) = Ephemeris.calculateSunriseSunset(startZdt.toLocalDate(), city)
        val vedicStartDate = if (startZdt.isBefore(srOnStartDay)) startZdt.toLocalDate().minusDays(1) else startZdt.toLocalDate()
        val startWeekday = toVedicWeekday(vedicStartDate)

        return PanchakInfo(
            isActive = true,
            typeHi = VedicConstants.PANCHAK_BY_START_WEEKDAY[startWeekday],
            startTime = startZdt,
            endTime = endZdt
        )
    }
}
