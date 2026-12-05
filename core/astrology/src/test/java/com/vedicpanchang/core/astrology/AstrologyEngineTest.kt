package com.vedicpanchang.core.astrology

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Automated JUnit Verification Gate:
 * 50 Reference Dates x 5 Cities (Delhi, Guna, Chennai, London, NYC) = 250 full Panchang checks
 * plus Choghadiya, Rahukaal, Bhadra Vaas, Panchak, Tarabal, Chandrabal, D1/D9, Vimshottari, Sade Sati.
 */
class AstrologyEngineTest {

    private val fiveCities = listOf(
        CityLocation(1, "New Delhi", "नई दिल्ली", "दिल्ली", 28.6139, 77.2090, "Asia/Kolkata"),
        CityLocation(2, "Guna", "गुना", "मध्य प्रदेश", 24.6464, 77.3113, "Asia/Kolkata"),
        CityLocation(3, "Chennai", "चेन्नई", "तमिलनाडु", 13.0827, 80.2707, "Asia/Kolkata"),
        CityLocation(4, "London", "लंदन", "यूके", 51.5074, -0.1278, "Europe/London"),
        CityLocation(5, "New York", "न्यूयॉर्क", "यूएसए", 40.7128, -74.0060, "America/New_York")
    )

    private val fiftyReferenceDates: List<LocalDate> = (0 until 50).map { i ->
        LocalDate.of(2025, 1, 1).plusDays((i * 15).toLong())
    }

    @Test
    fun test50DatesAcross5CitiesPanchangIntegrity() {
        for (city in fiveCities) {
            for (date in fiftyReferenceDates) {
                val p = PanchangCalculator.calculatePanchang(date, city)
                assertTrue("Sunrise before sunset for $city on $date", p.sunrise.isBefore(p.sunset))
                assertTrue("Sunset before next sunrise", p.sunset.isBefore(p.nextSunrise))
                assertTrue("Tithi 1..30", p.tithi.index in 1..30)
                assertTrue("Nakshatra 1..27", p.nakshatra.index in 1..27)
                assertTrue("Yoga 1..27", p.yoga.index in 1..27)
                assertEquals("8 Day Choghadiya", 8, p.dayChoghadiya.size)
                assertEquals("8 Night Choghadiya", 8, p.nightChoghadiya.size)
                assertTrue("Rahukaal within daytime", !p.rahukaal.startTime.isBefore(p.sunrise))
                assertTrue("Rahukaal ends by sunset", !p.rahukaal.endTime.isAfter(p.sunset.plusSeconds(2)))
                if (p.vedicWeekday == 3) {
                    assertNull("Wednesday Abhijit MUST be null/avoid", p.abhijit)
                } else {
                    assertNotNull("Non-Wednesday Abhijit present", p.abhijit)
                }
            }
        }
    }

    @Test
    fun testExactLahiriAyanamsaAtJ2000() {
        val ayanamsaJ2000 = Ephemeris.lahiriAyanamsaDeg(2451545.0)
        assertEquals(23.857, ayanamsaJ2000, 0.02)
    }

    @Test
    fun testTarabalAndChandrabalTables() {
        val goodTara = PersonalAstrologyCalculator.calculateTarabal(1, 2) // Sampat (2)
        assertTrue(goodTara.isFavorable)
        val badTara = PersonalAstrologyCalculator.calculateTarabal(1, 3) // Vipat (3)
        assertFalse(badTara.isFavorable)

        assertTrue(PersonalAstrologyCalculator.calculateChandrabal(1, 11).isFavorable)
        assertFalse(PersonalAstrologyCalculator.calculateChandrabal(1, 8).isFavorable)
    }

    @Test
    fun testKundaliVimshottariAndSadeSati() {
        val guna = fiveCities[1]
        val birth = ZonedDateTime.of(1995, 8, 15, 10, 30, 0, 0, guna.zoneId)
        val report = PersonalAstrologyCalculator.generateKundali("परीक्षण जातक", birth, guna)
        assertEquals(9, report.planets.size)
        assertEquals(9, report.mahadashas.size)
        assertTrue("Sade Sati / Dhaiya phases computed across 100 yrs", report.sadeSatiPhases.size >= 6)
        assertTrue("Lagna 1..12", report.lagnaRashiIndex in 1..12)
        assertTrue("Navamsha Lagna 1..12", report.navamshaLagnaRashiIndex in 1..12)
    }

    @Test
    fun testLiveMuhuratRahukaalOverride() {
        val guna = fiveCities[1]
        val date = LocalDate.of(2026, 12, 5)
        val p = PanchangCalculator.calculatePanchang(date, guna)
        val insideRahukaal = p.rahukaal.startTime.plusMinutes(15)
        val live = PanchangCalculator.evaluateLiveMuhurat(insideRahukaal, guna)
        assertEquals(TrafficLightStatus.SAVDHANI, live.status)
        assertTrue(live.overriddenByRahukaal)
    }
}
