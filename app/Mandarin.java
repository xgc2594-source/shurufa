package app.suixin.mist;
import com.k2fsa.sherpa.onnx.*;
import java.io.*;

/** Thread confined. Only audio buffers, never microphone recordings on disk. */
final class Mandarin implements AutoCloseable {
 final OnlineRecognizer model;
 OnlineStream stream;
 final StringBuilder preceding=new StringBuilder();
 boolean punctuation; int rate;
 Mandarin(File folder){
  OnlineModelConfig acoustic=OnlineModelConfig.builder()
   .setZipformer2Ctc(OnlineZipformer2CtcModelConfig.builder().setModel(new File(folder,"model.int8.onnx").getAbsolutePath()).build())
   .setTokens(new File(folder,"tokens.txt").getAbsolutePath()).setDebug(false).setNumThreads(2).setProvider("cpu").build();
  model=new OnlineRecognizer(OnlineRecognizerConfig.builder().setOnlineModelConfig(acoustic).setEnableEndpoint(true).build());
 }
 void begin(boolean punct){
  reset();rate=0;punctuation=punct;stream=model.createStream();if(stream.getPtr()==0)throw new IllegalStateException("stream");
 }
 static String clean(String t){return t.replace(" ","").replace("\uFFFD","").trim();}
 String decode(){
  while(model.isReady(stream))model.decode(stream);
  return clean(model.getResult(stream).getText());
 }
 static String mark(String text){
  if(text.isEmpty()||"。，！？；：、.!?".indexOf(text.charAt(text.length()-1))>=0)return "";
  return text.endsWith("吗")||text.endsWith("怎么样")||text.endsWith("行不行")?"？":"。";
 }
 String join(String partial){return preceding.length()==0?partial:preceding.toString()+(!partial.isEmpty()&&punctuation?"，":"")+partial;}
 String push(float[] input,int rate){
  if(rate<=0||(this.rate!=0&&rate!=this.rate))throw new IllegalArgumentException("rate changed");this.rate=rate;
  stream.acceptWaveform(input,rate);String t=decode();String now=join(t);
  if(model.isEndpoint(stream)){
   if(!t.isEmpty()){preceding.setLength(0);preceding.append(now);}
   model.reset(stream);
  }return now;
 }
 String finish(){
  if(rate==0){reset();return "";}
  stream.acceptWaveform(new float[rate*4/5],rate);stream.inputFinished();
  String text=join(decode());reset();return punctuation?text+mark(text):text;
 }
 void reset(){if(stream!=null){stream.release();stream=null;}preceding.setLength(0);}
 public void close(){reset();model.release();}
}
