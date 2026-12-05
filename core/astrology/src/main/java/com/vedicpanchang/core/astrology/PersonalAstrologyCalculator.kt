package com.vedicpanchang.core.astrology

import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.floor

object PersonalAstrologyCalculator {

    private val EXALTED_RASHI = mapOf(
        PlanetId.SUN to 1, PlanetId.MOON to 2, PlanetId.MARS to 10,
        PlanetId.MERCURY to 6, PlanetId.JUPITER to 4, PlanetId.VENUS to 12,
        PlanetId.SATURN to 7, PlanetId.RAHU to 2, PlanetId.KETU to 8
    )
    private val DEBILITATED_RASHI = mapOf(
        PlanetId.SUN to 7, PlanetId.MOON to 8, PlanetId.MARS to 4,
        PlanetId.MERCURY to 12, PlanetId.JUPITER to 10, PlanetId.VENUS to 6,
        PlanetId.SATURN to 1, PlanetId.RAHU to 8, PlanetId.KETU to 2
    )
    private val OWN_RASHIS = mapOf(
        PlanetId.SUN to setOf(5),
        PlanetId.MOON to setOf(4),
        PlanetId.MARS to setOf(1, 8),
        PlanetId.MERCURY to setOf(3, 6),
        PlanetId.JUPITER to setOf(9, 12),
        PlanetId.VENUS to setOf(2, 7),
        PlanetId.SATURN to setOf(10, 11)
    )
    private val COMBUST_ORB_DEG = mapOf(
        PlanetId.MOON to 12.0, PlanetId.MARS to 17.0, PlanetId.MERCURY to 14.0,
        PlanetId.JUPITER to 11.0, PlanetId.VENUS to 10.0, PlanetId.SATURN to 15.0
    )

    fun navamshaRashi(siderealLongitude: Double): Int {
        val rashi0 = floor(siderealLongitude / 30.0).toInt().coerceIn(0, 11)
        val padaInSign = floor((siderealLongitude % 30.0) / (30.0 / 9.0)).toInt().coerceIn(0, 8)
        val startSign0 = when (rashi0 % 4) {
            0 -> 0 // Fire (Mesha, Simha, Dhanu) -> Mesha
            1 -> 9 // Earth (Vrisha, Kanya, Makara) -> Makara
            2 -> 6 // Air (Mithuna, Tula, Kumbha) -> Tula
            else -> 3 // Water (Karka, Vrishchika, Meena) -> Karka
        }
        return ((startSign0 + padaInSign) % 12) + 1
    }

    fun calculateTarabal(birthNakshatra1To27: Int, todayNakshatra1To27: Int): TarabalResult {
        val diff = ((todayNakshatra1To27 - birthNakshatra1To27 + 27) % 27) + 1
        val rem = ((diff - 1) % 9) + 1
        return TarabalResult(
            taraNumber = rem,
            taraNameHi = VedicConstants.TARA_NAMES_HI[rem - 1],
            isFavorable = rem in VedicConstants.TARABAL_GOOD_REMAINDERS
        )
    }

    fun calculateChandrabal(birthRashi1To12: Int, todayMoonRashi1To12: Int): ChandrabalResult {
        val relHouse = ((todayMoonRashi1To12 - birthRashi1To12 + 12) % 12) + 1
        return ChandrabalResult(
            relativeHouse = relHouse,
            isFavorable = relHouse in VedicConstants.CHANDRABAL_GOOD_HOUSES
        )
    }

