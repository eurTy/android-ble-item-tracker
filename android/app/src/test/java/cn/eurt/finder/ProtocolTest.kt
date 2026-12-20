package cn.eurt.finder

import java.util.Properties
import org.junit.Assert.*
import org.junit.Test

class ProtocolTest {
    private val v=Properties().apply {
        ProtocolTest::class.java.getResourceAsStream("/r02-vectors.properties")!!.use { load(it) }
    }
    private fun raw(k: String)=v.getProperty(k).chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private val card=Wire.parse(v.getProperty("card"))!!
    private val owner=Wire.key(raw("owner"))
    @Test fun validSharedFrames() {
        for (name in listOf("bind","status","ring","stop","blocked","button")) {
            val n=raw(name+".nonce")
            val cmd=raw(name+".cmd")
            assertArrayEquals(cmd,Wire.request(if(name=="bind") card.key else owner,card.id,n,cmd[1].toInt(),cmd.copyOfRange(2,10)))
            val res=Wire.verify(owner,card.id,n,cmd,raw(name+".ack"))!!
            assertEquals(3000,res.mv)
            assertEquals(if(name=="ring") 10 else 0,res.seconds)
            assertEquals(if(name=="blocked") 1 else 0,res.result)
            assertEquals(if(name=="button") 1 else 0,res.button)
        }
    }
    @Test fun ownerAndIdentity() {
        assertArrayEquals(raw("owner"),Wire.derive(card,raw("bind.nonce"),raw("bind.cmd")).encoded)
        assertTrue(Wire.matches(raw("adv"),card.id,owner))
        assertFalse(Wire.matches(raw("adv"),"10203041",owner))
        assertFalse(Wire.matches(raw("adv"),card.id,card.key))
        assertFalse(Wire.matches(raw("adv"),card.id,null))
        assertTrue(Wire.matches(byteArrayOf(0x10)+Wire.idBytes(card.id)+ByteArray(5),card.id,null))
        assertFalse(Wire.matches(null,card.id,null))
    }
    @Test fun rejectsBadCards() {
        for (bad in listOf("",v.getProperty("card")+"=", "R02:10203040:"+"A".repeat(43),"https://example.com"))
            assertNull(Wire.parse(bad))
    }
    @Test fun wrongReplyCannotChangeUi() {
        val cmd=raw("ring.cmd")
        val reply=raw("ring.ack")
        val nonce=raw("ring.nonce")
        for(i in reply.indices) {
            val bad=reply.clone()
            bad[i]=(bad[i].toInt() xor 1).toByte()
            assertNull(Wire.verify(owner,card.id,nonce,cmd,bad))
        }
        assertNull(Wire.verify(owner,card.id,raw("status.nonce"),cmd,reply))
        assertNull(Wire.verify(owner,card.id,nonce,raw("stop.cmd"),reply))
        assertNull(Wire.verify(owner,card.id,nonce,cmd,reply.copyOf(19)))
    }
    @Test fun signalResistsSingleSpike() {
        val s=Strength()
        s.push(127)
        assertNull(s.filtered)
        repeat(5){s.push(-69)}
        s.push(-44)
        assertEquals(2,s.level)
        repeat(4){s.push(-57)}
        assertEquals(3,s.level)
        repeat(5){s.push(-63)}
        assertEquals(3,s.level)
        repeat(5){s.push(-85)}
        assertEquals(1,s.level)
    }
}
