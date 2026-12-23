package app.suixin.mist;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.util.TypedValue;

/** The gallery is a sandbox: no connection to an editor, voice service, or learning stores. */
final class Gallery {
 final Setup a;final LinearLayout root,groups,tiles,board;final HorizontalScrollView rail;
 final TextView title,apply,mode,info;
 static final int WHITE=0xfff4f6f9,MUTED=0xffacb7c4,SEA=0xff99edda,NIGHT=0xff101820;
 Skin chosen;Finish f;boolean voice;String typed="pingy";
 int dp(int n){return a.dp(n);}
 GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 LinearLayout row(LinearLayout parent,int h){LinearLayout r=new LinearLayout(a);r.setGravity(Gravity.CENTER_VERTICAL);parent.addView(r,-1,dp(h));return r;}
 LinearLayout.LayoutParams weight(float w){return new LinearLayout.LayoutParams(0,-1,w);}
 TextView text(String value,int size,int color){TextView v=new TextView(a);v.setText(value);v.setGravity(Gravity.CENTER);v.setTextSize(TypedValue.COMPLEX_UNIT_DIP,size);v.setTextColor(color);v.setSingleLine();v.setEllipsize(android.text.TextUtils.TruncateAt.END);return v;}
 Gallery(Setup owner,LinearLayout parent){
  a=owner;chosen=Finish.current(a.settings);
  root=new LinearLayout(a);root.setOrientation(LinearLayout.VERTICAL);parent.addView(root,-1,-2);
  LinearLayout top=row(root,58);title=text("",24,WHITE);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setTypeface(Typeface.create("sans-serif-medium",0));top.addView(title,weight(1));
  mode=text("语音预览",14,SEA);top.addView(mode,dp(85),-1);mode.setOnClickListener(v->{voice=!voice;render();});
  groups=row(root,42);root.addView(new Space(a),-1,dp(12));
  rail=new HorizontalScrollView(a);rail.setHorizontalScrollBarEnabled(false);tiles=new LinearLayout(a);rail.addView(tiles,-2,-1);root.addView(rail,-1,dp(56));
  info=text("",13,MUTED);info.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);root.addView(info,-1,dp(39));
  // Photo backgrounds have large intrinsic dimensions; the preview must never inherit them.
  board=new LinearLayout(a){
   @Override protected int getSuggestedMinimumHeight(){return 0;}
   @Override protected int getSuggestedMinimumWidth(){return 0;}
  };board.setOrientation(LinearLayout.VERTICAL);board.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);root.addView(board,-1,-2);
  board.setOutlineProvider(new ViewOutlineProvider(){public void getOutline(View v,Outline outline){outline.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(15));}});board.setClipToOutline(true);
  root.addView(new Space(a),-1,dp(14));LinearLayout actions=row(root,48);
  TextView back=text("‹  上一款",14,WHITE);actions.addView(back,weight(1));back.setOnClickListener(v->move(-1));
  apply=text("",15,NIGHT);apply.setTypeface(Typeface.DEFAULT_BOLD);actions.addView(apply,weight(1.7f));
  apply.setOnClickListener(v->{a.settings.edit().putString("theme06",chosen.id).apply();a.toast("已应用「"+chosen.name+"」");render();});
  TextView next=text("下一款  ›",14,WHITE);actions.addView(next,weight(1));next.setOnClickListener(v->move(1));
  root.addView(new Space(a),-1,dp(15));render();
 }
 int index(){for(int i=0;i<Skin.all.length;i++)if(chosen==Skin.all[i])return i;return 0;}
 void move(int step){chosen=Skin.all[(index()+step+Skin.all.length)%Skin.all.length];render();}
 void render(){
  f=new Finish(a,chosen);Skin saved=Finish.current(a.settings);boolean active=saved==chosen;
  title.setText(chosen.name+"  /  "+(index()+1)+" · "+Skin.all.length);mode.setText(voice?"键盘预览":"语音预览");
  info.setText(chosen.description+"    ·    "+(voice?"示意图，不录音":"可点按试色"));
  apply.setText(active?"✓  使用中":"应用「"+chosen.name+"」");apply.setEnabled(!active);apply.setBackground(round(active?0xff293745:SEA,14));apply.setTextColor(active?SEA:NIGHT);
  groups.removeAllViews();tiles.removeAllViews();
  for(int i=0;i<Skin.groups.length;i++){
   final int group=i;boolean selected=chosen.group==i;TextView tab=text(Skin.groups[i],15,selected?NIGHT:MUTED);
   if(selected)tab.setBackground(round(WHITE,21));tab.setSelected(selected);groups.addView(tab,weight(1));
   tab.setOnClickListener(v->{if(chosen.group==group)return;for(Skin s:Skin.all)if(s.group==group){chosen=saved.group==group?saved:s;render();break;}});
  }
  for(Skin s:Skin.all)if(s.group==chosen.group){
   boolean sel=s==chosen;TextView item=text(s.name+(s==saved?" ✓":""),13,sel?WHITE:MUTED);item.setSelected(sel);
   GradientDrawable frame=round(0xff1c2935,11);if(sel)frame.setStroke(dp(1),SEA);item.setBackground(frame);
   GradientDrawable swatch=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{s.bed,s.key==0?s.ink:s.key,s.send});
   swatch.setSize(dp(45),dp(10));swatch.setCornerRadius(dp(6));item.setCompoundDrawablesWithIntrinsicBounds(null,swatch,null,null);item.setCompoundDrawablePadding(dp(5));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(72),-1);lp.rightMargin=dp(7);tiles.addView(item,lp);item.setOnClickListener(v->{chosen=s;render();});
   if(sel)rail.post(()->{if(item.getParent()==tiles)rail.scrollTo(Math.max(0,item.getLeft()-(rail.getWidth()-item.getWidth())/2),0);});
  }
  draw();
 }
 Glass.Key key(LinearLayout line,String value,int role,float w,int y){
  Glass.Key k=new Glass.Key(a);k.setText(value);k.setGravity(Gravity.CENTER);k.setTextSize(TypedValue.COMPLEX_UNIT_DIP,role==Skin.LETTER?17:14);
  if(role>0)f.cap(k,role,y,line.getChildCount());else f.text(k,false);
  line.addView(k,weight(w));return k;
 }
 void draw(){
  board.removeAllViews();f.bed(board);board.setPadding(dp(4),dp(6),dp(4),dp(6));
  LinearLayout head=row(board,42);head.setBackground(f.header());
  if(voice){
   f.text(key(head,"结束",0,1,0),true);key(head,"离线 · 普通话",0,2,0);key(head,"取消",0,1,0);
   TextView sample=text("明天下午三点，我们在楼下见",17,chosen.body);sample.setSingleLine(false);sample.setMaxLines(2);sample.setPadding(dp(12),0,dp(12),0);board.addView(sample,-1,dp(83));
   Glass.Wave wave=new Glass.Wave(a,chosen.accent);for(int i=0;i<27;i++)wave.sample((float)(Math.sin(i*.58)*Math.sin(i*.58)*10+1));
   LinearLayout line=row(board,52);line.setGravity(Gravity.CENTER);line.addView(wave,dp(180),-1);
   board.addView(text("语音样式预览 · 点此返回",14,chosen.body),-1,dp(45));board.setOnClickListener(v->{voice=false;render();});return;
  }
  board.setOnClickListener(null);board.setClickable(false);
  Glass.Key first=key(head,"平庸",0,1.35f,0);f.text(first,true);f.first(first);
  key(head,"平原",0,1.35f,0);key(head,"≈ 拼音",0,1.7f,0);key(head,"评语",0,1.35f,0);
  key(head,"",0,1,0).symbol(Glass.Key.DOWN,"展开示意");Glass.Key mic=key(head,"",0,1.8f,0);mic.symbol(Glass.Key.MIC,"预览语音界面，不录音");mic.setOnClickListener(v->{voice=true;render();});
  for(int y=0;y<3;y++){
   LinearLayout line=row(board,45);
   if(y==1)line.addView(new Space(a),weight(.5f));if(y==2)key(line,"",Skin.FN,1.66f,y).symbol(Glass.Key.SHIFT,"大写");
   for(char ch:Touch.rows[y].toCharArray()){
    Glass.Key k=key(line,String.valueOf(Character.toUpperCase(ch)),Skin.LETTER,1,y);
    k.setOnClickListener(v->{typed=(typed.equals("pingy")||typed.length()>=16?"":typed)+ch;info.setText("试按  ·  "+typed+"     仅预览，不学习");});
   }
   if(y==1)line.addView(new Space(a),weight(.5f));if(y==2){Glass.Key del=key(line,"",Skin.DELETE,1.66f,y);del.symbol(Glass.Key.DELETE,"退格");del.setOnClickListener(v->{if(!typed.isEmpty())typed=typed.substring(0,typed.length()-1);info.setText("试按  ·  "+typed);});}
  }
  LinearLayout line=row(board,45);key(line,"123",Skin.FN,1.6f,3);key(line,",",Skin.FN,1.08f,3);
  key(line,"空格",Skin.SPACE,3.35f,3).setOnClickListener(v->{typed="";info.setText(chosen.description);});
  key(line,"。",Skin.FN,1.1f,3);key(line,"中",Skin.LANG,1.18f,3);key(line,"",Skin.ACTION,1.69f,3).symbol(Glass.Key.ENTER,"回车");
 }
}
