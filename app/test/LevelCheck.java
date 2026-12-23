package app.suixin.mist;
import java.io.*;import java.nio.*;
public class LevelCheck {
 public static void main(String[] args)throws Exception{
  if(Levels.pcm(-90)!=0||Levels.pcm(-30)!=.5f||Levels.pcm(0)!=1||Levels.system(-2)!=0||Levels.system(10)!=1)throw new AssertionError();
  short[] pcm=new short[16000];for(int i=0;i<pcm.length;i++)pcm[i]=(short)(12000*Math.sin(2*Math.PI*440*i/16000));
  ByteBuffer b=ByteBuffer.wrap(Levels.wav(pcm,pcm.length)).order(ByteOrder.LITTLE_ENDIAN);
  if(b.capacity()!=32044||b.getInt(4)!=32036||b.getInt(24)!=16000||b.getInt(40)!=32000||b.getShort(22)!=1||b.getShort(34)!=16)throw new AssertionError();
  for(int i=0;i<pcm.length;i++)if(b.getShort(44+2*i)!=pcm[i])throw new AssertionError();
  System.out.println("PASS level boundaries and 16 kHz WAV header and PCM round trip");
 }
}
