package dev.nextdroider.oldestbrawl.protocol

import org.junit.jupiter.api.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PacketCodecTest {
    @Test fun roundTripPacket() {
        val packet = Packet(0x1234, byteArrayOf(1, 2, 3, 4), 0x0102)
        val decoded = PacketCodec.read(PacketCodec.encode(packet).inputStream())!!
        assertEquals(packet, decoded)
    }

    @Test fun rc4MatchesKnownVector() {
        val cipher = Rc4Stream("Key".toByteArray())
        val encrypted = cipher.transform("Plaintext".toByteArray())
        assertContentEquals(
            byteArrayOf(0xbb.toByte(), 0xf3.toByte(), 0x16, 0xe8.toByte(), 0xd9.toByte(), 0x40, 0xaf.toByte(), 0x0a, 0xd3.toByte()),
            encrypted
        )
    }

    @Test fun legacyServerKeyStreamDiscardIsSymmetric() {
        val key = "fhsd6f86f67rt8fw78fw789we78r9789wer6renonce".toByteArray()
        val tx = Rc4Stream(key)
        val rx = Rc4Stream(key)
        tx.transform(key)
        rx.transform(key)
        val payload = byteArrayOf(9, 8, 7, 6, 5)
        assertContentEquals(payload, rx.transform(tx.transform(payload)))
    }
}