    fun generateKundali(
        nativeName: String,
        birthDateTime: ZonedDateTime,
        city: CityLocation,
        birthTimeUnknown: Boolean = false
    ): KundaliReport {
        val jd = Ephemeris.zonedToJd(birthDateTime)
        val ayanamsa = Ephemeris.lahiriAyanamsaDeg(jd)
        val lagnaLon = Ephemeris.lagnaSiderealLongitude(jd, city.latitude, city.longitude)
        val lagnaRashi = floor(lagnaLon / 30.0).toInt().coerceIn(0, 11) + 1
        val navamshaLagna = navamshaRashi(lagnaLon)
        val sunLon = Ephemeris.planetSiderealLongitude(PlanetId.SUN, jd)
        val nakStep = 360.0 / 27.0

        val planets = PlanetId.entries.map { pid ->
            val lon = Ephemeris.planetSiderealLongitude(pid, jd)
            val rashiIdx = floor(lon / 30.0).toInt().coerceIn(0, 11) + 1
            val degInRashi = lon % 30.0
            val nakIdx = floor(lon / nakStep).toInt().coerceIn(0, 26) + 1
            val pada = floor((lon % nakStep) / (nakStep / 4.0)).toInt().coerceIn(0, 3) + 1
            val house = ((rashiIdx - lagnaRashi + 12) % 12) + 1
            val speed = Ephemeris.planetDailySpeed(pid, jd)
            val isRetro = when (pid) {
                PlanetId.SUN, PlanetId.MOON -> false
                PlanetId.RAHU, PlanetId.KETU -> true
                else -> speed < 0.0
            }
            val orb = COMBUST_ORB_DEG[pid]
            val isCombust = orb != null && abs(BrentSolver.signedAngleDiff(lon, sunLon)) <= orb
            val dignity = when {
                EXALTED_RASHI[pid] == rashiIdx -> PlanetDignity.EXALTED
                DEBILITATED_RASHI[pid] == rashiIdx -> PlanetDignity.DEBILITATED
                OWN_RASHIS[pid]?.contains(rashiIdx) == true -> PlanetDignity.OWN
                else -> PlanetDignity.NEUTRAL
            }
            PlanetPosition(
                planet = pid,
                siderealLongitude = lon,
                rashiIndex = rashiIdx,
                rashiHi = VedicConstants.RASHI_NAMES_HI[rashiIdx - 1],
                degreeInRashi = degInRashi,
                nakshatraIndex = nakIdx,
                nakshatraHi = VedicConstants.NAKSHATRA_NAMES_HI[nakIdx - 1],
                pada = pada,
                houseFromLagna = house,
                navamshaRashiIndex = navamshaRashi(lon),
                isRetrograde = isRetro,
                isCombust = isCombust,
                dignity = dignity
            )
        }

        val moonPos = planets.first { it.planet == PlanetId.MOON }
        val avakahada = buildAvakahada(lagnaRashi, moonPos)
        val birthPanchang = PanchangCalculator.calculatePanchang(birthDateTime.toLocalDate(), city)
        val mahadashas = calculateVimshottari(moonPos.siderealLongitude, birthDateTime.toLocalDate())
        val sadeSati = calculateSadeSatiAndDhaiya(moonPos.rashiIndex, birthDateTime.toLocalDate())

        return KundaliReport(
            nativeName = nativeName.ifBlank { "जातक" },
            birthDateTime = birthDateTime,
            city = city,
            birthTimeUnknown = birthTimeUnknown,
            ayanamsaDeg = ayanamsa,
            lagnaLongitude = lagnaLon,
            lagnaRashiIndex = lagnaRashi,
            lagnaRashiHi = VedicConstants.RASHI_NAMES_HI[lagnaRashi - 1],
            navamshaLagnaRashiIndex = navamshaLagna,
            planets = planets,
            avakahada = avakahada,
            birthPanchang = birthPanchang,
            mahadashas = mahadashas,
            sadeSatiPhases = sadeSati
        )
    }

    private fun buildAvakahada(lagnaRashi: Int, moon: PlanetPosition): AvakahadaChakra {
        val paya = when (moon.houseFromLagna) {
            1, 6, 11 -> "स्वर्ण"
            2, 5, 9 -> "रजत"
            3, 7, 10 -> "ताम्र"
            else -> "लौह"
        }
        val varna = when (moon.rashiIndex) {
            4, 8, 12 -> "ब्राह्मण"
            1, 5, 9 -> "क्षत्रिय"
            2, 6, 10 -> "वैश्य"
            else -> "शूद्र"
        }
        val gana = when (moon.nakshatraIndex) {
            1, 5, 7, 8, 13, 15, 17, 22, 27 -> "देव"
            2, 4, 6, 11, 12, 20, 21, 25, 26 -> "मनुष्य"
            else -> "राक्षस"
        }
        val nadi = when ((moon.nakshatraIndex - 1) % 3) {
            0 -> "आदि"
            1 -> "मध्य"
            else -> "अन्त्य"
        }
        val yoniList = listOf(
            "अश्व", "गज", "मेष", "सर्प", "सर्प", "श्वान", "मार्जार", "मेष", "मार्जार",
            "मूषक", "मूषक", "गौ", "महिष", "व्याघ्र", "महिष", "व्याघ्र", "मृग", "मृग",
            "श्वान", "वानर", "नकुल", "वानर", "सिंह", "अश्व", "सिंह", "गौ", "गज"
        )
        return AvakahadaChakra(
            payaHi = paya,
            varnaHi = varna,
            yoniHi = yoniList[moon.nakshatraIndex - 1],
            ganaHi = gana,
            nadiHi = nadi,
            lagnaHi = VedicConstants.RASHI_NAMES_HI[lagnaRashi - 1],
            rashiHi = moon.rashiHi,
            nakshatraPadaHi = "${moon.nakshatraHi} (चरण ${moon.pada})"
        )
    }

