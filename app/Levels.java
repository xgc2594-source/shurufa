package app.suixin.mist;
import java.nio.*;
final class Levels {
 static float clamp(double x){return Double.isNaN(x)?0:(float)Math.max(0,Math.min(1,x));}
 static float pcm(double db){return clamp((db+50)/40);}
 static float system(float db){return db< -4?pcm(db):clamp((db+2)/12);}
 static byte[] wav(short[] pcm,int n){
  if(n<=0||n>pcm.length||n>16000*90)throw new IllegalArgumentException();
  ByteBuffer b=ByteBuffer.allocate(44+2*n).order(ByteOrder.LITTLE_ENDIAN);
  b.putInt(0x46464952).putInt(36+2*n).putInt(0x45564157).putInt(0x20746d66).putInt(16);
  b.putShort((short)1).putShort((short)1).putInt(16000).putInt(32000).putShort((short)2).putShort((short)16);
  b.putInt(0x61746164).putInt(n*2);b.asShortBuffer().put(pcm,0,n);return b.array();
 }
}
