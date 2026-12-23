package dev.nextdroider.oldestbrawl.protocol
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
class ByteStreamWriter {
 private val out=ByteArrayOutputStream()
 fun writeU8(v:Int){require(v in 0..255);out.write(v)}
 fun writeBoolean(v:Boolean)=writeU8(if(v)1 else 0)
 fun writeU16(v:Int){require(v in 0..65535);writeU8(v ushr 8);writeU8(v)}
 fun writeU32(v:Long){require(v in 0..0xFFFFFFFFL);writeU8((v ushr 24).toInt());writeU8((v ushr 16).toInt());writeU8((v ushr 8).toInt());writeU8(v.toInt())}
 fun writeInt32(v:Int)=writeU32(v.toLong() and 0xFFFFFFFFL)
 fun writeVarInt(input:Int){var v=input;while(v and 127.inv()!=0){writeU8((v and 127) or 128);v=v ushr 7};writeU8(v)}
 fun writeString(v:String?){if(v==null){writeU32(0xFFFFFFFFL);return};val b=v.toByteArray(StandardCharsets.UTF_8);writeU32(b.size.toLong());out.write(b)}
 fun writeBytes(v:ByteArray){out.write(v)}
 fun toByteArray()=out.toByteArray()
}