    /** Vimshottari Mahadasha + Antardasha using exact 365.2425 days/year. */
    fun calculateVimshottari(moonSiderealLon: Double, birthDate: LocalDate): List<MahadashaPeriod> {
        val nakStep = 360.0 / 27.0
        val nakIdx0 = floor(moonSiderealLon / nakStep).toInt().coerceIn(0, 26)
        val fractionRemaining = 1.0 - ((moonSiderealLon % nakStep) / nakStep)
        val startLordIdx = nakIdx0 % 9

        val result = mutableListOf<MahadashaPeriod>()
        var cursorDays = 0.0

        for (i in 0 until 9) {
            val idx = (startLordIdx + i) % 9
            val (lordName, fullYears) = VedicConstants.VIMSHOTTARI_ORDER[idx]
            val yearsToRun = if (i == 0) fullYears * fractionRemaining else fullYears
            val mdStart = birthDate.plusDays(cursorDays.toLong())
            val mdEnd = birthDate.plusDays((cursorDays + yearsToRun * VedicConstants.VIMSHOTTARI_YEAR_DAYS).toLong())

            // Full Antardasha breakdown scaled from Mahadasha start
            val mdFullStartDays = if (i == 0) -(fullYears * (1.0 - fractionRemaining) * VedicConstants.VIMSHOTTARI_YEAR_DAYS) else cursorDays
            var adCursor = mdFullStartDays
            val antardashas = mutableListOf<AntardashaPeriod>()
            for (j in 0 until 9) {
                val adIdx = (idx + j) % 9
                val (adLord, adYears) = VedicConstants.VIMSHOTTARI_ORDER[adIdx]
                val adDays = (fullYears * adYears / 120.0) * VedicConstants.VIMSHOTTARI_YEAR_DAYS
                val adEndDays = adCursor + adDays
                if (adEndDays > 0.0) {
                    val sDate = birthDate.plusDays(maxOf(0.0, adCursor).toLong())
                    val eDate = birthDate.plusDays(adEndDays.toLong())
                    antardashas += AntardashaPeriod(adLord, sDate, eDate)
                }
                adCursor = adEndDays
            }

            result += MahadashaPeriod(lordName, mdStart, mdEnd, antardashas)
            cursorDays += yearsToRun * VedicConstants.VIMSHOTTARI_YEAR_DAYS
        }
        return result
    }

    /**
     * Scans Saturn in 5-day steps + Brent root-finding across 100 years from birthDate
     * to capture every Sade Sati (12th, 1st, 2nd) & Dhaiya (4th, 8th) phase including
     * 3-crossing retrograde re-entries.
     */
    fun calculateSadeSatiAndDhaiya(moonRashi1To12: Int, birthDate: LocalDate): List<SadeSatiPhase> {
        val phases = mutableListOf<SadeSatiPhase>()
        val startJd = Ephemeris.zonedToJd(birthDate.atStartOfDay(java.time.ZoneOffset.UTC))
        val endJd = startJd + 100.0 * 365.25
        val stepDays = 5.0

        fun phaseLabel(saturnRashi1To12: Int): String? {
            val rel = ((saturnRashi1To12 - moonRashi1To12 + 12) % 12) + 1
            return when (rel) {
                12 -> "साढ़ेसाती — प्रथम चरण (उदय / 12वाँ)"
                1 -> "साढ़ेसाती — द्वितीय चरण (शिखर / 1ला)"
                2 -> "साढ़ेसाती — तृतीय चरण (अस्त / 2रा)"
                4 -> "शनि ढैय्या (चतुर्थ / कण्टक शनि)"
                8 -> "शनि ढैय्या (अष्टम शनि)"
                else -> null
            }
        }

        fun saturnRashi(jd: Double): Int =
            floor(Ephemeris.planetSiderealLongitude(PlanetId.SATURN, jd) / 30.0).toInt().coerceIn(0, 11) + 1

        var prevJd = startJd
        var prevRashi = saturnRashi(prevJd)
        var activeLabel = phaseLabel(prevRashi)
        var activeStartJd = prevJd
        val seenCounts = mutableMapOf<String, Int>()

        var jd = startJd + stepDays
        while (jd <= endJd) {
            val curRashi = saturnRashi(jd)
            if (curRashi != prevRashi) {
                // Refine boundary via Brent root-finding
                val boundaryDeg = if (((curRashi - prevRashi + 12) % 12) == 1) {
                    Ephemeris.norm360(prevRashi * 30.0)
                } else {
                    Ephemeris.norm360(curRashi * 30.0)
                }
                val exactJd = BrentSolver.findRoot(prevJd, jd, tol = 1e-3) { t ->
                    BrentSolver.signedAngleDiff(Ephemeris.planetSiderealLongitude(PlanetId.SATURN, t), boundaryDeg)
                }
                if (activeLabel != null) {
                    val count = (seenCounts[activeLabel] ?: 0) + 1
                    seenCounts[activeLabel] = count
                    phases += SadeSatiPhase(
                        phaseNameHi = activeLabel,
                        startDate = Ephemeris.jdToZoned(activeStartJd, java.time.ZoneOffset.UTC).toLocalDate(),
                        endDate = Ephemeris.jdToZoned(exactJd, java.time.ZoneOffset.UTC).toLocalDate(),
                        isRetrogradeReentry = count > 1 && (exactJd - activeStartJd) < 365.0
                    )
                }
                activeLabel = phaseLabel(curRashi)
                activeStartJd = exactJd
            }
            prevJd = jd
            prevRashi = curRashi
            jd += stepDays
        }
        return phases
    }

