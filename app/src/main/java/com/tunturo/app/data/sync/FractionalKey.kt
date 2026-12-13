package com.tunturo.app.data.sync

/**
 * Les clés d'ordre des dossiers et des couches : une chaîne qu'on peut toujours glisser entre deux autres, sans
 * renuméroter les voisins. Ranger une couche entre deux autres ne réécrit donc qu'une ligne, donc un seul
 * changement à envoyer au serveur, et deux appareils qui rangent chacun de leur côté ne se marchent pas dessus.
 *
 * C'est l'algorithme de David Greenspan (« Implementing Fractional Indexing », repris par la bibliothèque
 * JavaScript fractional-indexing), en base 62. Une clé est une partie entière, dont la première lettre dit la
 * longueur (`a` : un chiffre, `b` : deux..., `Z` : un chiffre en dessous de zéro...), suivie d'une partie
 * fractionnaire sans zéro final. Les clés se comparent caractère par caractère : `String.compareTo` en Kotlin,
 * la collation binaire de SQLite (celle par défaut) en base.
 *
 * LA MÊME RÈGLE EXISTE SUR LE SERVEUR (`FractionalKey.java`) ET SUR LE SITE (`fractional-key.ts`), dans le dépôt
 * tunturo-web : les cas de test sont les mêmes.
 */
object FractionalKey {

    const val DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

    /** Au-delà, le serveur refuse une clé : elle viendrait d'un client qui insère sans fin au même endroit. */
    const val MAX_LENGTH = 255

    /** La plus petite partie entière : rien ne se range avant elle. */
    private val SMALLEST_INTEGER = "A" + "0".repeat(26)

    /** Une clé strictement entre [before] et [after] ; l'un ou l'autre nul pour un bout de la liste. */
    fun between(before: String?, after: String?): String {
        if (before != null) validate(before)
        if (after != null) validate(after)
        require(before == null || after == null || before < after) { "$before >= $after" }
        if (before == null) {
            if (after == null) return "a" + DIGITS[0]
            val integer = integerPart(after)
            val fraction = after.substring(integer.length)
            if (integer == SMALLEST_INTEGER) return integer + midpoint("", fraction)
            if (integer < after) return integer
            return decrementInteger(integer) ?: throw IllegalArgumentException("cannot decrement any more")
        }
        if (after == null) {
            val integer = integerPart(before)
            val fraction = before.substring(integer.length)
            return incrementInteger(integer) ?: (integer + midpoint(fraction, null))
        }
        val integerBefore = integerPart(before)
        val fractionBefore = before.substring(integerBefore.length)
        val integerAfter = integerPart(after)
        val fractionAfter = after.substring(integerAfter.length)
        if (integerBefore == integerAfter) return integerBefore + midpoint(fractionBefore, fractionAfter)
        val incremented = incrementInteger(integerBefore)
            ?: throw IllegalArgumentException("cannot increment any more")
        if (incremented < after) return incremented
        return integerBefore + midpoint(fractionBefore, null)
    }

    /** [count] clés croissantes, de la première de la liste vers la suivante : pour ranger une fratrie existante. */
    fun sequence(count: Int): List<String> {
        val keys = ArrayList<String>(count)
        var previous: String? = null
        repeat(count) {
            val next = between(previous, null)
            keys.add(next)
            previous = next
        }
        return keys
    }

    /** Vrai pour une clé bien formée et pas trop longue : ce que le serveur accepte d'un client. */
    fun isValid(key: String?): Boolean {
        if (key.isNullOrEmpty() || key.length > MAX_LENGTH) return false
        return try {
            validate(key)
            true
        } catch (invalid: IllegalArgumentException) {
            false
        }
    }

    private fun midpoint(before: String, after: String?): String {
        val zero = DIGITS[0]
        require(after == null || before < after) { "$before >= $after" }
        require(!(before.isNotEmpty() && before.last() == zero) && !(after != null && after.isNotEmpty() && after.last() == zero)) {
            "trailing zero"
        }
        if (after != null) {
            var common = 0
            while (common < after.length && (if (common < before.length) before[common] else zero) == after[common]) {
                common++
            }
            if (common > 0) {
                return after.substring(0, common) +
                    midpoint(if (common < before.length) before.substring(common) else "", after.substring(common))
            }
        }
        val digitBefore = if (before.isEmpty()) 0 else DIGITS.indexOf(before[0])
        val digitAfter = if (after != null) DIGITS.indexOf(after[0]) else DIGITS.length
        if (digitAfter - digitBefore > 1) {
            return DIGITS[Math.round(0.5 * (digitBefore + digitAfter)).toInt()].toString()
        }
        if (after != null && after.length > 1) return after.substring(0, 1)
        return DIGITS[digitBefore] + midpoint(if (before.isEmpty()) "" else before.substring(1), null)
    }

    private fun integerLength(head: Char): Int = when (head) {
        in 'a'..'z' -> head - 'a' + 2
        in 'A'..'Z' -> 'Z' - head + 2
        else -> throw IllegalArgumentException("invalid order key head: $head")
    }

    private fun integerPart(key: String): String {
        val length = integerLength(key[0])
        require(length <= key.length) { "invalid order key: $key" }
        return key.substring(0, length)
    }

    private fun validateInteger(integer: String) {
        require(integer.length == integerLength(integer[0])) { "invalid integer part of order key: $integer" }
    }

    private fun validate(key: String) {
        require(key.isNotEmpty()) { "empty order key" }
        require(key != SMALLEST_INTEGER) { "invalid order key: $key" }
        require(key.all { DIGITS.indexOf(it) >= 0 }) { "invalid order key: $key" }
        val integer = integerPart(key)
        val fraction = key.substring(integer.length)
        require(fraction.isEmpty() || fraction.last() != DIGITS[0]) { "invalid order key: $key" }
    }

    private fun incrementInteger(integer: String): String? {
        validateInteger(integer)
        val head = integer[0]
        val digits = integer.substring(1).toCharArray()
        var carry = true
        var index = digits.size - 1
        while (carry && index >= 0) {
            val digit = DIGITS.indexOf(digits[index]) + 1
            if (digit == DIGITS.length) {
                digits[index] = DIGITS[0]
            } else {
                digits[index] = DIGITS[digit]
                carry = false
            }
            index--
        }
        if (!carry) return head + String(digits)
        if (head == 'Z') return "a" + DIGITS[0]
        if (head == 'z') return null
        val nextHead = head + 1
        var rest = String(digits)
        rest = if (nextHead > 'a') rest + DIGITS[0] else rest.substring(0, rest.length - 1)
        return nextHead + rest
    }

    private fun decrementInteger(integer: String): String? {
        validateInteger(integer)
        val head = integer[0]
        val digits = integer.substring(1).toCharArray()
        var borrow = true
        var index = digits.size - 1
        while (borrow && index >= 0) {
            val digit = DIGITS.indexOf(digits[index]) - 1
            if (digit == -1) {
                digits[index] = DIGITS[DIGITS.length - 1]
            } else {
                digits[index] = DIGITS[digit]
                borrow = false
            }
            index--
        }
        if (!borrow) return head + String(digits)
        if (head == 'a') return "Z" + DIGITS[DIGITS.length - 1]
        if (head == 'A') return null
        val previousHead = head - 1
        var rest = String(digits)
        rest = if (previousHead < 'Z') rest + DIGITS[DIGITS.length - 1] else rest.substring(0, rest.length - 1)
        return previousHead + rest
    }
}
