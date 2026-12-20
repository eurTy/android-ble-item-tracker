package cn.eurt.finder

import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/** Lab protocol v1. Byte offsets and test vectors are shared with firmware/r02. */
object Wire {
    val service: UUID = uuid(0)
    val challenge: UUID = uuid(1)
    val command: UUID = uuid(2)
    val response: UUID = uuid(3)
    private fun uuid(index: Int) = UUID.fromString("b384510$index-3fd1-47a3-bf13-f42073c4a011")
    const val BIND = 1
    const val STATUS = 2
    const val RING = 3
    const val STOP = 4

    class Card(val id: String, val key: SecretKey)
    class Reply(val op: Int, val result: Int, val power: Int, val seconds: Int,
                val button: Int, val mv: Int, val end: Int)

    fun parse(input: String): Card? = runCatching {
        val match = Regex("R02:([A-Fa-f0-9]{8}):([A-Za-z0-9_-]{43})").matchEntire(input.trim())
            ?: return null
        val raw = Base64.getUrlDecoder().decode(match.groupValues[2])
        if (raw.size != 32 || raw.all { it.toInt() == 0 } ||
            Base64.getUrlEncoder().withoutPadding().encodeToString(raw) != match.groupValues[2]) return null
        Card(match.groupValues[1].uppercase(), key(raw))
    }.getOrNull()

    fun key(raw: ByteArray) = SecretKeySpec(raw, "HmacSHA256")
    fun idBytes(id: String): ByteArray {
        require(id.length == 8)
        return ByteArray(4) { id.substring(2*it, 2*it+2).toInt(16).toByte() }
    }

    private fun sign(k: SecretKey, domain: String, id: String, vararg fields: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(k)
        mac.update(domain.toByteArray(Charsets.US_ASCII))
        mac.update(idBytes(id))
        fields.forEach { mac.update(it) }
        return mac.doFinal()
    }

    fun matches(data: ByteArray?, id: String, owner: SecretKey?): Boolean {
        if (data == null || data.size != 10) return false
        val salt = data.copyOfRange(1,5)
        return if (owner == null) data[0] == 0x10.toByte() && idBytes(id).contentEquals(salt)
        else data[0] == 0x11.toByte() &&
            MessageDigest.isEqual(sign(owner,"R02B",id,salt).copyOf(5), data.copyOfRange(5,10))
    }

    fun request(k: SecretKey, id: String, nonce: ByteArray, op: Int, phone: ByteArray): ByteArray {
        require(nonce.size == 16 && phone.size == 8 && op in BIND..STOP)
        val header = byteArrayOf(1, op.toByte()) + phone
        return header + sign(k,"R02C",id,nonce,header).copyOf(10)
    }

    fun derive(card: Card, nonce: ByteArray, request: ByteArray): SecretKey {
        require(nonce.size == 16 && request.size == 20 && request[1].toInt() == BIND)
        return key(sign(card.key,"R02K",card.id,nonce,request.copyOf(10)))
    }

    fun verify(k: SecretKey, id: String, nonce: ByteArray, request: ByteArray, body: ByteArray): Reply? {
        if (nonce.size != 16 || request.size != 20 || body.size != 20 ||
            body[0].toInt() != 1 || body[1] != request[1] || body[9].toInt() != 0) return null
        val expected = sign(k,"R02A",id,nonce,request.copyOf(10),body.copyOf(10)).copyOf(10)
        if (!MessageDigest.isEqual(expected,body.copyOfRange(10,20))) return null
        fun u(i: Int) = body[i].toInt() and 255
        if (u(1) !in BIND..STOP || u(2) !in 0..3 || u(3) !in 0..3 || u(4) > 10 || u(8) > 4) return null
        return Reply(u(1),u(2),u(3),u(4),u(5),u(6)+256*u(7),u(8))
    }
}

class Strength {
    var filtered: Int? = null
        private set
    var level = 0
        private set
    private val samples = ArrayDeque<Int>()
    fun push(dbm: Int) {
        if (dbm !in -120..-1) return
        samples.addLast(dbm)
        if (samples.size > 5) samples.removeFirst()
        val m = samples.sorted()[samples.size/2]
        filtered = m
        level = when {
            m >= -60 || (level == 3 && m >= -64) -> 3
            m >= -76 || (level >= 2 && m >= -80) -> 2
            else -> 1
        }
    }
}