    fun calculateDailyGuidance(
        kundali: KundaliReport,
        todayPanchang: PanchangDay,
        today: LocalDate
    ): DailyPersonalGuidance {
        val moonPos = kundali.planets.first { it.planet == PlanetId.MOON }
        val tarabal = calculateTarabal(moonPos.nakshatraIndex, todayPanchang.nakshatra.index)
        val chandrabal = calculateChandrabal(moonPos.rashiIndex, todayPanchang.moonRashiIndex)

        val activeMd = kundali.mahadashas.firstOrNull { !today.isBefore(it.startDate) && !today.isAfter(it.endDate) }
        val activeAd = activeMd?.antardashas?.firstOrNull { !today.isBefore(it.startDate) && !today.isAfter(it.endDate) }
        val dashaSummary = if (activeMd != null && activeAd != null) {
            "${activeMd.lordHi} महादशा / ${activeAd.lordHi} अंतर्दशा"
        } else {
            "विंशोत्तरी दशा सक्रिय"
        }

        val guidance = when {
            tarabal.isFavorable && chandrabal.isFavorable ->
                "आज ताराबल (${tarabal.taraNameHi}) व चंद्रबल दोनों अनुकूल हैं — नए निर्णय व संवाद हेतु श्रेष्ठ दिन।"
            tarabal.isFavorable || chandrabal.isFavorable ->
                "आज मध्यम-शुभ योग है — महत्वपूर्ण कार्य शुभ चौघड़िया में शांति से पूर्ण करें।"
            else ->
                "आज धैर्य और नियमित दिनचर्या रखें; अनावश्यक जोखिम से बचें और इष्ट नाम जप बढ़ाएँ।"
        }

        val remedy = when (todayPanchang.vedicWeekday) {
            0 -> "सूर्य को तांबे के लोटे से जल अर्पित करें।"
            1 -> "शिवलिंग पर जल अर्पित करें या 'ॐ नमः शिवाय' का 11 बार जप करें।"
            2 -> "हनुमान चालीसा का पाठ करें और गुड़-चने का प्रसाद बाँटें।"
            3 -> "गणेश जी को दूर्वा अर्पित करें या गाय को हरा चारा खिलाएँ।"
            4 -> "माथे पर हल्दी या केसर का तिलक लगाएँ और बड़ों का आशीर्वाद लें।"
            5 -> "सफेद मिश्री या खीर का भोग लगाकर स्वयं ग्रहण करें।"
            else -> "पीपल के नीचे दीप जलाएँ और विनम्र वाणी का प्रयोग करें।"
        }

        return DailyPersonalGuidance(
            tarabal = tarabal,
            chandrabal = chandrabal,
            activeDashaSummaryHi = dashaSummary,
            guidanceLineHi = guidance,
            simpleRemedyHi = remedy
        )
    }

