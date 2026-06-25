package com.example

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlphaDataStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("alpha_prefs", Context.MODE_PRIVATE)

    var vaultPin: String?
        get() = prefs.getString("vault_pin", null)
        set(value) = prefs.edit().putString("vault_pin", value).apply()

    var duressEnabled: Boolean
        get() = prefs.getBoolean("duress_enabled", false)
        set(value) = prefs.edit().putBoolean("duress_enabled", value).apply()

    fun getSavedKeys(isDuress: Boolean): List<SavedKey> {
        val keyName = if (isDuress) "saved_keys_fake" else "saved_keys"
        val jsonStr = prefs.getString(keyName, "[]") ?: "[]"
        val array = JSONArray(jsonStr)
        val result = mutableListOf<SavedKey>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(SavedKey(obj.getString("nickname"), obj.getString("key"), obj.getString("date")))
        }
        return result
    }

    fun saveKey(nickname: String, key: String, isDuress: Boolean) {
        val keys = getSavedKeys(isDuress).toMutableList()
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        keys.add(SavedKey(nickname, key, date))
        val keyName = if (isDuress) "saved_keys_fake" else "saved_keys"
        val array = JSONArray()
        keys.forEach {
            val obj = JSONObject()
            obj.put("nickname", it.nickname)
            obj.put("key", it.key)
            obj.put("date", it.date)
            array.put(obj)
        }
        prefs.edit().putString(keyName, array.toString()).apply()
    }

    fun deleteKey(nickname: String, isDuress: Boolean) {
        val keys = getSavedKeys(isDuress).filter { it.nickname != nickname }
        val keyName = if (isDuress) "saved_keys_fake" else "saved_keys"
        val array = JSONArray()
        keys.forEach {
            val obj = JSONObject()
            obj.put("nickname", it.nickname)
            obj.put("key", it.key)
            obj.put("date", it.date)
            array.put(obj)
        }
        prefs.edit().putString(keyName, array.toString()).apply()
    }

    fun logAction(message: String) {
        val jsonStr = prefs.getString("audit_log", "[]") ?: "[]"
        val array = JSONArray(jsonStr)
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        array.put("[$date] $message")
        prefs.edit().putString("audit_log", array.toString()).apply()
    }

    fun getLogs(): List<String> {
        val jsonStr = prefs.getString("audit_log", "[]") ?: "[]"
        val array = JSONArray(jsonStr)
        val result = mutableListOf<String>()
        for (i in 0 until array.length()) {
            result.add(array.getString(i))
        }
        return result
    }

    fun clearLogs() {
        prefs.edit().remove("audit_log").apply()
    }

    fun wipeAll() {
        prefs.edit().clear().apply()
    }

    fun initializeFakeKeysIfNeeded() {
        if (!prefs.contains("saved_keys_fake")) {
            val array = JSONArray()
            val fakeDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val obj = JSONObject()
            obj.put("nickname", "Dummy Key")
            obj.put("key", "a1b2c3d4e5f60718")
            obj.put("date", fakeDate)
            array.put(obj)
            prefs.edit().putString("saved_keys_fake", array.toString()).apply()
        }
    }
}

data class SavedKey(val nickname: String, val key: String, val date: String)
