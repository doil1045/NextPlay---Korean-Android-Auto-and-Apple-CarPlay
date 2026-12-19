package com.andrerinas.openheadunit.utils

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local profile registry. Each profile owns its paired-phone Bluetooth addresses;
 * the built-in Guest profile is always present and cannot be removed.
 */
class NextPlayProfiles(context: Context) {
    data class Profile(
        val id: String,
        val name: String,
        val icon: String,
        val devices: List<String>,
        val guest: Boolean = false,
        val lastUsedDevice: String? = null,
    )

    private val prefs = context.applicationContext.getSharedPreferences("nextplay_profiles", Context.MODE_PRIVATE)

    @Synchronized
    fun all(): List<Profile> {
        val raw = prefs.getString(KEY_PROFILES, null)
        val profiles = mutableListOf<Profile>()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val devices = item.optJSONArray("devices") ?: JSONArray()
                    profiles += Profile(
                        id = item.getString("id"),
                        name = item.optString("name", "Profile"),
                        icon = item.optString("icon", "👤"),
                        devices = (0 until devices.length()).mapNotNull { devices.optString(it).takeIf(String::isNotBlank) }.distinct(),
                        guest = item.optBoolean("guest", false),
                        lastUsedDevice = item.optString("lastUsedDevice").takeIf(String::isNotBlank),
                    )
                }
            }
        }
        if (profiles.none { it.id == GUEST_ID }) {
            profiles.add(0, Profile(GUEST_ID, "게스트", "👤", emptyList(), guest = true))
            save(profiles)
        }
        return profiles
    }

    fun selectedId(): String = prefs.getString(KEY_SELECTED, GUEST_ID) ?: GUEST_ID

    @Synchronized
    fun select(id: String) {
        require(all().any { it.id == id })
        prefs.edit().putString(KEY_SELECTED, id).apply()
    }

    @Synchronized
    fun create(name: String, icon: String): Profile {
        val cleanName = name.trim().take(24)
        require(cleanName.isNotEmpty())
        val profile = Profile(UUID.randomUUID().toString(), cleanName, icon.ifBlank { "👤" }.take(4), emptyList())
        save(all() + profile)
        return profile
    }

    @Synchronized
    fun rename(id: String, name: String, icon: String) {
        require(id != GUEST_ID)
        val cleanName = name.trim().take(24)
        require(cleanName.isNotEmpty())
        save(all().map { if (it.id == id) it.copy(name = cleanName, icon = icon.ifBlank { it.icon }.take(4)) else it })
    }

    @Synchronized
    fun delete(id: String) {
        require(id != GUEST_ID)
        val remaining = all().filterNot { it.id == id }
        save(remaining)
        if (selectedId() == id) select(GUEST_ID)
    }

    @Synchronized
    fun addDevice(id: String, address: String) {
        val normalized = address.trim().uppercase()
        require(BLUETOOTH_ADDRESS.matches(normalized))
        save(all().map { profile ->
            if (profile.id == id) profile.copy(devices = (profile.devices + normalized).distinct()) else profile
        })
    }

    @Synchronized
    fun removeDevice(id: String, address: String) {
        save(all().map { profile ->
            if (profile.id == id) profile.copy(devices = profile.devices.filterNot { it == address }) else profile
        })
    }

    @Synchronized
    fun markUsed(id: String, address: String) {
        save(all().map { profile ->
            if (profile.id == id) profile.copy(lastUsedDevice = address) else profile
        })
    }

    private fun save(profiles: List<Profile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            val devices = JSONArray()
            profile.devices.forEach(devices::put)
            array.put(JSONObject().apply {
                put("id", profile.id)
                put("name", profile.name)
                put("icon", profile.icon)
                put("guest", profile.guest)
                put("devices", devices)
                put("lastUsedDevice", profile.lastUsedDevice ?: "")
            })
        }
        prefs.edit().putString(KEY_PROFILES, array.toString()).apply()
    }

    companion object {
        const val GUEST_ID = "nextplay-guest"
        private const val KEY_PROFILES = "profiles-v1"
        private const val KEY_SELECTED = "selected-profile"
        private val BLUETOOTH_ADDRESS = Regex("^(?:[0-9A-F]{2}:){5}[0-9A-F]{2}$")
    }
}
