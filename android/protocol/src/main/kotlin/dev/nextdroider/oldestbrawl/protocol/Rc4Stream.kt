package dev.nextdroider.oldestbrawl.protocol
class Rc4Stream(key:ByteArray,dropBytes:Int=0) {
 private val s=IntArray(256);private var i=0;private var j=0
 init {require(key.isNotEmpty()&&dropBytes>=0);for(n in 0..255)s[n]=n;var k=0;for(n in 0..255){k=(k+s[n]+(key[n%key.size].toInt() and 255)) and 255;val t=s[n];s[n]=s[k];s[k]=t};repeat(dropBytes){next()}}
 @Synchronized fun transform(input:ByteArray)=ByteArray(input.size){(input[it].toInt() xor next()).toByte()}
 private fun next():Int{i=(i+1) and 255;j=(j+s[i]) and 255;val t=s[i];s[i]=s[j];s[j]=t;return s[(s[i]+s[j]) and 255]}
}