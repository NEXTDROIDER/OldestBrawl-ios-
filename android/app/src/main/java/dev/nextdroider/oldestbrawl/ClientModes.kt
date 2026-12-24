package dev.nextdroider.oldestbrawl

import android.content.Context
import dev.nextdroider.oldestbrawl.protocol.Packet
import dev.nextdroider.oldestbrawl.protocol.PacketClient
import java.io.Closeable

/**
 * Local mode deliberately has no dependency on the network layer.
 * The native game runtime can be attached here without changing the launcher.
 */
internal class OfflineGameClient(private val context: Context) {
    val resourcesInstalled: Boolean
        get() = ResourceCatalog.isInstalled(context)

    fun resources(): List<GameResource> = ResourceCatalog.scan(context)

    fun resourceDirectory(): String = context.filesDir.resolve("game").absolutePath
}

/**
 * Online transport wrapper. Changing the selected host/port closes the previous
 * socket and opens a fresh TCP/RC4 session using the same listener.
 */
internal class OnlineGameClient : Closeable {
    private var packetClient: PacketClient? = null
    private var listener: PacketClient.Listener? = null
    private var selectedHost: String? = null
    private var selectedPort: Int? = null
    private var active = false

    @Synchronized
    fun connect(host: String, port: Int, listener: PacketClient.Listener) {
        require(host.isNotBlank()) { "IP/hostname is empty" }
        require(port in 1..65535) { "Port must be between 1 and 65535" }
        closeSocket()
        this.listener = listener
        selectedHost = host.trim()
        selectedPort = port
        active = true
        openSocket()
    }

    @Synchronized
    fun updateEndpoint(host: String, port: Int) {
        val normalizedHost = host.trim()
        require(normalizedHost.isNotEmpty()) { "IP/hostname is empty" }
        require(port in 1..65535) { "Port must be between 1 and 65535" }
        if (normalizedHost == selectedHost && port == selectedPort) return
        val shouldReconnect = active
        selectedHost = normalizedHost
        selectedPort = port
        if (shouldReconnect) {
            closeSocket()
            openSocket()
        }
    }

    fun send(packet: Packet) {
        val current = synchronized(this) { packetClient }
            ?: error("Online client is not connected")
        current.send(packet)
    }

    val isConnected: Boolean
        get() = synchronized(this) { packetClient?.isConnected == true }

    @Synchronized
    private fun openSocket() {
        val host = selectedHost ?: return
        val port = selectedPort ?: return
        val callback = listener ?: return
        val client = PacketClient()
        packetClient = client
        client.connect(host, port, callback)
    }

    @Synchronized
    private fun closeSocket() {
        packetClient?.close()
        packetClient = null
    }

    @Synchronized
    override fun close() {
        active = false
        closeSocket()
    }
}