    /**
     * Calculates Ekadashi dates in a given Gregorian month with Smarta/Vaishnava distinction
     * and exact Parana window auto-skipping Hari Vasara (first 1/4 of Dwadashi).
     */
    fun calculateMonthEkadashis(
        year: Int,
        month: Int,
        city: CityLocation,
        tradition: EkadashiTradition
    ): List<EkadashiEvent> {
        val results = mutableListOf<EkadashiEvent>()
        val firstDay = LocalDate.of(year, month, 1)
        val daysInMonth = firstDay.lengthOfMonth()

        for (d in 1..daysInMonth) {
            val date = LocalDate.of(year, month, d)
            val p = PanchangCalculator.calculatePanchang(date, city)
            val tIdx = p.tithi.index // 11 = Shukla Ekadashi, 26 = Krishna Ekadashi
            val isEkadashi = (tIdx == 11 || tIdx == 26)
            if (!isEkadashi) continue

            // Vaishnava rule: avoid Dashami Viddha at Arunodaya (96 min before sunrise)
            val srJd = Ephemeris.zonedToJd(p.sunrise)
            val arunodayaJd = srJd - (96.0 / 1440.0)
            val arunodayaTithi = floor(
                Ephemeris.norm360(
                    Ephemeris.moonTropicalLongitude(arunodayaJd) - Ephemeris.sunTropicalLongitude(arunodayaJd)
                ) / 12.0
            ).toInt() + 1

            val fastingDate = if (tradition == EkadashiTradition.VAISHNAVA && (arunodayaTithi == 10 || arunodayaTithi == 25)) {
                date.plusDays(1)
            } else {
                date
            }
            if (results.any { it.date == fastingDate }) continue

            val nextDayPanchang = PanchangCalculator.calculatePanchang(fastingDate.plusDays(1), city)
            val dwadashiStart = p.tithi.endTime
            val dwadashiEnd = nextDayPanchang.tithi.endTime
            val dwadashiDurationSec = java.time.Duration.between(dwadashiStart, dwadashiEnd).seconds.coerceAtLeast(3600)
            val hariVasaraEnd = dwadashiStart.plusSeconds(dwadashiDurationSec / 4)

            val paranaStart = if (hariVasaraEnd.isAfter(nextDayPanchang.sunrise)) hariVasaraEnd else nextDayPanchang.sunrise
            val paranaCap = nextDayPanchang.sunrise.plusMinutes(150)
            val paranaEnd = if (dwadashiEnd.isBefore(paranaCap)) dwadashiEnd else paranaCap

            results += EkadashiEvent(
                date = fastingDate,
                nameHi = if (tIdx == 11) "${p.masaPurnimantaHi} शुक्ल एकादशी" else "${p.masaPurnimantaHi} कृष्ण एकादशी",
                pakshaHi = p.pakshaHi,
                tradition = tradition,
                paranaStart = paranaStart,
                paranaEnd = paranaEnd,
                hariVasaraEnd = hariVasaraEnd
            )
        }
        return results
    }

    /**
     * Converts an English birth/death date into its Hindu Masa/Paksha/Tithi and finds
     * matching English dates for the next 10 years (Adhika Masa aware).
     */
    fun findNext10YearsFamilyTithi(
        originalDate: LocalDate,
        startYear: Int,
        city: CityLocation
    ): List<FamilyTithiOccurrence> {
        val basePanchang = PanchangCalculator.calculatePanchang(originalDate, city)
        val targetMasa = basePanchang.masaPurnimantaHi.removePrefix("अधिक ")
        val targetTithiIdx = basePanchang.tithi.index
        val occurrences = mutableListOf<FamilyTithiOccurrence>()

        for (yr in startYear until startYear + 10) {
            // Search +-35 days around the original month/day
            val approx = LocalDate.of(yr, originalDate.monthValue, minOf(originalDate.dayOfMonth, 28))
            var found: FamilyTithiOccurrence? = null
            for (offset in -35..35) {
                val cand = approx.plusDays(offset.toLong())
                val p = PanchangCalculator.calculatePanchang(cand, city)
                val cleanMasa = p.masaPurnimantaHi.removePrefix("अधिक ")
                if (cleanMasa == targetMasa && p.tithi.index == targetTithiIdx && !p.isAdhikaMasa) {
                    found = FamilyTithiOccurrence(
                        year = yr,
                        englishDate = cand,
                        masaHi = p.masaPurnimantaHi,
                        pakshaHi = p.pakshaHi,
                        tithiHi = p.tithi.nameHi,
                        isAdhikaMasa = p.isAdhikaMasa
                    )
                    break
                }
            }
            if (found != null) occurrences += found
        }
        return occurrences
    }
}
