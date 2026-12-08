package com.thodu.familyassist.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Local storage for family contacts, the active focus contact, and parent's name. */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("thodu_wa", Context.MODE_PRIVATE)

    var parentName: String
        get() = sp.getString("parentName", "").orEmpty()
        set(value) = sp.edit().putString("parentName", value.trim()).apply()

    /** Language code: "te" (default), "en", or "hi". */
    var language: String
        get() = sp.getString("language", "te").orEmpty().ifBlank { "te" }
        set(value) = sp.edit().putString("language", value).apply()

    var voiceGuidance: Boolean
        get() = sp.getBoolean("voiceGuidance", true)
        set(value) = sp.edit().putBoolean("voiceGuidance", value).apply()

    var focusId: String
        get() = sp.getString("focusId", "").orEmpty()
        set(value) = sp.edit().putString("focusId", value).apply()

    var members: List<FamilyMember>
        get() {
            val raw = sp.getString("membersJson", "").orEmpty()
            if (raw.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val name = obj.optString("name")
                        val phone = obj.optString("phone")
                        val photoPath = obj.optString("photoPath").takeIf { it.isNotBlank() }
                        if (id.isNotBlank() && name.isNotBlank() && phone.isNotBlank()) {
                            add(FamilyMember(id = id, name = name, phone = phone, photoPath = photoPath))
                        }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("phone", m.phone)
                        if (!m.photoPath.isNullOrBlank()) put("photoPath", m.photoPath)
                    }
                )
            }
            sp.edit().putString("membersJson", arr.toString()).apply()
        }

    fun focusMember(): FamilyMember? {
        val list = members
        if (list.isEmpty()) return null
        return list.firstOrNull { it.id == focusId } ?: list.first()
    }

    var homeConfig: HomeConfig
        get() = HomeConfig(
            showPay = sp.getBoolean("cfg_pay", true),
            showCab = sp.getBoolean("cfg_cab", true),
            showAskPhoto = sp.getBoolean("cfg_ask_photo", true),
            showLocation = sp.getBoolean("cfg_location", true),
            showSos = sp.getBoolean("cfg_sos", true),
            showWhatsAppCall = sp.getBoolean("cfg_wa_call", true),
            showCall = sp.getBoolean("cfg_call", true),
            showBackupCall = sp.getBoolean("cfg_backup_call", true),
        )
        set(value) {
            sp.edit()
                .putBoolean("cfg_pay", value.showPay)
                .putBoolean("cfg_cab", value.showCab)
                .putBoolean("cfg_ask_photo", value.showAskPhoto)
                .putBoolean("cfg_location", value.showLocation)
                .putBoolean("cfg_sos", value.showSos)
                .putBoolean("cfg_wa_call", value.showWhatsAppCall)
                .putBoolean("cfg_call", value.showCall)
                .putBoolean("cfg_backup_call", value.showBackupCall)
                .apply()
        }

    var savedDestinations: List<String>
        get() {
            val raw = sp.getString("savedDestinationsJson", "").orEmpty()
            if (raw.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        set(value) {
            val arr = JSONArray()
            value.distinct().take(12).forEach { arr.put(it) }
            sp.edit().putString("savedDestinationsJson", arr.toString()).apply()
        }

    var presetLocations: Map<String, String>
        get() {
            val raw = sp.getString("presetLocationsJson", "").orEmpty()
            if (raw.isBlank()) return emptyMap()
            return try {
                val obj = JSONObject(raw)
                buildMap {
                    obj.keys().forEach { k ->
                        val v = obj.optString(k).trim()
                        if (v.isNotBlank()) put(k, v)
                    }
                }
            } catch (_: Exception) {
                emptyMap()
            }
        }
        set(value) {
            val obj = JSONObject()
            value.forEach { (k, v) ->
                if (v.isNotBlank()) obj.put(k, v.trim())
            }
            sp.edit().putString("presetLocationsJson", obj.toString()).apply()
        }
}
