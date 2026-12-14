package com.otakam.app.basemap.offline

/** Un coffre de test : il fait ce que fait le Keystore, refuser la cle apres sa date. */
class FakeVault(private val nowMs: () -> Long) : ZoneKeyVault {
    private val keys = HashMap<String, Pair<ByteArray, Long>>()
    var wraps = 0

    override fun wrap(zoneId: String, key: ByteArray, validUntilMs: Long): ByteArray {
        wraps++
        keys[zoneId] = key.copyOf() to validUntilMs
        return "wrapped-$zoneId-$wraps".toByteArray()
    }

    override fun unwrap(zoneId: String, wrapped: ByteArray): ByteArray? {
        val (key, until) = keys[zoneId] ?: return null
        return key.takeIf { nowMs() < until }
    }

    override fun forget(zoneId: String) {
        keys.remove(zoneId)
    }
}
