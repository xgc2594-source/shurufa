package app.suixin.mist;
import android.inputmethodservice.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.os.*;
import java.util.*;
import java.io.*;

public class Mist extends InputMethodService {
 final Clips clips=new Clips();
 Personal personal;Voice voice;Panel panel;Engine engine;
 String py="";final ArrayList<Touch.Hit> samples=new ArrayList<>();
 boolean en,num,upper,secret,closed,failed;
 Engine.Option first;int page;
 List<Engine.Option> options=Collections.emptyList();
 int selStart=-1,selEnd=-1;
 Reselect pending;
 final Handler ui=new Handler(Looper.getMainLooper());
 final Runnable expiry=()->{if(pending!=null){settle();if(!closed)refresh();}};
 void settle(){
  ui.removeCallbacks(expiry);Reselect old=pending;pending=null;
  if(old!=null)personal.confirm(engine,old.choice,old.raw,old.hits,old.time);
 }
 void boundary(){settle();personal.boundary();}
 @Override public void onUpdateSelection(int os,int oe,int ns,int ne,int cs,int ce){
  super.onUpdateSelection(os,oe,ns,ne,cs,ce);
  boolean moved=ns!=selStart||ne!=selEnd;selStart=ns;selEnd=ne;
  if(moved&&pending!=null&&(ns!=pending.end||ne!=ns)){boundary();refresh();}
  else if(moved&&pending==null&&personal!=null)personal.boundary();
 }
 void reselect(){
  Reselect old=pending;InputConnection c=getCurrentInputConnection();
  if(old==null||c==null||personal.sensitive||!py.isEmpty()||voice.open())return;
  c.beginBatchEdit();
  try{
   if(!old.valid(selStart,selEnd,c.getSelectedText(0),c.getTextBeforeCursor(old.choice.text.length(),0),SystemClock.uptimeMillis())){
    boundary();refresh();msg("光标或文字已变化，已保留原文");return;
   }
   if(!c.deleteSurroundingText(old.choice.text.length(),0)){msg("当前应用不支持重选");return;}
   pending=null;ui.removeCallbacks(expiry);selStart=selEnd=old.end-old.choice.text.length();
   py=old.raw;samples.clear();samples.addAll(old.hits);page=0;refresh();
  }finally{c.endBatchEdit();}
 }
 public void onCreate(){
  super.onCreate();personal=new Personal(this);voice=new Voice(this);
  new Thread(()->{
   try(InputStream in=getAssets().open("words.bin")){
    Engine data=new Engine(in);
    new Handler(Looper.getMainLooper()).post(()->{if(!closed){engine=data;refresh();}});
   }catch(IOException ex){new Handler(Looper.getMainLooper()).post(()->{failed=true;refresh();});}
  },"suixin-dictionary").start();
 }
 public boolean onEvaluateFullscreenMode(){return false;}
 public void onStartInput(EditorInfo e,boolean restarting){
  super.onStartInput(e,restarting);discard();
  selStart=e.initialSelStart;selEnd=e.initialSelEnd;
  int c=e.inputType&15,v=e.inputType&4080;
  secret=(c==1&&(v==128||v==144||v==224))||(c==2&&v==16);
  boolean protect=secret||(e.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0||c!=1||v==32||v==16||v==208;
  personal.reset(protect,getResources().getConfiguration().orientation+":"+personal.settings.getInt("height",54));
  num=c==2||c==3;en=secret||protect&&c!=1||v==32||v==16||v==208;upper=false;
 }
 public void onStartInputView(EditorInfo info,boolean restart){super.onStartInputView(info,restart);draw();}
 void discard(){if(panel!=null&&panel.clipping)panel.closeList();voice.clear();clearCode();boundary();}
 void clearCode(){py="";samples.clear();first=null;page=0;options=Collections.emptyList();}
 public void onFinishInputView(boolean finishing){discard();super.onFinishInputView(finishing);}
 public void onFinishInput(){discard();super.onFinishInput();}
 public void onWindowHidden(){discard();super.onWindowHidden();}
 public void onDestroy(){closed=true;discard();voice.local.shutdown();super.onDestroy();}
 public View onCreateInputView(){panel=new Panel(this);draw();return panel.root;}
 void draw(){if(panel!=null){panel.draw();refresh();}}
 void refresh(){
  if(panel==null||panel.bar==null)return;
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
   String next=pending==null?personal.next():personal.next(pending.choice.text);
   if(!next.isEmpty()&&!en&&!num)panel.chip(next,2,()->{settle();if(put(next)){personal.boundary();personal.prev=next;refresh();}});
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
  if(engine==null){panel.chip(failed?"词库异常":"载入中",4,()->{});return;}
  String suggested=personal.adapt(py,samples);
  List<Engine.Option> list=engine.query(py,suggested,personal.settings.getBoolean("correct",true),personal.settings.getInt("fuzzy",0),personal.settings.getBoolean("english",true));
  personal.reorder(list,py);options=list;
  if(!list.isEmpty())first=list.get(0);
  int start=page*12;
  if(page>0)panel.chip("‹",4,()->{page--;refresh();});
  for(int i=start;i<Math.min(list.size(),start+12);i++){
   Engine.Option o=list.get(i);
    TextView view=panel.chip(label(o),o==first?2:4,()->choose(o));
    bindForget(view,o);
  }
  if(list.size()>start+12)panel.chip("更多 ›",3,()->{page++;refresh();});
 }
 String label(Engine.Option o){return (o.fix?"≈ ":"")+o.text+(o.used<py.length()?" ·":"");}
 void bindForget(TextView view,Engine.Option o){
  if(personal.enabled())view.setOnLongClickListener(v->{
   if(!personal.enabled()||!options.contains(o))return true;
   final String code=py.substring(0,o.used);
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
 void raw(){if(!py.isEmpty()&&put(py)){boundary();clearCode();refresh();}}
 void choose(Engine.Option o){
  if(!options.contains(o)||(!py.startsWith(o.code)&&!o.fix)||o.used>samples.size())return;
  int cursor=selStart==selEnd?selStart:-1;long now=SystemClock.uptimeMillis();
  if(!put(o.text))return;
  if(!personal.sensitive&&o.used==py.length()&&cursor>=0&&personal.settings.getBoolean("reselect",true)){
   pending=new Reselect(o,py,samples,cursor,now);ui.postDelayed(expiry,Reselect.WINDOW);
  }else personal.confirm(engine,o,py.substring(0,o.used),samples,now);
  samples.subList(0,o.used).clear();py=py.substring(o.used);page=0;refresh();
 }
 void space(){if(py.isEmpty())literal(" ");else if(first!=null&&!first.fix)choose(first);else if(first!=null)msg("点 ≈ 候选确认纠错，点拼音保留原文");else if(engine!=null||failed)raw();}
 void mode(Runnable switcher){if(!py.isEmpty()){msg("请先选词，或点击拼音保留原文");return;}boundary();switcher.run();draw();}
 void enter(){if(!py.isEmpty())raw();else{boundary();if(!sendDefaultEditorAction(true))sendKeyChar('\n');refresh();}}
 void literal(String s){
  if(!py.isEmpty()){
   if(first==null||first.fix||first.used!=py.length()){msg("请先完成选词");return;}choose(first);if(!py.isEmpty())return;
  }boundary();put(s);refresh();
 }
 boolean put(String s){InputConnection c=getCurrentInputConnection();int start=Math.min(selStart,selEnd);if(c==null||!c.commitText(s,1))return false;
  if(start>=0)selStart=selEnd=start+s.length();return true;}
 void letter(char c,Touch.Hit h){
  settle();
  if(num||en){literal(upper&&!num?String.valueOf(Character.toUpperCase(c)):String.valueOf(c));if(upper){upper=false;draw();}}
  else if(py.length()<48){py+=c;samples.add(personal.spatial()?h:null);page=0;refresh();}
 }
 void back(){
  if(py.isEmpty()){pending=null;ui.removeCallbacks(expiry);personal.boundary();sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);refresh();return;}
  py=py.substring(0,py.length()-1);samples.remove(samples.size()-1);page=0;refresh();
 }
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
