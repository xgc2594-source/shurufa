package app.suixin.mist;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.*;
import android.util.TypedValue;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import java.util.ArrayList;
import java.util.List;
import static app.suixin.mist.Glass.Key.*;

final class Panel {
 final Mist m;
 final LinearLayout root;
 LinearLayout bar,keyboard,choices;
 TextView spelling;
 HorizontalScrollView strip;
 ScrollView expanded;
 Glass.Key arrow,shiftKey;
 Glass.Wave wave;
 TextView caption,hint;
 ScrollView transcript;
 final ArrayList<Glass.Key> letterKeys=new ArrayList<>();
 final ArrayList<Character> letterChars=new ArrayList<>();
 void showText(String text){
  if(caption==null||text.contentEquals(caption.getText()))return;
  caption.setText(text);final ScrollView target=transcript;
  if(target!=null)target.post(()->{if(target==transcript)target.fullScroll(View.FOCUS_DOWN);});
 }
 int accent,ink,h;boolean wide;Finish finish;int activeRow;
 Panel(Mist m){
  this.m=m;
  // The 1448 x 1086 wallpaper must never impose its pixel size on a wrap-content IME.
  root=new LinearLayout(m){
   @Override protected int getSuggestedMinimumHeight(){return 0;}
   @Override protected int getSuggestedMinimumWidth(){return 0;}
  };
  root.setOrientation(LinearLayout.VERTICAL);root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
 }
 int dp(int n){return Math.round(n*m.getResources().getDisplayMetrics().density);}
 LinearLayout row(LinearLayout parent,int height){
  LinearLayout r=new LinearLayout(m);r.setGravity(Gravity.CENTER);parent.addView(r,-1,dp(height));return r;
 }
 Glass.Key chip(String s,int kind,Runnable action){
  Glass.Key view=key(bar,s,0,kind,action);
  if(!m.py.isEmpty()){
   if(kind==2)finish.first(view);
   view.setPadding(dp(8),0,dp(8),0);view.setMinWidth(dp(41));
   view.setTextSize(TypedValue.COMPLEX_UNIT_DIP,17);
  }return view;
 }
 void formatOption(Glass.Key view,Engine.Option o,boolean primary,boolean inStrip){
  String top=m.label(o);
  if(o.hint.isEmpty()){
   view.setText(top);
   return;
  }
  view.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);
  view.setSingleLine(false);
  view.setMaxLines(2);
  view.setLineSpacing(0,0.90f);
  view.setEllipsize(TextUtils.TruncateAt.END);
  if(inStrip){
   view.setTextSize(TypedValue.COMPLEX_UNIT_DIP,wide?13:15);
   view.setPadding(dp(9),dp(1),dp(9),dp(1));
   view.setMinWidth(dp(48));
  }else{
   view.setTextSize(TypedValue.COMPLEX_UNIT_DIP,wide?13:15);
   view.setPadding(dp(6),dp(2),dp(6),dp(2));
  }
  int hintColor=(view.getCurrentTextColor()&0x00ffffff)|0xc4000000;
  SpannableString sp=new SpannableString(top+"\n"+o.hint);
  int subStart=top.length()+1;
  sp.setSpan(new RelativeSizeSpan(wide?0.74f:0.70f),subStart,sp.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  sp.setSpan(new ForegroundColorSpan(hintColor),subStart,sp.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  view.setText(sp);
 }
 Glass.Key candidate(Engine.Option o,boolean primary,Runnable action){
  if(o.hint.isEmpty()){
   return chip(m.label(o),primary?2:4,action);
  }
  Glass.Key view=key(bar,"",0,primary?2:4,action);
  if(primary)finish.first(view,true);
  formatOption(view,o,primary,true);
  return view;
 }
 void updateCase(){
  if(m.num)return;
  for(int i=0;i<letterKeys.size();i++){
   char c=letterChars.get(i);
   letterKeys.get(i).setText(String.valueOf(m.en&&m.caps==0?c:Character.toUpperCase(c)));
  }
  if(shiftKey!=null&&finish!=null){
   int role=m.caps>0?Skin.ACTION:Skin.FN;
   finish.cap(shiftKey,role,2,0);
   shiftKey.setText(m.caps==2?"锁定":"大写");
   shiftKey.setContentDescription(m.caps==2?"大写锁定":m.caps==1?"首字母大写":"大写");
  }
 }
 Glass.Key key(LinearLayout r,String s,float w,int kind,Runnable action){
  Glass.Key t=new Glass.Key(m);t.setText(s);t.setGravity(Gravity.CENTER);
  finish.text(t,kind==2||kind==3);
  t.setTextSize(TypedValue.COMPLEX_UNIT_DIP,kind==1?19:kind==0?16:kind==5?15:18);
  if(w>0){
   int role=kind==2?Skin.ACTION:kind==1?Skin.LETTER:s.equals("空格")?Skin.SPACE:s.equals("中")||s.equals("英")?Skin.LANG:Skin.FN;
   finish.cap(t,kind==4?Skin.LETTER:role,activeRow,r.getChildCount());
   t.setAutoSizeTextTypeUniformWithConfiguration(11,kind==1?19:17,1,TypedValue.COMPLEX_UNIT_DIP);
  }else t.setPadding(dp(kind==5?11:15),0,dp(kind==5?11:15),0);
  r.addView(t,new LinearLayout.LayoutParams(w==0?-2:0,-1,w));
  t.setOnClickListener(v->{if(m.personal.settings.getBoolean("buzz",true))v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);action.run();});return t;
 }
 Glass.Key icon(LinearLayout row,int symbol,String name,int width,Runnable action){
  Glass.Key t=key(row,"",0,4,action);t.setPadding(0,0,0,0);t.getLayoutParams().width=dp(width);t.symbol(symbol,name);return t;
 }
 boolean clipping;
 boolean canPaste(){return m.panel==this&&!m.closed&&!m.personal.sensitive&&!m.secret&&m.py.isEmpty()&&!m.voice.open()&&m.isInputViewShown();}
 void paste(String text,boolean remember){
  if(!clipping||!canPaste())return;
  if(text.length()>100000){m.msg("文本过长，请使用输入框的系统粘贴");return;}
  m.boundary();
  if(!m.put(text)){m.msg("当前输入框不支持粘贴");return;}
  if(remember&&m.personal.enabled())m.clips.remember(text);
  m.refresh();
 }
 void clipboard(){
  if(!canPaste())return;
  String current="",empty="剪贴板暂无文字";boolean hidden=false;
  try{
   android.content.ClipData data=m.getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
   if(data!=null&&data.getItemCount()>0){
    android.os.PersistableBundle extras=data.getDescription().getExtras();
    hidden=extras!=null&&extras.getBoolean("android.content.extra.IS_SENSITIVE",false);
    CharSequence raw=data.getItemAt(0).getText();
    if(raw!=null)current=raw.toString();else empty="仅支持文字，图片和文件请用系统粘贴";
   }
  }catch(RuntimeException e){empty="读取失败，请重新复制后刷新";}
  showClips(current,hidden,empty,false);
 }
 void showClips(String current,boolean hidden,String empty,boolean confirm){
  if(!canPaste()||expanded==null||keyboard==null)return;
  clipping=true;choices.removeAllViews();keyboard.setVisibility(View.GONE);expanded.setVisibility(View.VISIBLE);expanded.scrollTo(0,0);
  bar.removeAllViews();strip.scrollTo(0,0);arrow.symbol(UP,"收起剪贴板");
  chip("返回",3,m::refresh);chip("刷新",5,this::clipboard);
  boolean history=m.personal.enabled();
  if(history&&!m.clips.rows.isEmpty())chip(confirm?"确认清空":"清空记录",5,()->{
   if(confirm)m.clips.rows.clear();showClips(current,hidden,empty,!confirm);
  });
  LinearLayout top=row(choices,h);
  boolean mask=hidden||(!current.isEmpty()&&Clips.privateText(current));
  Glass.Key first=key(top,current.isEmpty()?empty:mask?"粘贴当前内容 · 不记录":"粘贴  ·  "+Clips.preview(current),1,2,()->{if(!current.isEmpty())paste(current,!mask);});
  first.setPadding(dp(12),0,dp(12),0);first.setEllipsize(TextUtils.TruncateAt.END);first.setEnabled(!current.isEmpty());
  LinearLayout title=row(choices,wide?26:32);
  TextView label=new TextView(m);label.setTextColor(ink);label.setTextSize(TypedValue.COMPLEX_UNIT_DIP,13);
  label.setText(history?"最近粘贴  ·  仅本次服务运行期间  ·  最多 20 条":"无痕模式  ·  不记录粘贴内容");title.addView(label);
  if(!history)return;
  for(String item:m.clips.rows){
   LinearLayout line=row(choices,h);
   Glass.Key entry=key(line,Clips.preview(item),5,4,()->paste(item,true));
   entry.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);entry.setPadding(dp(12),0,dp(10),0);entry.setEllipsize(TextUtils.TruncateAt.END);
   key(line,"删除",1.2f,0,()->{m.clips.rows.remove(item);showClips(current,hidden,empty,false);});
  }
 }
 void closeList(){
  clipping=false;
  if(expanded!=null){expanded.setVisibility(View.GONE);choices.removeAllViews();keyboard.setVisibility(View.VISIBLE);}
  if(arrow!=null)arrow.symbol(DOWN,m.py.isEmpty()?"收起键盘":"展开候选");
 }
 void toggle(){
  if(clipping){m.refresh();return;}
  if(m.py.isEmpty()){m.requestHideSelf(0);return;}
  if(expanded==null||keyboard==null)return;
  if(expanded.getVisibility()==View.VISIBLE){closeList();return;}
  List<Engine.Option> list=m.options;
  if(list.isEmpty()){m.msg("暂无更多候选");return;}
  choices.removeAllViews();LinearLayout line=null;int slots=0;
  for(Engine.Option o:list){
   int span=!o.hint.isEmpty()?(o.text.length()>10?4:2):(o.text.length()>5?4:o.text.length()>2?2:1);
   if(line==null||slots+span>4){line=row(choices,h);line.setWeightSum(4);line.setGravity(Gravity.START);slots=0;}
   Glass.Key view=key(line,o.hint.isEmpty()?m.label(o):"",span,o==m.first?2:4,()->m.choose(o));
   if(!o.hint.isEmpty())formatOption(view,o,o==m.first,false);
   else{view.setPadding(dp(4),0,dp(4),0);view.setEllipsize(TextUtils.TruncateAt.END);}
   m.bindForget(view,o);slots+=span;
  }
  keyboard.setVisibility(View.GONE);expanded.setVisibility(View.VISIBLE);expanded.scrollTo(0,0);arrow.symbol(UP,"收起候选");
 }
 void draw(){
  clipping=false;
  root.removeAllViews();wave=null;hint=null;arrow=null;shiftKey=null;expanded=null;keyboard=null;caption=null;transcript=null;
  letterKeys.clear();letterChars.clear();
  finish=new Finish(m,Finish.current(m.personal.settings));accent=finish.s.accent;ink=finish.s.body;
  finish.bed(root);activeRow=0;
  wide=m.getResources().getConfiguration().orientation==2;
  int desired=m.personal.settings.getInt("height",54);
  h=wide?39:desired;
  boolean ownLine=!wide&&desired!=47;
  root.setPadding(0,dp(wide?3:ownLine?0:9),0,dp(wide?3:5));
  spelling=null;
  if(ownLine){
   spelling=new TextView(m);spelling.setSingleLine(true);spelling.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
   spelling.setTextSize(TypedValue.COMPLEX_UNIT_DIP,15);spelling.setTextColor(ink);spelling.setPadding(dp(14),0,dp(10),0);
   spelling.setEllipsize(TextUtils.TruncateAt.START);spelling.setOnClickListener(v->m.raw());
   root.addView(spelling,-1,dp(25));
  }
  int headHeight=wide?40:46;
  LinearLayout head=row(root,headHeight);head.setBackground(finish.header());head.setPadding(dp(5),0,dp(3),0);
  strip=new HorizontalScrollView(m);strip.setHorizontalScrollBarEnabled(false);strip.setOverScrollMode(View.OVER_SCROLL_NEVER);
  bar=new LinearLayout(m);strip.addView(bar,-2,-1);head.addView(strip,new LinearLayout.LayoutParams(0,-1,1));
  root.addView(new Space(m),-1,dp(wide?2:7));
  if(m.voice.open()){
   key(head,"取消",0,3,m.voice::cancel);
   LinearLayout stage=row(root,h*4);stage.setPadding(dp(10),dp(5),dp(10),dp(5));
   stage.setOrientation(LinearLayout.VERTICAL);stage.setBackground(finish.header());
   transcript=new ScrollView(m);caption=new TextView(m);
   caption.setPadding(dp(12),dp(8),dp(12),dp(8));caption.setTextSize(TypedValue.COMPLEX_UNIT_DIP,wide?17:19);caption.setTextColor(ink);
   transcript.addView(caption,-1,-2);stage.addView(transcript,new LinearLayout.LayoutParams(-1,0,1));
   if(!m.voice.recording()){
    LinearLayout edits=row(stage,wide?42:48);
    for(String mark:new String[]{"，","。","？","！","、"})key(edits,mark,1,1,()->m.voice.edit(mark));
    key(edits,"",1.25f,0,()->m.voice.edit("")).symbol(DELETE,"删除末字");
   }else{
    wave=new Glass.Wave(m,accent);stage.addView(wave,dp(86),dp(wide?36:58));
    hint=new TextView(m);hint.setTextColor(ink);hint.setGravity(Gravity.CENTER);hint.setTextSize(15);
    stage.addView(hint,-1,dp(40));stage.setOnClickListener(v->m.voice.stop());
   }return;
  }
  arrow=icon(head,DOWN,"收起键盘",44,this::toggle);
  if(!m.personal.sensitive){
   Glass.Key mic=icon(head,MIC,"语音输入",66,m.voice::start);
   mic.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
  }
  keyboard=new LinearLayout(m);keyboard.setOrientation(LinearLayout.VERTICAL);keyboard.setPadding(dp(1),0,dp(1),0);root.addView(keyboard,-1,dp(h)*4);
  expanded=new ScrollView(m);choices=new LinearLayout(m);choices.setOrientation(LinearLayout.VERTICAL);expanded.addView(choices,-1,-2);expanded.setVisibility(View.GONE);root.addView(expanded,-1,dp(h)*4);
  String[] rows=m.num?new String[]{"1234567890","@#￥%&*-+/","，。？！：；_"}:Touch.rows;
  for(int i=0;i<3;i++){
   activeRow=i;
   LinearLayout r=row(keyboard,h);
   if(i==1)r.addView(new Space(m),new LinearLayout.LayoutParams(0,1,.5f));
   if(i==2){
    shiftKey=key(r,m.num?"ABC":"",1.66f,m.caps>0?2:0,m::shift);
    if(!m.num){
     shiftKey.symbol(SHIFT,m.caps==2?"大写锁定":"大写");
     if(m.caps==2)shiftKey.setText("锁定");
    }
   }
   for(char c:rows[i].toCharArray()){
    Touch.Hit[] hit={null};Glass.Key t=key(r,String.valueOf(m.num||m.en&&m.caps==0?c:Character.toUpperCase(c)),1,1,()->m.letter(c,hit[0]));
    if(!m.num){
     letterKeys.add(t);letterChars.add(c);
     t.setOnTouchListener((v,e)->{
      if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
       int vw=v.getWidth(),vh=v.getHeight();
       hit[0]=m.personal.spatial()&&vw>0&&vh>0&&(!m.en||m.enCompose())?new Touch.Hit(c,2*e.getX()/vw-1,2*e.getY()/vh-1):null;
      }return false;
     });
    }
   }
   if(i==1)r.addView(new Space(m),new LinearLayout.LayoutParams(0,1,.5f));
   if(i==2){Glass.Key del=key(r,"",1.66f,0,m::back);finish.cap(del,Skin.DELETE,i,8);del.symbol(DELETE,"退格");
    del.setOnLongClickListener(v->{new Runnable(){public void run(){if(v.isPressed()&&v.isShown()&&v.isAttachedToWindow()){m.back();v.postDelayed(this,78);}}}.run();return true;});}
  }
  activeRow=3;LinearLayout b=row(keyboard,h);
  key(b,m.num?"返回":"123",1.6f,0,()->m.mode(()->{m.num=!m.num;m.caps=0;}));
  key(b,m.en?",":"，",1.08f,0,()->m.literal(m.en?",":"，")).setContentDescription("逗号");
  TextView space=key(b,"空格",3.35f,0,m::space);
  space.setOnLongClickListener(v->{if(m.personal.sensitive)return false;m.voice.start();return true;});
  space.setOnTouchListener(new View.OnTouchListener(){float x;boolean moved;
   public boolean onTouch(View v,MotionEvent e){int action=e.getActionMasked();
    if(action==MotionEvent.ACTION_DOWN){x=e.getX();moved=false;}
    if(action==MotionEvent.ACTION_MOVE&&m.py.isEmpty()&&Math.abs(e.getX()-x)>dp(15)){
     v.cancelLongPress();v.setPressed(false);
     if(!moved){moved=true;m.prevEn="";m.boundary();m.refresh();}
     m.sendDownUpKeyEvents(e.getX()>x?KeyEvent.KEYCODE_DPAD_RIGHT:KeyEvent.KEYCODE_DPAD_LEFT);x=e.getX();
    }
    if(action==MotionEvent.ACTION_UP&&moved){v.setPressed(false);return true;}return false;
   }});
  key(b,m.en?".":"。",1.1f,0,()->m.literal(m.en?".":"。"));
  key(b,m.en?"英":"中",1.18f,0,()->m.mode(()->{m.num=false;m.en=!m.en;m.caps=0;}));
  key(b,"",1.69f,2,m::enter).symbol(ENTER,"回车");
 }
}
