package com.example.gamelimiter

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate

/** Vaqt hisobi va sozlamalar */
object Guard {
    const val LIMIT_MIN = 90                       // kunlik limit (daqiqa)
    const val LIMIT_MS = LIMIT_MIN * 60_000L
    val WARN_MIN = listOf(10, 1)                   // qolgan daqiqada ogohlantirish

    // Telefon o'zi "o'yin" deb belgilamagan bo'lsa ham bloklanadigan ilovalar
    val EXTRA_GAMES = setOf(
        "com.axlebolt.standoff2",        // Standoff 2
        "com.mobile.legends",            // Mobile Legends
        "com.tencent.ig",                // PUBG Mobile
        "com.pubg.imobile",              // BGMI
        "com.dts.freefireth",            // Free Fire
        "com.dts.freefiremax",           // Free Fire MAX
        "com.supercell.clashofclans",
        "com.supercell.clashroyale",
        "com.supercell.brawlstars",
        "com.roblox.client",
        "com.mojang.minecraftpe",        // Minecraft
        "com.kiloo.subwaysurf",
        "com.activision.callofduty.shooter",
        "com.miHoYo.GenshinImpact",
        "com.innersloth.spacemafia",     // Among Us
        "com.ea.gp.fifamobile",
    )

    private fun prefs(c: Context) = c.getSharedPreferences("guard", Context.MODE_PRIVATE)

    private fun checkDay(c: Context) {
        val today = LocalDate.now().toString()
        val p = prefs(c)
        if (p.getString("date", "") != today) {
            p.edit().putString("date", today).putLong("used", 0L).putStringSet("warned", emptySet()).apply()
        }
    }

    fun usedMs(c: Context): Long { checkDay(c); return prefs(c).getLong("used", 0L) }

    fun addMs(c: Context, ms: Long): Long {
        checkDay(c)
        val total = usedMs(c) + ms
        prefs(c).edit().putLong("used", total).apply()
        return total
    }

    /** Diagnostika: xizmat tirikligi va oxirgi ko'rilgan ilova */
    fun heartbeat(c: Context, pkg: String?, game: Boolean) {
        val e = prefs(c).edit().putLong("beat", System.currentTimeMillis())
        if (pkg != null) e.putString("dbgPkg", pkg).putBoolean("dbgGame", game)
        e.apply()
    }

    fun beatAgoSec(c: Context): Long {
        val b = prefs(c).getLong("beat", 0L)
        return if (b == 0L) -1L else (System.currentTimeMillis() - b) / 1000
    }

    fun dbgPkg(c: Context): String = prefs(c).getString("dbgPkg", "-") ?: "-"
    fun dbgGame(c: Context): Boolean = prefs(c).getBoolean("dbgGame", false)

    fun warned(c: Context, m: Int) = prefs(c).getStringSet("warned", emptySet())!!.contains(m.toString())

    fun markWarned(c: Context, m: Int) {
        val s = prefs(c).getStringSet("warned", emptySet())!!.toMutableSet()
        s.add(m.toString())
        prefs(c).edit().putStringSet("warned", s).apply()
    }
}

/** Parol (PIN) himoyasi */
object Security {
    private fun p(c: Context) = c.getSharedPreferences("security", Context.MODE_PRIVATE)

    fun hasPin(c: Context) = p(c).contains("hash")

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun hash(salt: String, pin: String): String =
        hex(MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray()))

    fun setPin(c: Context, pin: String) {
        val salt = hex(ByteArray(16).also { SecureRandom().nextBytes(it) })
        p(c).edit().putString("salt", salt).putString("hash", hash(salt, pin)).apply()
    }

    fun check(c: Context, pin: String): Boolean {
        val salt = p(c).getString("salt", null) ?: return false
        val h = p(c).getString("hash", null) ?: return false
        return hash(salt, pin) == h
    }

    /** Parol to'g'ri kiritilgach, Sozlamalarga vaqtincha ruxsat beradi */
    fun unlockFor(c: Context, ms: Long) {
        p(c).edit().putLong("until", System.currentTimeMillis() + ms).apply()
    }

    fun isUnlocked(c: Context) = System.currentTimeMillis() < p(c).getLong("until", 0L)
}
