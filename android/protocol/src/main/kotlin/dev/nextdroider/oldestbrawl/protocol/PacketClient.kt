package dev.nextdroider.oldestbrawl.protocol
import java.io.Closeable
import java.net.*
import java.util.concurrent.atomic.AtomicBoolean
class PacketClient:Closeable {
 interface Listener {fun onConnected(){};fun onPacket(packet:Packet){};fun onDisconnected(cause:Throwable?){}}
 private val closed=AtomicBoolean(true);private val lock=Any()
 @Volatile private var socket:Socket?=null
 @Volatile private var output:java.io.OutputStream?=null
 @Synchronized fun connect(host:String,port:Int,listener:Listener,timeoutMs:Int=10000){require(port in 1..65535);check(closed.get());closed.set(false);Thread({var failure:Throwable?=null;try{val s=Socket();socket=s;s.tcpNoDelay=true;s.connect(InetSocketAddress(host,port),timeoutMs);output=s.getOutputStream();listener.onConnected();val input=s.getInputStream();while(!closed.get()){val p=PacketCodec.read(input)?:break;listener.onPacket(p)}}catch(t:Throwable){if(!closed.get())failure=t}finally{closed.set(true);try{socket?.close()}catch(_:Exception){};socket=null;output=null;listener.onDisconnected(failure)}},"oldestbrawl-network").apply{isDaemon=true;start()}}
 fun send(p:Packet){check(!closed.get());synchronized(lock){PacketCodec.write(output?:error("Socket not ready"),p)}}
 val isConnected get()=!closed.get()&&socket?.isConnected==true&&socket?.isClosed==false
 @Synchronized override fun close(){if(closed.compareAndSet(false,true))try{socket?.close()}catch(_:Exception){}}
}