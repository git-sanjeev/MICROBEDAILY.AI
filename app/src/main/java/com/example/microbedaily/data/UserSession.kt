package com.example.microbedaily.data

import android.content.Context
import android.content.SharedPreferences

data class User(
    val name: String,
    val mobileNumber: String,
    val password: String,
    val isGuest: Boolean = false
)

object UserSession {
    private const val PREF_NAME = "MicrobeDailyUserPrefs"
    private const val KEY_MOBILES = "registered_mobiles"
    private const val KEY_ACTIVE_MOBILE = "active_mobile"
    private const val KEY_LAST_MOBILE = "last_mobile"
    private const val GUEST_MOBILE = "__guest__"

    private var sharedPreferences: SharedPreferences? = null

    var currentUser: User? = null
        private set

    fun init(context: Context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            restoreActiveSession()
        }
    }

    fun isLoggedIn(): Boolean = currentUser != null

    fun getLastMobileNumber(): String {
        return sharedPreferences?.getString(KEY_LAST_MOBILE, "") ?: ""
    }

    fun normalizeMobile(input: String): String {
        return input.trim().replace(Regex("[\\s\\-()]"), "")
    }

    fun isValidMobile(input: String): Boolean {
        val clean = normalizeMobile(input)
        val digitsOnly = clean.removePrefix("+")
        return digitsOnly.length in 7..15 && digitsOnly.all { it.isDigit() }
    }

    private fun restoreActiveSession() {
        val prefs = sharedPreferences ?: return
        val activeMobile = prefs.getString(KEY_ACTIVE_MOBILE, null) ?: return
        if (activeMobile == GUEST_MOBILE) {
            currentUser = User(name = "Guest Explorer", mobileNumber = "", password = "", isGuest = true)
            return
        }
        val mobiles = prefs.getStringSet(KEY_MOBILES, emptySet()) ?: emptySet()
        if (mobiles.contains(activeMobile)) {
            val name = prefs.getString("name_$activeMobile", "") ?: ""
            val password = prefs.getString("password_$activeMobile", "") ?: ""
            currentUser = User(name = name, mobileNumber = activeMobile, password = password)
        }
    }

    fun register(user: User, rememberSession: Boolean = true): Boolean {
        val prefs = sharedPreferences ?: return false
        val cleanMobile = normalizeMobile(user.mobileNumber)
        val cleanName = user.name.trim()
        val mobiles = prefs.getStringSet(KEY_MOBILES, emptySet())?.toMutableSet() ?: mutableSetOf()

        if (mobiles.contains(cleanMobile)) {
            return false // Already exists
        }

        mobiles.add(cleanMobile)
        val editor = prefs.edit()
            .putStringSet(KEY_MOBILES, mobiles)
            .putString("name_$cleanMobile", cleanName)
            .putString("password_$cleanMobile", user.password)
            .putString(KEY_LAST_MOBILE, cleanMobile)

        if (rememberSession) {
            editor.putString(KEY_ACTIVE_MOBILE, cleanMobile)
        }
        editor.apply()

        currentUser = User(name = cleanName, mobileNumber = cleanMobile, password = user.password)
        return true
    }

    fun login(mobileNumber: String, password: String, rememberMe: Boolean = true): Boolean {
        val prefs = sharedPreferences ?: return false
        val cleanMobile = normalizeMobile(mobileNumber)
        val mobiles = prefs.getStringSet(KEY_MOBILES, emptySet()) ?: emptySet()

        if (mobiles.contains(cleanMobile)) {
            val storedPassword = prefs.getString("password_$cleanMobile", null)
            if (storedPassword == password) {
                val name = prefs.getString("name_$cleanMobile", "") ?: ""
                currentUser = User(name = name, mobileNumber = cleanMobile, password = password)
                val editor = prefs.edit().putString(KEY_LAST_MOBILE, cleanMobile)
                if (rememberMe) {
                    editor.putString(KEY_ACTIVE_MOBILE, cleanMobile)
                } else {
                    editor.remove(KEY_ACTIVE_MOBILE)
                }
                editor.apply()
                return true
            }
        }
        return false
    }

    fun loginAsGuest(rememberMe: Boolean = true) {
        currentUser = User(name = "Guest Explorer", mobileNumber = "", password = "", isGuest = true)
        val prefs = sharedPreferences ?: return
        if (rememberMe) {
            prefs.edit().putString(KEY_ACTIVE_MOBILE, GUEST_MOBILE).apply()
        }
    }

    fun logout() {
        currentUser = null
        sharedPreferences?.edit()?.remove(KEY_ACTIVE_MOBILE)?.apply()
    }
}
