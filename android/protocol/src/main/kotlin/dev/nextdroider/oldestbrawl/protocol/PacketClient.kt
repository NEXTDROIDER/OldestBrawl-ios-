package dev.nextdroider.oldestbrawl.protocol

import java.io.Closeable
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class PacketClient(
    private val key: ByteArray = DEFAULT_RC4_KEY.copyOf()
) : Closeable {
    interface Listener {
        fun onConnected() {}
        fun onPacket(packet: Packet) {}
        fun onDisconnected(cause: Throwable?) {}
    }

    private val closed = AtomicBoolean(true)
    private val writeLock = Any()
    @Volatile private var socket: Socket? = null
    @Volatile private var output: java.io.OutputStream? = null
    @Volatile private var inboundCipher: Rc4Stream? = null
    @Volatile private var outboundCipher: Rc4Stream? = null

    init { require(key.isNotEmpty()) }

    @Synchronized
    fun connect(host: String, port: Int, listener: Listener, timeoutMs: Int = 10000) {
        require(host.isNotBlank())
        require(port in 1..65535)
        check(closed.get()) { "Client is already connected" }
        closed.set(false)
        Thread({
            var failure: Throwable? = null
            try {
                val s = Socket()
                socket = s
                s.tcpNoDelay = true
                s.connect(InetSocketAddress(host, port), timeoutMs)
                val input = s.getInputStream()
                output = s.getOutputStream()
                val inbound = Rc4Stream(key)
                val outbound = Rc4Stream(key)
                inbound.transform(key) // legacy server discards one key-length of keystream
                outbound.transform(key)
                inboundCipher = inbound
                outboundCipher = outbound
                listener.onConnected()
                while (!closed.get()) {
                    val packet = PacketCodec.read(input) { bytes -> inbound.transform(bytes) } ?: break
                    listener.onPacket(packet)
                }
            } catch (t: Throwable) {
                if (!closed.get()) failure = t
            } finally {
                closed.set(true)
                try { socket?.close() } catch (_: Exception) {}
                socket = null
                output = null
                inboundCipher = null
                outboundCipher = null
                listener.onDisconnected(failure)
            }
        }, "oldestbrawl-network").apply { isDaemon = true; start() }
    }

    fun send(packet: Packet) {
        check(!closed.get()) { "Socket is not connected" }
        synchronized(writeLock) {
            val stream = output ?: error("Socket not ready")
            val cipher = outboundCipher ?: error("Cipher not ready")
            PacketCodec.write(stream, packet) { bytes -> cipher.transform(bytes) }
        }
    }

    val isConnected: Boolean
        get() = !closed.get() && socket?.isConnected == true && socket?.isClosed == false

    @Synchronized
    override fun close() {
        if (closed.compareAndSet(false, true)) {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    companion object {
        // Compatibility key used by the repository's v1.1714 Rust server.
        private val DEFAULT_RC4_KEY = "fhsd6f86f67rt8fw78fw789we78r9789wer6renonce".toByteArray(Charsets.US_ASCII)
    }
}
