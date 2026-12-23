package app.suixin.mist;
import android.os.*;import android.speech.*;import android.content.*;
import java.util.*;

final class Voice {
 final Mist ime;final Handler main=new Handler(Looper.getMainLooper());
 final LocalSpeech local;
 LocalSpeech.Session session;SpeechRecognizer listening;
 String preview="",result="",prefix="",backup="";boolean ending,ready;
 int mode;long lastLevel,lastSound;String draft="";boolean speech;
 final Runnable timeout=this::expired;
 void expired(){if(!recording())return;if(!draft.isEmpty()){done(draft);ime.msg("已保留中间结果，请核对");}else problem(ending?"转写超时，请重试":"语音服务未响应，可切换内置离线");}
 void limit(long ms){main.removeCallbacks(timeout);main.postDelayed(timeout,ms);}
 final Runnable status=new Runnable(){public void run(){if(!recording()||ending)return;hint();main.postDelayed(this,220);}};
 void hint(){if(ime.panel==null||ime.panel.hint==null)return;
  long now=SystemClock.uptimeMillis();String s=ending?"已停止收音 · 等待文字":!ready?"正在启动麦克风…":now-lastSound<650?"收到声音 · 点此结束":now-lastLevel<950?"正在聆听 · 点此结束":session!=null?"等待声音 · 点此结束":speech?"已检测到说话 · 点此结束":"系统未回传音量 · 点此结束";
  if(!s.contentEquals(ime.panel.hint.getText()))ime.panel.hint.setText(s);
 }
 void level(float value){if(ending||!recording())return;
  if(!ready)partial("请说普通话…",true);
  lastLevel=SystemClock.uptimeMillis();if(value>.16f)lastSound=lastLevel;
  if(ime.panel!=null&&ime.panel.wave!=null)ime.panel.wave.input(value);
 }
 Voice(Mist ime){this.ime=ime;local=new LocalSpeech(ime);}
 boolean recording(){return session!=null||listening!=null;}
 boolean open(){return recording()||!result.isEmpty();}
 void clear(){
  main.removeCallbacks(timeout);main.removeCallbacks(status);draft="";lastLevel=lastSound=0;speech=false;LocalSpeech.Session job=session;session=null;if(job!=null)job.cancel();
  SpeechRecognizer old=listening;listening=null;
  preview="";result="";prefix="";backup="";ending=ready=false;if(old!=null)old.destroy();
 }
 void cancel(){String saved=backup;clear();result=saved;ime.draw();}
 void problem(String why){cancel();ime.msg(why);}
 void partial(String text,boolean prompt){if(ending&&prompt)return;
  if(!ready&&!ending){ready=true;limit(session==null?60000:96000);main.post(status);}
  if(prompt&&!draft.isEmpty())return;
  if(!prompt){draft=text;speech=true;}
  preview=prompt?text:prefix+text;if(ime.panel!=null)ime.panel.showText(preview);hint();
 }
 void done(String text){
  if(text==null||text.trim().isEmpty()){problem("没听清，请再试一次");return;}
  String s=prefix+text.trim();clear();result=s;ime.draw();
 }
 void transcribing(){if(ending||!recording())return;ending=true;main.removeCallbacks(status);limit(mode==3?27000:8000);
  if(draft.isEmpty())preview=mode==3?"正在提交至 DeepSeek 转写…":"正在等待识别结果…";
  if(ime.panel!=null&&ime.panel.wave!=null)ime.panel.wave.rest();ime.refresh();hint();
 }
 void stop(){if(!recording()||ending)return;
  if(!ready){cancel();return;}transcribing();
  if(session!=null)session.finish=true;else listening.stopListening();
 }
 void edit(String mark){
  if(recording()||result.isEmpty())return;
  if(mark.isEmpty())result=result.substring(0,result.offsetByCodePoints(result.length(),-1));
  else {if("。！？；，、,.!?".indexOf(result.charAt(result.length()-1))>=0)result=result.substring(0,result.length()-1);result+=mark;}
  if(result.isEmpty())ime.draw();else ime.refresh();
 }
 void start(){if(!open())start(false);}
 void start(boolean more){
  if(recording()||ime.closed||ime.secret||ime.personal.sensitive)return;
  if(!ime.py.isEmpty()){ime.msg("请先完成拼音选词");return;}
  if(ime.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0){ime.msg("请打开随心输入法，点「允许使用麦克风」");return;}
  backup=result;prefix=more?result:"";result="";ready=false;ending=false;ime.boundary();
  mode=Cloud.mode(ime.personal.settings);
  if(mode==0||mode==3){
   session=local.new Session(this,ime.personal.settings.getBoolean("voicePunct",true),ime.personal.settings.getBoolean("voiceAuto",false));
   preview=mode==3?"启动麦克风…":"加载离线模型…";ime.draw();limit(12000);session.start();return;
  }
  try{
   boolean available=Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(ime);
   boolean allow=mode==2;
   if(!allow&&!available){problem("缺少系统端侧服务，请在随心设置切回内置离线识别");return;}
   if(allow&&!SpeechRecognizer.isRecognitionAvailable(ime)){problem("请先配置系统语音识别服务");return;}
   final SpeechRecognizer live=allow?SpeechRecognizer.createSpeechRecognizer(ime):SpeechRecognizer.createOnDeviceSpeechRecognizer(ime);
   listening=live;preview="准备中…";ime.draw();
   live.setRecognitionListener(new RecognitionListener(){
    public void onReadyForSpeech(Bundle b){if(live==listening)partial("请说普通话…",true);}
    public void onBeginningOfSpeech(){if(live==listening&&!ending){speech=true;partial("已检测到说话…",true);}}
    public void onRmsChanged(float r){if(live==listening)level(Levels.system(r));}
    public void onBufferReceived(byte[] b){}
    public void onEndOfSpeech(){if(live==listening)transcribing();}
    public void onEvent(int n,Bundle b){}
    String first(Bundle b){ArrayList<String> a=b==null?null:b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);return a==null||a.isEmpty()||a.get(0)==null?"":a.get(0).trim();}
    public void onPartialResults(Bundle b){if(live!=listening)return;String t=first(b);if(!t.isEmpty())partial(t,false);}
    public void onError(int n){if(live!=listening)return;if(!draft.isEmpty()){expired();return;}problem(n==7||n==6?"没听清，请重试":"系统语音错误 "+n+"，可切换内置离线");}
    public void onResults(Bundle b){if(live==listening)done(first(b));}
   });
   Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"zh-CN");i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
   i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,!allow);i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);
   limit(8000);live.startListening(i);
  }catch(RuntimeException e){problem("语音服务启动失败，请检查系统设置");}
 }
}
