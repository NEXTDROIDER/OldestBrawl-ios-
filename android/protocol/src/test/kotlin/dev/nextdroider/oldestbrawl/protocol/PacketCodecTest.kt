package dev.nextdroider.oldestbrawl.protocol
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
class PacketCodecTest {
 @Test fun packetRoundTrip(){val p=Packet(10101,byteArrayOf(1,2,3,4),7);assertEquals(p,PacketCodec.read(ByteArrayInputStream(PacketCodec.encode(p))))}
 @Test fun writerReaderRoundTrip(){val w=ByteStreamWriter();w.writeU16(0x1234);w.writeString("hello");w.writeString(null);val r=ByteStreamReader(w.toByteArray());assertEquals(0x1234,r.readU16());assertEquals("hello",r.readString());assertEquals(null,r.readString())}
 @Test fun rc4Vector(){val c=Rc4Stream("Key".toByteArray());assertContentEquals(byteArrayOf(0xBB.toByte(),0xF3.toByte(),0x16,0xE8.toByte(),0xD9.toByte(),0x40,0xAF.toByte(),0x0A,0xD3.toByte()),c.transform("Plaintext".toByteArray()))}
}