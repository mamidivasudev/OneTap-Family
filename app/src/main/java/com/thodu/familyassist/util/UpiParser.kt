package com.thodu.familyassist.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Pure Kotlin helpers (no Android classes) so they can be unit-tested on the JVM.
 */
object UpiParser {

    data class Parsed(
        val vpa: String,
        val name: String,
        val amount: String?,
        val note: String,
    )

    private val VPA = Regex("^[A-Za-z0-9._\\-]{2,256}@[A-Za-z][A-Za-z0-9.\\-]{1,63}$")

    /** Returns null if [raw] is not a usable UPI payment QR (upi://pay?pa=...). */
    fun parse(raw: String): Parsed? {
        val params = queryParams(raw) ?: return null
        val vpa = params.firstOrNull { it.first == "pa" }?.second?.trim().orEmpty()
        if (!VPA.matches(vpa)) return null
        val name = params.firstOrNull { it.first == "pn" }?.second?.trim().orEmpty()
        val note = params.firstOrNull { it.first == "tn" }?.second?.trim().orEmpty()
        val amountRaw = params.firstOrNull { it.first == "am" }?.second?.trim().orEmpty()
        val amount = if (AmountInput.isValid(amountRaw)) AmountInput.normalize(amountRaw) else null
        return Parsed(vpa = vpa, name = name, amount = amount, note = note)
    }

    /** Splits "upi://pay?a=b&c=d" into decoded (lower-case key, value) pairs; null if not a upi pay link. */
    fun queryParams(raw: String): List<Pair<String, String>>? {
        val text = raw.trim()
        if (!text.startsWith("upi://pay", ignoreCase = true)) return null
        val query = text.substringAfter('?', "")
        if (query.isEmpty()) return null
        return query.split('&')
            .filter { it.isNotEmpty() }
            .map { part ->
                val key = part.substringBefore('=')
                val value = part.substringAfter('=', "")
                decode(key).lowercase() to decode(value)
            }
    }

    /**
     * Builds the UPI link the helper pays with. Keeps every parameter of the shop's original QR
     * (merchant code, transaction ref, ...) and only sets the amount and currency.
     */
    fun buildPayUri(rawUri: String, vpa: String, name: String, amount: String, note: String): String {
        val original = queryParams(rawUri)
        val base: List<Pair<String, String>> =
            if (original != null && original.any { it.first == "pa" }) {
                original.filter { it.first != "am" && it.first != "cu" }
            } else {
                val list = mutableListOf("pa" to vpa)
                if (name.isNotBlank()) list.add("pn" to name)
                if (note.isNotBlank()) list.add("tn" to note)
                list
            }
        val all = base + ("am" to amount) + ("cu" to "INR")
        return "upi://pay?" + all.joinToString("&") { (k, v) -> "$k=${encode(v)}" }
    }

    private fun decode(s: String): String =
        try {
            URLDecoder.decode(s, "UTF-8")
        } catch (e: Exception) {
            s
        }

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}

/** Keypad logic for the big amount screen. */
object AmountInput {
    const val MAX = 100000.0

    private val PARTIAL = Regex("^\\d{1,6}(\\.\\d{0,2})?$")
    private val FULL = Regex("^\\d{1,6}(\\.\\d{1,2})?$")

    fun apply(current: String, key: String): String = when (key) {
        "⌫" -> current.dropLast(1)
        "." -> when {
            current.isEmpty() -> "0."
            current.contains('.') -> current
            else -> "$current."
        }
        else -> {
            val next = if (current == "0") key else current + key
            if (PARTIAL.matches(next)) next else current
        }
    }

    fun isValid(s: String): Boolean {
        if (!FULL.matches(s)) return false
        val value = s.toDoubleOrNull() ?: return false
        return value > 0.0 && value <= MAX
    }

    /** Normalises keypad input ("350", "350.", "350.5") or returns null when it is not a payable amount. */
    fun normalizeOrNull(s: String): String? {
        val t = s.trimEnd('.')
        return if (isValid(t)) normalize(t) else null
    }

    /** "350" -> "350.00", "350.5" -> "350.50" */
    fun normalize(s: String): String = BigDecimal(s).setScale(2, RoundingMode.HALF_UP).toPlainString()
}
