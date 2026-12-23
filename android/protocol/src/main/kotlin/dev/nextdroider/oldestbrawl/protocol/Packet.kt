package dev.nextdroider.oldestbrawl.protocol
data class Packet(val messageId:Int,val payload:ByteArray=byteArrayOf(),val version:Int=0) {
 init { require(messageId in 0..65535); require(version in 0..65535); require(payload.size<=PacketCodec.MAX_PAYLOAD_SIZE) }
 override fun equals(other:Any?)=other is Packet && messageId==other.messageId && version==other.version && payload.contentEquals(other.payload)
 override fun hashCode()=31*(31*messageId+version)+payload.contentHashCode()
}