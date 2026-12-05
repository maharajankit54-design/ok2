package com.vedicpanchang.core.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.vedicpanchang.core.astrology.CityLocation
import com.vedicpanchang.core.astrology.EkadashiTradition
import com.vedicpanchang.core.astrology.LunarMonthSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore by preferencesDataStore(name = "vedic_user_prefs")

data class UserPrefs(
    val selectedCity: CityLocation = CityLocation(),
    val fontScale: Float = 1.0f,
    val lunarMonthSystem: LunarMonthSystem = LunarMonthSystem.PURNIMANTA,
    val ekadashiTradition: EkadashiTradition = EkadashiTradition.SMARTA,
    val amoledNightJap: Boolean = false,
    val autoBrahmamuhurtaAmoled: Boolean = true,
    val volumeKeyCounting: Boolean = true,
    val volumeDownUndo: Boolean = false,
    val dpdpConsentAccepted: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val CITY_ID = intPreferencesKey("city_id")
        val CITY_NAME_EN = stringPreferencesKey("city_name_en")
        val CITY_NAME_HI = stringPreferencesKey("city_name_hi")
        val CITY_STATE_HI = stringPreferencesKey("city_state_hi")
        val CITY_LAT = doublePreferencesKey("city_lat")
        val CITY_LON = doublePreferencesKey("city_lon")
        val CITY_TZ = stringPreferencesKey("city_tz")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val LUNAR_SYSTEM = stringPreferencesKey("lunar_system")
        val EKADASHI_TRADITION = stringPreferencesKey("ekadashi_tradition")
        val AMOLED_NIGHT = booleanPreferencesKey("amoled_night")
        val AUTO_BRAHMAMUHURTA = booleanPreferencesKey("auto_brahmamuhurta")
        val VOLUME_COUNT = booleanPreferencesKey("volume_count")
        val VOLUME_DOWN_UNDO = booleanPreferencesKey("volume_down_undo")
        val DPDP_CONSENT = booleanPreferencesKey("dpdp_consent")
    }

    val prefsFlow: Flow<UserPrefs> = context.userPrefsDataStore.data.map { p ->
        UserPrefs(
            selectedCity = CityLocation(
                id = p[Keys.CITY_ID] ?: 1,
                nameEn = p[Keys.CITY_NAME_EN] ?: "Guna",
                nameHi = p[Keys.CITY_NAME_HI] ?: "गुना",
                stateHi = p[Keys.CITY_STATE_HI] ?: "मध्य प्रदेश",
                latitude = p[Keys.CITY_LAT] ?: 24.6464,
                longitude = p[Keys.CITY_LON] ?: 77.3113,
                timezoneId = p[Keys.CITY_TZ] ?: "Asia/Kolkata"
            ),
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            lunarMonthSystem = runCatching {
                LunarMonthSystem.valueOf(p[Keys.LUNAR_SYSTEM] ?: LunarMonthSystem.PURNIMANTA.name)
            }.getOrDefault(LunarMonthSystem.PURNIMANTA),
            ekadashiTradition = runCatching {
                EkadashiTradition.valueOf(p[Keys.EKADASHI_TRADITION] ?: EkadashiTradition.SMARTA.name)
            }.getOrDefault(EkadashiTradition.SMARTA),
            amoledNightJap = p[Keys.AMOLED_NIGHT] ?: false,
            autoBrahmamuhurtaAmoled = p[Keys.AUTO_BRAHMAMUHURTA] ?: true,
            volumeKeyCounting = p[Keys.VOLUME_COUNT] ?: true,
            volumeDownUndo = p[Keys.VOLUME_DOWN_UNDO] ?: false,
            dpdpConsentAccepted = p[Keys.DPDP_CONSENT] ?: true
        )
    }

    suspend fun setCity(city: CityLocation) {
        context.userPrefsDataStore.edit { p ->
            p[Keys.CITY_ID] = city.id
            p[Keys.CITY_NAME_EN] = city.nameEn
            p[Keys.CITY_NAME_HI] = city.nameHi
            p[Keys.CITY_STATE_HI] = city.stateHi
            p[Keys.CITY_LAT] = city.latitude
            p[Keys.CITY_LON] = city.longitude
            p[Keys.CITY_TZ] = city.timezoneId
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.userPrefsDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(1.0f, 1.4f) }
    }

    suspend fun setLunarMonthSystem(system: LunarMonthSystem) {
        context.userPrefsDataStore.edit { it[Keys.LUNAR_SYSTEM] = system.name }
    }

    suspend fun setEkadashiTradition(tradition: EkadashiTradition) {
        context.userPrefsDataStore.edit { it[Keys.EKADASHI_TRADITION] = tradition.name }
    }

    suspend fun setAmoledNightJap(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AMOLED_NIGHT] = enabled }
    }

    suspend fun setVolumeKeyCounting(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.VOLUME_COUNT] = enabled }
    }

    suspend fun resetAllPreferences() {
        context.userPrefsDataStore.edit { it.clear() }
    }
}
