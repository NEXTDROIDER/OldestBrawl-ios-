package dev.nextdroider.oldestbrawl.protocol
import java.nio.charset.StandardCharsets
class ByteStreamReader(private val data:ByteArray) {
 var position=0;private set
 val remaining get()=data.size-position
 fun readBytes(n:Int):ByteArray {require(n>=0&&n<=remaining);return data.copyOfRange(position,position+n).also{position+=n}}
 fun readU8()=readBytes(1)[0].toInt() and 255
 fun readBoolean()=when(val v=readU8()){0->false;1->true;else->error("Invalid boolean: $v")}
 fun readU16()=(readU8() shl 8) or readU8()
 fun readU32()=(readU8().toLong() shl 24) or (readU8().toLong() shl 16) or (readU8().toLong() shl 8) or readU8().toLong()
 fun readInt32()=readU32().toInt()
 fun readVarInt():Int {var r=0;var s=0;repeat(5){val b=readU8();r=r or ((b and 127) shl s);if(b and 128==0)return r;s+=7};error("VarInt too long")}
 fun readString(maxBytes:Int=1 shl 20):String? {val n=readU32();if(n==0xFFFFFFFFL)return null;require(n<=maxBytes.toLong());return String(readBytes(n.toInt()),StandardCharsets.UTF_8)}
}