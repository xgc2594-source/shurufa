package app.suixin.mist;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static app.suixin.mist.Skin.*;

/** Common renderer for the settings preview and live keyboard. */
final class Finish {
 final Skin s;final Context c;final float density;
 Finish(Context context,Skin skin){s=skin;c=context;density=c.getResources().getDisplayMetrics().density;}
 static Skin current(SharedPreferences p){return Skin.find(p.getString("theme06",""),p.getBoolean("light",false));}
 int dp(float size){return Math.round(size*density);}
 GradientDrawable solid(int color,float radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(density*radius);return g;}
 GradientDrawable fade(int... colors){return new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);}
 void bed(View v){
  if(s.is("ocean"))v.setBackgroundResource(R.drawable.ocean);
  else if(s.is("tide"))v.setBackground(fade(0xffb5ddd9,0xffdce6f6,0xffd9d2ea));
  else if(s.is("mist"))v.setBackground(fade(0xfff1f0f2,0xfff9e7e4));
  else if(s.is("sage"))v.setBackground(fade(0xffe7ede9,0xffdce5df));
  else if(s.is("equinox"))v.setBackground(fade(0xff131313,0xff171717,0xff2e2e2e,0xff161616,0xff111111));
  else v.setBackground(new ColorDrawable(s.bed));
 }
 Drawable header(){return s.group==3?new Glass(c,s.is("tide"),Glass.BAR):solid(s.bar,9);}
 void text(TextView t,boolean emphasis){
  t.setTextColor(emphasis?s.accent:s.body);
  if(emphasis)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
 }
 void first(TextView t){first(t,false);}
 void first(TextView t,boolean twoLine){
  if(s.selection!=0){
   t.setTextColor(s.is("pbt")?Color.WHITE:s.accent);
   int vInset=dp(twoLine?2:5);
   t.setBackground(new InsetDrawable(solid(s.selection,s.is("sage")?14:7),dp(1),vInset,dp(1),vInset));
  }else if(s.is("seal")){
   LayerDrawable g=new LayerDrawable(new Drawable[]{solid(0xffc85242,1)});
   g.setLayerGravity(0,Gravity.BOTTOM|Gravity.FILL_HORIZONTAL);g.setLayerHeight(0,dp(2));g.setLayerInset(0,dp(8),0,dp(8),dp(twoLine?1:3));t.setBackground(g);
  }
 }
 void cap(TextView t,int role,int row,int col){
  t.setTextColor(s.foreground(role));
  if(role==LETTER&&s.serif())t.setTypeface(Typeface.SERIF);
  if(s.group==3){t.setBackground(new Glass(c,s.is("tide"),role==ACTION?Glass.SEA:Glass.CAP));return;}
  t.setBackground(new Face(s,role,row,col,density));
 }
 static final class Face extends Drawable {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final RectF b=new RectF();
  final Skin skin;final int role,row,fill;final float d;Shader gradient;boolean down;
  Face(Skin s,int key,int y,int x,float density){skin=s;role=key;row=y;fill=s.color(key,x);d=density;}
  protected void onBoundsChange(Rect rect){
   float x=Math.min(rect.width()*.06f,2*d),y=rect.height()*.085f;
   b.set(rect.left+x,rect.top+y,rect.right-x,rect.bottom-y);
   if(b.isEmpty())return;
   if((role==LETTER||role==SPACE)&&skin.is("prism")){
    int[] colors=row==1?new int[]{0xffd9ecff,0xffe6d8ff,0xffffdde2}:row==2?new int[]{0xffe2f5d8,0xffd4eeff,0xffe5dcff}:new int[]{0xffd7f3e8,0xffdcd8fa,0xfffce0d4};
    gradient=new LinearGradient(b.left,b.top,b.right,b.bottom,colors,null,Shader.TileMode.CLAMP);
   }else if((role==LETTER||role==SPACE)&&skin.is("porcelain"))gradient=new LinearGradient(0,b.top,0,b.bottom,0xfffdfdfd,fill,Shader.TileMode.CLAMP);
  }
  public boolean isStateful(){return true;}
  protected boolean onStateChange(int[] states){boolean pushed=false;for(int i:states)if(i==android.R.attr.state_pressed)pushed=true;
   if(pushed==down)return false;down=pushed;invalidateSelf();return true;}
  public void draw(Canvas canvas){
   if(b.isEmpty())return;float r=skin.radius*d;
   p.setStyle(Paint.Style.FILL);p.setShader(null);
   if(skin.depth>0&&fill!=0){
    p.setColor(skin.is("pbt")?(role==ACTION?0xffd43f44:0xffbbb9b1):skin.is("jade")?0x88000000:0x210e0d14);
    canvas.save();canvas.translate(0,skin.depth*d);canvas.drawRoundRect(b,r,r,p);canvas.restore();
   }
   canvas.save();if(down)canvas.translate(0,skin.depth*d*.82f);
   p.setColor(gradient!=null?Color.WHITE:fill);p.setShader(gradient);canvas.drawRoundRect(b,r,r,p);p.setShader(null);
   if(down){p.setColor((skin.ink&255)>155?0x33ffffff:0x22000000);canvas.drawRoundRect(b,r,r,p);}
   if(skin.line!=0&&role!=ACTION&&role!=LANG){p.setStyle(Paint.Style.STROKE);p.setColor(skin.line);p.setStrokeWidth(Math.max(1,.58f*d));canvas.drawRoundRect(b,r,r,p);}
   canvas.restore();
  }
  public void setAlpha(int value){}public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
  public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
}
