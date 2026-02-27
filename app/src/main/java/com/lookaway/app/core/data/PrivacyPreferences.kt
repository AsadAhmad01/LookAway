package com.lookaway.app.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.lookaway.app.core.domain.BlendMode
import com.lookaway.app.core.domain.PrivacyMode
import com.lookaway.app.core.domain.PrivacySettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lookaway_prefs")

/**
 * DataStore-backed repository for persisting [PrivacySettings].
 *
 * All reads are emitted as [Flow], and writes are suspend functions.
 * The store is keyed per-field to allow efficient partial updates.
 */
@Singleton
class PrivacyPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val IS_ENABLED = booleanPreferencesKey("is_enabled")
        val MODE = stringPreferencesKey("mode")
        val INTENSITY = floatPreferencesKey("intensity")
        val GAMMA = floatPreferencesKey("gamma")
        val BLUR_RADIUS = floatPreferencesKey("blur_radius")
        val BLUR_FALLOFF = floatPreferencesKey("blur_falloff")
        val MASK_DENSITY = floatPreferencesKey("mask_density")
        val MASK_BLEND_MODE = stringPreferencesKey("mask_blend_mode")
        val TEMPORAL_HZ = intPreferencesKey("temporal_hz")
        val AI_DETECTION = booleanPreferencesKey("ai_detection")
        val REACTION_DELAY = longPreferencesKey("reaction_delay")
        val GAZE_TRACKING = booleanPreferencesKey("gaze_tracking")
        val WHITELISTED_APPS = stringPreferencesKey("whitelisted_apps")
        val AUTO_ADAPT_BRIGHTNESS = booleanPreferencesKey("auto_adapt_brightness")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    val settingsFlow: Flow<PrivacySettings> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences())
            else throw exception
        }
        .map { prefs -> prefs.toSettings() }

    val isOnboardingDone: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { it[Keys.ONBOARDING_DONE] ?: false }

    suspend fun updateSettings(settings: PrivacySettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_ENABLED] = settings.isEnabled
            prefs[Keys.MODE] = settings.mode.name
            prefs[Keys.INTENSITY] = settings.intensity
            prefs[Keys.GAMMA] = settings.gamma
            prefs[Keys.BLUR_RADIUS] = settings.blurRadius
            prefs[Keys.BLUR_FALLOFF] = settings.blurFalloff
            prefs[Keys.MASK_DENSITY] = settings.maskDensity
            prefs[Keys.MASK_BLEND_MODE] = settings.maskBlendMode.name
            prefs[Keys.TEMPORAL_HZ] = settings.temporalScrambleHz
            prefs[Keys.AI_DETECTION] = settings.aiDetectionEnabled
            prefs[Keys.REACTION_DELAY] = settings.reactionDelayMs
            prefs[Keys.GAZE_TRACKING] = settings.gazeTrackingEnabled
            prefs[Keys.WHITELISTED_APPS] = Json.encodeToString(settings.whitelistedApps)
            prefs[Keys.AUTO_ADAPT_BRIGHTNESS] = settings.autoAdaptBrightness
            prefs[Keys.START_ON_BOOT] = settings.startOnBoot
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_ENABLED] = enabled }
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    private fun Preferences.toSettings(): PrivacySettings {
        val whitelistJson = this[Keys.WHITELISTED_APPS] ?: "[]"
        val whitelist = runCatching {
            Json.decodeFromString<Set<String>>(whitelistJson)
        }.getOrDefault(emptySet())

        return PrivacySettings(
            isEnabled = this[Keys.IS_ENABLED] ?: false,
            mode = this[Keys.MODE]?.let {
                runCatching { PrivacyMode.valueOf(it) }.getOrDefault(
                    PrivacyMode.CONTRAST_COLLAPSE
                )
            }
                ?: PrivacyMode.CONTRAST_COLLAPSE,
            intensity = this[Keys.INTENSITY] ?: 0.6f,
            gamma = this[Keys.GAMMA] ?: 1.8f,
            blurRadius = this[Keys.BLUR_RADIUS] ?: 12f,
            blurFalloff = this[Keys.BLUR_FALLOFF] ?: 0.4f,
            maskDensity = this[Keys.MASK_DENSITY] ?: 0.5f,
            maskBlendMode = this[Keys.MASK_BLEND_MODE]?.let {
                runCatching { BlendMode.valueOf(it) }.getOrDefault(
                    BlendMode.OVERLAY
                )
            }
                ?: BlendMode.OVERLAY,
            temporalScrambleHz = this[Keys.TEMPORAL_HZ] ?: 60,
            aiDetectionEnabled = this[Keys.AI_DETECTION] ?: false,
            reactionDelayMs = this[Keys.REACTION_DELAY] ?: 150L,
            gazeTrackingEnabled = this[Keys.GAZE_TRACKING] ?: false,
            whitelistedApps = whitelist,
            autoAdaptBrightness = this[Keys.AUTO_ADAPT_BRIGHTNESS] ?: true,
            startOnBoot = this[Keys.START_ON_BOOT] ?: false
        )
    }
}
