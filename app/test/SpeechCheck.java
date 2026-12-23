package app.suixin.mist;
import java.io.*;import java.nio.*;import java.nio.file.*;import java.util.*;
public class SpeechCheck {
 public static void main(String[] args)throws Exception{
  try(Mandarin m=new Mandarin(new File("assets/mandarin"))){
   for(String file:args){
    byte[] a=Files.readAllBytes(Paths.get(file));ByteBuffer src=ByteBuffer.wrap(a).order(ByteOrder.LITTLE_ENDIAN);int rate=src.getInt(24);
    int p=12;while(src.getInt(p)!=0x61746164)p+=8+src.getInt(p+4);int n=src.getInt(p+4)/2;src.position(p+8);
    m.begin(true);Set<String> partials=new LinkedHashSet<>();long start=System.nanoTime();
    while(n>0){float[] chunk=new float[Math.min(n,rate/10)];for(int i=0;i<chunk.length;i++)chunk[i]=src.getShort()/32768f;n-=chunk.length;
     String live=m.push(chunk,rate);if(!live.isEmpty())partials.add(live);
    }
    String text=m.finish();System.out.println(new File(file).getName()+" "+rate+" Hz: "+text+" / partials="+partials.size()+" / ms="+(System.nanoTime()-start)/1000000);
    if(text.isEmpty()||partials.isEmpty())throw new AssertionError("no decoded audio");
    if(file.endsWith("0.wav")&&!text.contains("研究"))throw new AssertionError("sample 0");
    if(file.endsWith("1.wav")&&!text.contains("金融动荡"))throw new AssertionError("sample 1");
    if(file.endsWith("8k.wav")&&!text.contains("根源"))throw new AssertionError("sample 8k");
   }
   m.begin(true);
   for(int i=0;i<2;i++){
    ByteBuffer src=ByteBuffer.wrap(Files.readAllBytes(Paths.get(args[i]))).order(ByteOrder.LITTLE_ENDIAN);
    int p=12;while(src.getInt(p)!=0x61746164)p+=8+src.getInt(p+4);int n=src.getInt(p+4)/2;src.position(p+8);
    while(n>0){float[] chunk=new float[Math.min(n,320)];for(int k=0;k<chunk.length;k++)chunk[k]=src.getShort()/32768f;n-=chunk.length;m.push(chunk,16000);}
    for(int k=0;k<28;k++)m.push(new float[1600],16000);
   }
   String both=m.finish();System.out.println("two speech segments: "+both);
   if(!both.contains("研究")||!both.contains("，")||!both.contains("金融动荡"))throw new AssertionError("speech continuity");
   m.begin(true);m.push(new float[800],16000);m.reset();m.begin(false);if(!m.finish().isEmpty())throw new AssertionError("cancellation");
   if(!Mandarin.mark("可以吗").equals("？")||!Mandarin.mark("好的。").isEmpty())throw new AssertionError("punctuation");
   System.out.println("cancel/reset and punctuation OK");
   m.begin(false);for(int i=0;i<40;i++)m.push(new float[1600],16000);if(!m.finish().isEmpty())throw new AssertionError("silence");System.out.println("silence OK");
  }
 }
}
