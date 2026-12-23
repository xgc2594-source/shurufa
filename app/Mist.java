package app.suixin.mist;
import android.content.res.Configuration;
import android.inputmethodservice.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.os.*;
import java.util.*;
import java.io.*;

public class Mist extends InputMethodService {
 final Clips clips=new Clips();
 Personal personal;Voice voice;Panel panel;Engine engine;English english;
 String py="",prevEn="";final ArrayList<Touch.Hit> samples=new ArrayList<>();
 boolean en,num,secret,noSuggest,needSpace,closed,failed,enFailed;
 int caps;long lastShift;
 Engine.Option first;int page;
 List<Engine.Option> options=Collections.emptyList();
 int selStart=-1,selEnd=-1;
 Reselect pending;
 final Handler ui=new Handler(Looper.getMainLooper());
 final Runnable expiry=()->{if(pending!=null){settle();if(!closed)refresh();}};
 boolean enCompose(){return en&&!num&&!secret&&!noSuggest&&personal!=null&&personal.settings.getBoolean("enPredict",true);}
 void settle(){
  ui.removeCallbacks(expiry);Reselect old=pending;pending=null;
  if(old!=null)personal.confirm(engine,old.choice,old.raw,old.hits,old.time);
 }
 void boundary(){settle();needSpace=false;if(personal!=null)personal.boundary();}
 @Override public void onUpdateSelection(int os,int oe,int ns,int ne,int cs,int ce){
  super.onUpdateSelection(os,oe,ns,ne,cs,ce);
  boolean moved=ns!=selStart||ne!=selEnd;selStart=ns;selEnd=ne;
  if(moved&&pending!=null&&(ns!=pending.end||ne!=ns)){prevEn="";boundary();refresh();}
  else if(moved&&pending==null&&personal!=null){prevEn="";needSpace=false;personal.boundary();}
 }
 void reselect(){
  Reselect old=pending;InputConnection c=getCurrentInputConnection();
  if(old==null||c==null||personal.sensitive||!py.isEmpty()||voice.open())return;
  c.beginBatchEdit();
  try{
   if(!old.valid(selStart,selEnd,c.getSelectedText(0),c.getTextBeforeCursor(old.committed.length(),0),SystemClock.uptimeMillis())){
    boundary();refresh();msg("光标或文字已变化，已保留原文");return;
   }
   if(!c.deleteSurroundingText(old.committed.length(),0)){msg("当前应用不支持重选");return;}
   pending=null;ui.removeCallbacks(expiry);selStart=selEnd=old.end-old.committed.length();
   needSpace=false;py=old.raw;samples.clear();samples.addAll(old.hits);page=0;refresh();
  }finally{c.endBatchEdit();}
 }
 public void onCreate(){
  super.onCreate();personal=new Personal(this);voice=new Voice(this);
  final android.content.SharedPreferences customStore=getSharedPreferences(Wordbook.STORE,0);
  new Thread(()->{
   Engine data=null;English enData=null;boolean zhErr=false,enErr=false;
   try(InputStream in=getAssets().open("words.bin")){data=new Engine(in);}catch(IOException ex){zhErr=true;}
   try(InputStream in=getAssets().open("en.bin")){enData=new English(in);enData.syncCustom(customStore,personal.settings);}catch(IOException ex){enErr=true;}
   if(data!=null&&enData!=null)data.attach(enData);
   final Engine fData=data;final English fEn=enData;final boolean fZhErr=zhErr,fEnErr=enErr;
   ui.post(()->{if(!closed){engine=fData;english=fEn;failed=fZhErr;enFailed=fEnErr;refresh();}});
  },"suixin-dictionary").start();
 }
 public boolean onEvaluateFullscreenMode(){return false;}
 @Override public void onConfigurationChanged(Configuration newConfig){
  super.onConfigurationChanged(newConfig);
  if(personal!=null){
   boolean protect=personal.sensitive;
   discard();
   personal.reset(protect,newConfig.orientation+":"+personal.settings.getInt("height",54));
   draw();
  }
 }
 public void onStartInput(EditorInfo e,boolean restarting){
  super.onStartInput(e,restarting);discard();prevEn="";needSpace=false;
  if(e==null)return;
  selStart=e.initialSelStart;selEnd=e.initialSelEnd;
  int c=e.inputType&15,v=e.inputType&4080;
  secret=(c==1&&(v==128||v==144||v==224))||(c==2&&v==16);
  // Only disable English composition in passwords, URIs, emails, and non-text fields (keep enabled in chat/search boxes that set NO_SUGGESTIONS).
  noSuggest=secret||c!=1||v==32||v==16||v==208;
  boolean protect=secret||(e.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0||c!=1||v==32||v==16||v==208;
  personal.reset(protect,getResources().getConfiguration().orientation+":"+personal.settings.getInt("height",54));
  num=c==2||c==3;en=secret||(protect&&c!=1)||v==32||v==16||v==208;caps=0;
  if(isInputViewShown())draw();
 }
 public void onStartInputView(EditorInfo info,boolean restart){super.onStartInputView(info,restart);draw();}
 void discard(){if(panel!=null&&panel.clipping)panel.closeList();if(voice!=null)voice.clear();clearCode();boundary();}
 void clearCode(){py="";samples.clear();first=null;page=0;options=Collections.emptyList();}
 public void onFinishInputView(boolean finishing){discard();prevEn="";super.onFinishInputView(finishing);}
 public void onFinishInput(){discard();prevEn="";super.onFinishInput();}
 public void onWindowHidden(){discard();prevEn="";super.onWindowHidden();}
 public void onDestroy(){closed=true;discard();if(voice!=null)voice.local.shutdown();super.onDestroy();}
 public View onCreateInputView(){panel=new Panel(this);draw();return panel.root;}
 void draw(){if(panel!=null){panel.draw();refresh();}}
 void commitNextEnglish(Engine.Option o){
  settle();
  String prefix=needSpace&&personal.settings.getBoolean("enSpace",true)?" ":"";
  if(put(prefix+o.text)){
   personal.boundary();personal.prev=o.text;prevEn=o.text;needSpace=true;refresh();
  }
 }
 void refresh(){
  if(panel==null||panel.bar==null)return;
  if(english!=null)english.syncCustom(getSharedPreferences(Wordbook.STORE,0),personal.settings);
  panel.closeList();panel.bar.removeAllViews();panel.strip.scrollTo(0,0);first=null;options=Collections.emptyList();
  if(panel.spelling!=null){panel.spelling.setText(py);panel.spelling.setVisibility(py.isEmpty()?View.INVISIBLE:View.VISIBLE);}
  if(voice.recording()){
   panel.chip(voice.ending?"整理中":"结束",2,voice::stop);
   panel.chip(voice.mode==2?"系统 · 可联网":Cloud.names[voice.mode],5,()->{});
   panel.showText(voice.preview);voice.hint();return;
  }
  if(!voice.result.isEmpty()){
   panel.chip("确认",2,()->{if(!voice.result.isEmpty()&&!personal.sensitive&&put(voice.result)){discard();draw();}});
   panel.chip("继续说",5,()->voice.start(true));panel.chip("重说",5,()->voice.start(false));
   panel.showText(voice.result);return;
  }
  if(py.isEmpty()){
   if(!personal.sensitive&&!secret)panel.chip("剪贴板",3,panel::clipboard);
   if(pending!=null)panel.chip("重选",2,this::reselect);
   if(enCompose()&&english!=null&&!prevEn.isEmpty()){
    List<Engine.Option> assoc=new ArrayList<>();
    String learnedNext=pending==null?personal.next():personal.next(pending.choice.text);
    if(!learnedNext.isEmpty()&&Personal.isAsciiWord(learnedNext)){
     String hint=english.lookupHint(learnedNext);
     assoc.add(new Engine.Option(learnedNext,"",false,0,hint.isEmpty()?"常用":hint));
    }
    for(Engine.Option nw:english.nextWords(prevEn,5)){
     boolean dup=false;for(Engine.Option a:assoc)if(a.text.equalsIgnoreCase(nw.text)){dup=true;break;}
     if(!dup)assoc.add(nw);
    }
    for(int i=0;i<Math.min(5,assoc.size());i++){
     Engine.Option nw=assoc.get(i);
     panel.candidate(nw,i==0,()->commitNextEnglish(nw));
    }
   }else if(!en&&!num){
    String next=pending==null?personal.next():personal.next(pending.choice.text);
    if(!next.isEmpty())panel.chip(next,2,()->{settle();if(put(next)){personal.boundary();personal.prev=next;refresh();}});
   }
   if(personal.sensitive)panel.chip(secret?"密码保护":"不学习",3,()->{});
   else panel.chip(personal.enabled()?"学习中":"无痕",3,()->{
    boundary();clips.rows.clear();personal.settings.edit().putBoolean("learn",!personal.enabled()).apply();
    personal.reset(false,getResources().getConfiguration().orientation+":"+personal.settings.getInt("height",54));refresh();});
   panel.chip("切换键盘",5,()->getSystemService(InputMethodManager.class).showInputMethodPicker());return;
  }
  if(panel.spelling==null){
   TextView rawKey=panel.chip(py,4,this::raw);
   rawKey.setMaxWidth(getResources().getDisplayMetrics().widthPixels/4);
   rawKey.setEllipsize(android.text.TextUtils.TruncateAt.START);
  }
  List<Engine.Option> list;
  if(enCompose()){
   if(english==null){panel.chip(enFailed?py:"载入中",4,this::raw);return;}
   String low=py.toLowerCase(Locale.ROOT);
   String suggested=personal.adapt(low,samples);
   list=english.query(py,suggested,personal.settings.getBoolean("enCorrect",true),prevEn,24);
   personal.reorder(list,low);
  }else{
   if(engine==null){panel.chip(failed?"词库异常":"载入中",4,()->{});return;}
   String suggested=personal.adapt(py,samples);
   list=engine.query(py,suggested,personal.settings.getBoolean("correct",true),personal.settings.getInt("fuzzy",0),personal.settings.getBoolean("english",true));
   personal.reorder(list,py);
  }
  if(list.isEmpty())list=Collections.singletonList(new Engine.Option(py,py.toLowerCase(Locale.ROOT),false,py.length()));
  options=list;
  first=list.get(0);
  if(page*12>=list.size())page=0;
  int start=page*12;
  if(page>0)panel.chip("‹",4,()->{page--;refresh();});
  for(int i=start;i<Math.min(list.size(),start+12);i++){
   Engine.Option o=list.get(i);
   TextView view=panel.candidate(o,o==first,()->choose(o));
   bindForget(view,o);
  }
  if(list.size()>start+12)panel.chip("更多 ›",3,()->{page++;refresh();});
 }
 String label(Engine.Option o){return (o.fix?"≈ ":"")+o.text+(o.used>0&&o.used<py.length()?" ·":"");}
 void bindForget(TextView view,Engine.Option o){
  if(personal.enabled())view.setOnLongClickListener(v->{
   if(!personal.enabled()||!options.contains(o))return true;
   final String code=(en?py.toLowerCase(Locale.ROOT):py).substring(0,o.used);
   final boolean pinned=o.text.equals(personal.pins.getString(code,""));
   panel.closeList();panel.bar.removeAllViews();panel.strip.scrollTo(0,0);
   if(o.used==py.length()&&!personal.shortcuts.contains(code)){
    panel.chip(pinned?"取消置顶":"置顶",2,()->{
     if(pinned)personal.pins.edit().remove(code).apply();else personal.pins.edit().putString(code,o.text).apply();
     page=0;refresh();
    });
   }
   panel.chip("忘记排序",4,()->{personal.forget(new Engine.Option(o.text,code,false,code.length()));page=0;refresh();msg("已清除此候选的排序记录");});
   panel.chip("返回",4,this::refresh);return true;
  });
 }
 void raw(){
  if(!py.isEmpty()&&put(py)){
   if(en){prevEn=py;needSpace=true;}else{prevEn="";needSpace=false;}
   boundary();clearCode();refresh();
  }
 }
 void choose(Engine.Option o){choose(o,false);}
 void choose(Engine.Option o,boolean trailingSpace){
  String keyPy=en?py.toLowerCase(Locale.ROOT):py;
  if(!options.contains(o)||(!keyPy.startsWith(o.code)&&!o.fix)||o.used>samples.size())return;
  int cursor=selStart==selEnd?selStart:-1;long now=SystemClock.uptimeMillis();
  String commit=trailingSpace&&o.used==py.length()?o.text+" ":o.text;
  if(!put(commit))return;
  if(!personal.sensitive&&o.used==py.length()&&cursor>=0&&personal.settings.getBoolean("reselect",true)){
   pending=new Reselect(o,commit,py,samples,cursor,now);ui.postDelayed(expiry,Reselect.WINDOW);
  }else personal.confirm(engine,o,keyPy.substring(0,o.used),samples,now);
  if(en&&o.used==py.length()){prevEn=o.text;needSpace=!trailingSpace;}
  else if(!en){prevEn="";needSpace=false;}
  samples.subList(0,o.used).clear();py=py.substring(o.used);page=0;refresh();
 }
 void space(){
  if(py.isEmpty()){needSpace=false;literal(" ");return;}
  if(enCompose()){
   if(first!=null){
    choose(first,true);
   }else{
    String rawText=py;
    if(put(rawText+" ")){prevEn=rawText;needSpace=false;boundary();clearCode();refresh();}
   }
   return;
  }
  if(first!=null&&!first.fix)choose(first);
  else if(first!=null)msg("点 ≈ 候选确认纠错，点拼音保留原文");
  else if(engine!=null||failed)raw();
 }
 void shift(){
  if(num){mode(()->{num=false;en=true;caps=0;});return;}
  if(!en){mode(()->{en=true;caps=1;lastShift=SystemClock.uptimeMillis();});return;}
  long now=SystemClock.uptimeMillis();
  if(caps==0){caps=1;lastShift=now;}
  else if(caps==1){caps=(now-lastShift<450)?2:0;lastShift=0;}
  else{caps=0;lastShift=0;}
  if(panel!=null)panel.updateCase();
 }
 void mode(Runnable switcher){
  if(!py.isEmpty()){
   if(enCompose()){raw();}
   else{msg("请先选词，或点击拼音保留原文");return;}
  }
  prevEn="";needSpace=false;boundary();switcher.run();draw();
 }
 void enter(){if(!py.isEmpty()){raw();needSpace=false;}else{prevEn="";needSpace=false;boundary();if(!sendDefaultEditorAction(true))sendKeyChar('\n');refresh();}}
 void literal(String s){
  needSpace=false;
  if(!py.isEmpty()){
   if(enCompose()){
    if(first!=null&&!first.fix&&first.used==py.length())choose(first);
    else raw();
    if(!py.isEmpty())return;
   }else{
    if(first==null||first.fix||first.used!=py.length()){msg("请先完成选词");return;}
    choose(first);if(!py.isEmpty())return;
   }
  }
  if(!s.equals(" "))prevEn="";
  boundary();put(s);refresh();
 }
 boolean put(String s){InputConnection c=getCurrentInputConnection();int start=Math.min(selStart,selEnd);if(c==null||!c.commitText(s,1))return false;
  if(start>=0)selStart=selEnd=start+s.length();return true;}
 void letter(char c,Touch.Hit h){
  settle();
  if(num){needSpace=false;literal(String.valueOf(c));return;}
  if(en){
   char ch=caps>0?Character.toUpperCase(c):c;
   if(!enCompose()){
    literal(String.valueOf(ch));
    if(caps==1){caps=0;if(panel!=null)panel.updateCase();}
    return;
   }
   if(py.isEmpty()&&needSpace&&personal.settings.getBoolean("enSpace",true)){
    if(put(" "))needSpace=false;
   }
   if(py.length()<32){
    py+=ch;samples.add(personal.spatial()?h:null);page=0;
    if(caps==1){caps=0;if(panel!=null)panel.updateCase();}
    refresh();
   }
   return;
  }
  if(py.length()<48){py+=c;samples.add(personal.spatial()?h:null);page=0;refresh();}
 }
 void back(){
  if(py.isEmpty()){prevEn="";needSpace=false;pending=null;ui.removeCallbacks(expiry);personal.boundary();sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);refresh();return;}
  py=py.substring(0,py.length()-1);samples.remove(samples.size()-1);page=0;refresh();
 }
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
