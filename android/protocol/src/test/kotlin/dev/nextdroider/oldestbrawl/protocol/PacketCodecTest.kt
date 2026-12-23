package dev.nextdroider.oldestbrawl.protocol

import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PacketCodecTest {
    @Test fun roundTripPacket() {
        val p = Packet(0x1234, byteArrayOf(1,2,3,4), 0x0102)
        val decoded = PacketCodec.read(PacketCodec.encode(p).inputStream())!!
        assertEquals(p, decoded)
    }

    @Test fun rc4MatchesKnownVector() {
        val rc4 = Rc4Stream("Key".toByteArray())
        val encrypted = rc4.transform("Plaintext".toByteArray())
        assertContentEquals(byteArrayOf(0xbb.toByte(),0xf3.toByte(),0x16,0xe8.toByte(),0xd9.toByte(),0x40,0xaf.toByte(),0x0a,0xd3.toByte()), encrypted)
    }

    @Test fun cipherDiscardAndPacketPayloadEncryptionAreSymmetric() {
        val key = "fhsd6f86f67rt8fw78fw789we78r9789wer6renonce".toByteArray()
        val tx = Rc4Stream(key); val rx = Rc4Stream(key)
        tx.transform(key); rx.transform(key)
        val plain = byteArrayOf(9,8,7,6,5)
        assertContentEquals(plain, rx.transform(tx.transform(plain)))
    }
}
