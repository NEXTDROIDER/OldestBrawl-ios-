package dev.nextdroider.oldestbrawl.protocol

import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

object PacketCodec {
    const val HEADER_SIZE = 7
    const val MAX_PAYLOAD_SIZE = 1024 * 1024

    fun encode(packet: Packet): ByteArray {
        require(packet.payload.size <= MAX_PAYLOAD_SIZE)
        val out = ByteArray(HEADER_SIZE + packet.payload.size)
        out[0] = (packet.messageId ushr 8).toByte()
        out[1] = packet.messageId.toByte()
        out[2] = (packet.payload.size ushr 16).toByte()
        out[3] = (packet.payload.size ushr 8).toByte()
        out[4] = packet.payload.size.toByte()
        out[5] = (packet.version ushr 8).toByte()
        out[6] = packet.version.toByte()
        packet.payload.copyInto(out, HEADER_SIZE)
        return out
    }

    fun read(input: InputStream): Packet? = read(input) { it }

    fun read(input: InputStream, decrypt: (ByteArray) -> ByteArray): Packet? {
        val first = input.read()
        if (first < 0) return null
        val header = ByteArray(HEADER_SIZE)
        header[0] = first.toByte()
        readFully(input, header, 1, HEADER_SIZE - 1)
        val id = ((header[0].toInt() and 0xff) shl 8) or (header[1].toInt() and 0xff)
        val length = ((header[2].toInt() and 0xff) shl 16) or
            ((header[3].toInt() and 0xff) shl 8) or (header[4].toInt() and 0xff)
        val version = ((header[5].toInt() and 0xff) shl 8) or (header[6].toInt() and 0xff)
        require(length <= MAX_PAYLOAD_SIZE) { "Packet $id exceeds limit: $length bytes" }
        val encrypted = ByteArray(length)
        readFully(input, encrypted, 0, length)
        return Packet(id, decrypt(encrypted), version)
    }

    fun write(output: OutputStream, packet: Packet) {
        output.write(encode(packet))
        output.flush()
    }

    fun write(output: OutputStream, packet: Packet, encrypt: (ByteArray) -> ByteArray) {
        val headerAndPayload = encode(packet)
        val encrypted = encrypt(packet.payload)
        output.write(headerAndPayload, 0, HEADER_SIZE)
        output.write(encrypted)
        output.flush()
    }

    private fun readFully(input: InputStream, target: ByteArray, offset: Int, length: Int) {
        var position = offset
        val end = offset + length
        while (position < end) {
            val count = input.read(target, position, end - position)
            if (count < 0) throw EOFException("Truncated packet")
            if (count > 0) position += count
        }
    }
}
