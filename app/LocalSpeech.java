package app.suixin.mist;
import android.content.Context;
import android.media.*;
import android.os.*;
import java.util.concurrent.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

/** Serializes model access; capture lives only inside a visible, explicit session. */
final class LocalSpeech {
 final Context app;
 final Handler main=new Handler(Looper.getMainLooper());
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 private Mandarin decoder;
 private final Runnable retire=()->{if(!worker.isShutdown())worker.execute(this::release);};
 LocalSpeech(Context context){app=context.getApplicationContext();}
 private void release(){if(decoder!=null){decoder.close();decoder=null;}}
 void shutdown(){main.removeCallbacks(retire);if(!worker.isShutdown()){worker.execute(this::release);worker.shutdown();}}
 static String hash(File f)throws Exception{
  MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];
  try(InputStream in=new FileInputStream(f)){int n;while((n=in.read(b))>0)md.update(b,0,n);}
  StringBuilder s=new StringBuilder();for(byte x:md.digest())s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();
 }
 void prepare(File dir,String name,String sha)throws Exception{
  File dest=new File(dir,name);if(dest.isFile()&&sha.equals(hash(dest)))return;
  File tmp=File.createTempFile("unpack",null,dir);
  try{
   try(InputStream in=app.getAssets().open("mandarin/"+name);FileOutputStream out=new FileOutputStream(tmp)){
    byte[] b=new byte[65536];int n;while((n=in.read(b))>0)out.write(b,0,n);
   }
   if(!sha.equals(hash(tmp))||!tmp.renameTo(dest))throw new IOException("model integrity");
  }finally{if(tmp.exists())tmp.delete();}
 }
 private void load()throws Exception{
  if(decoder!=null)return;
  File dir=new File(app.getNoBackupFilesDir(),"zipformer-v1");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("directory");
  prepare(dir,"tokens.txt","6fed8c6c248516f38e7faa19404b57413e8ce259f1cbc1fa4aebc86eac32fdfd");
  prepare(dir,"model.int8.onnx","68c9c943840f7d9cf3e8a4970ba50f404feb5277f611fa82b7e72267786fa84a");
  decoder=new Mandarin(dir);
 }
 final class Session {
  final Voice owner;final boolean punct,autoStop;
  volatile boolean canceled,finish;
  final Cloud cloud;
  Session(Voice o,boolean p,boolean a){owner=o;punct=p;autoStop=a;cloud=o.mode==3?new Cloud():null;}
  void start(){main.removeCallbacks(retire);if(!worker.isShutdown())worker.execute(this::run);}
  void cancel(){canceled=true;if(cloud!=null)cloud.cancel();}
  void signal(Runnable task){main.post(()->{if(!canceled&&owner.session==this)task.run();});}
  void run(){
   AudioRecord mic=null;
   try{
    if(canceled)return;if(cloud==null)load();if(canceled)return;
    if(finish){signal(()->owner.done(""));return;}
    if(cloud==null)decoder.begin(punct);
    int rate=16000,channel=AudioFormat.CHANNEL_IN_MONO,fmt=AudioFormat.ENCODING_PCM_16BIT;
    int min=AudioRecord.getMinBufferSize(rate,channel,fmt);if(min<=0)throw new IllegalStateException("format");
    mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,rate,channel,fmt,Math.max(32000,min*2));
    if(mic.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("mic");
    if(canceled)return;mic.startRecording();
    if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException("busy");
    signal(()->owner.partial("请说普通话…",true));
    short[] data=new short[960],record=cloud==null?null:new short[rate*90];float[] chunk=new float[data.length];String last="";int samples=0,quiet=0,heard=0;
    while(!canceled&&!finish&&samples<rate*90){
     int n=mic.read(data,0,Math.min(data.length,rate*90-samples),AudioRecord.READ_BLOCKING);
     if(n<0)throw new IllegalStateException("read");if(n==0){SystemClock.sleep(15);continue;}
     if(canceled)break;
     double sum=0;for(int i=0;i<n;i++){chunk[i]=data[i]/32768f;sum+=chunk[i]*chunk[i];}
     double db=10*Math.log10(sum/n+1.e-10);samples+=n;
     float meter=Levels.pcm(db);signal(()->owner.level(meter));
     if(record!=null){System.arraycopy(data,0,record,samples-n,n);if(db> -43)heard+=n;if(samples>=rate*12&&heard==0)break;continue;}
     String now=decoder.push(n==chunk.length?chunk:Arrays.copyOf(chunk,n),rate);
     if(!now.equals(last)){
      last=now;quiet=0;if(!now.isEmpty())signal(()->owner.partial(now,false));
     }else if(db< -43)quiet+=n;else quiet=0;
     if(autoStop&&!last.isEmpty()&&quiet>rate*2)break;
     if(last.isEmpty()&&samples>rate*12)break;
    }
    mic.stop();mic.release();mic=null;
    if(!canceled&&cloud!=null){
     if(samples<3200||heard==0){signal(()->owner.problem("没有检测到清晰声音，未上传"));return;}
     signal(owner::transcribing);
     try{String text=cloud.send(Levels.wav(record,samples),owner.ime.personal.settings);signal(()->owner.done(text));}
     catch(Cloud.Failure e){signal(()->owner.problem(e.getMessage()));}
     catch(Exception e){signal(()->owner.problem("云端连接失败，可切换内置离线"));}
    }else if(!canceled){String text=decoder.finish();signal(()->owner.done(text));}
   }catch(SecurityException e){signal(()->owner.problem("请在系统设置中允许随心使用麦克风"));}
    catch(LinkageError|IOException e){signal(()->owner.problem("离线引擎加载失败，检查可用空间或切换系统语音"));}
    catch(Exception e){signal(()->owner.problem("请检查麦克风是否被占用，或切换系统语音"));}
   finally{
    if(mic!=null){try{mic.stop();}catch(RuntimeException ignored){}mic.release();}if(decoder!=null)decoder.reset();
    main.post(()->{if(!worker.isShutdown()&&owner.session==null){main.removeCallbacks(retire);main.postDelayed(retire,45000);}});
   }
  }
 }
}
