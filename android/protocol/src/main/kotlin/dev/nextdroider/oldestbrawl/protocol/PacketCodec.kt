package dev.nextdroider.oldestbrawl.protocol
import java.io.*
object PacketCodec {
 const val HEADER_SIZE=7; const val MAX_PAYLOAD_SIZE=0xFFFFFF
 fun encode(p:Packet):ByteArray { val o=ByteArray(HEADER_SIZE+p.payload.size); o[0]=(p.messageId ushr 8).toByte();o[1]=p.messageId.toByte();o[2]=(p.payload.size ushr 16).toByte();o[3]=(p.payload.size ushr 8).toByte();o[4]=p.payload.size.toByte();o[5]=(p.version ushr 8).toByte();o[6]=p.version.toByte();p.payload.copyInto(o,HEADER_SIZE);return o }
 fun read(i:InputStream):Packet? { val first=i.read();if(first<0)return null;val h=ByteArray(7);h[0]=first.toByte();readFully(i,h,1,6);val id=((h[0].toInt() and 255) shl 8) or (h[1].toInt() and 255);val n=((h[2].toInt() and 255) shl 16) or ((h[3].toInt() and 255) shl 8) or (h[4].toInt() and 255);val v=((h[5].toInt() and 255) shl 8) or (h[6].toInt() and 255);val b=ByteArray(n);readFully(i,b,0,n);return Packet(id,b,v) }
 fun write(o:OutputStream,p:Packet){o.write(encode(p));o.flush()}
 private fun readFully(i:InputStream,b:ByteArray,off:Int,len:Int){var p=off;while(p<off+len){val n=i.read(b,p,off+len-p);if(n<0)throw EOFException("Truncated packet");if(n>0)p+=n}}
}