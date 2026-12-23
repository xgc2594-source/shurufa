package app.suixin.mist;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.TextView;

/** Draw only the inset cap; the view keeps the entire cell for hit testing. */
final class Glass extends Drawable {
 static final int BAR=1,CAP=2,SEA=3;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final RectF box=new RectF();
 final boolean light;
 final int style;
 final float d;
 float r;
 Shader surface,edge,shine;
 Glass(Context c,boolean day,int kind){light=day;style=kind;d=c.getResources().getDisplayMetrics().density;}
 @Override protected void onBoundsChange(Rect b){
  float h=b.height(),x=style==BAR?.3f*d:Math.min(2*d,b.width()*.058f),y=style==BAR?.3f*d:h*.092f;
  box.set(b.left+x,b.top+y,b.right-x,b.bottom-y);
  if(box.isEmpty())return;
  r=Math.min(style==BAR?10*d:6*d,box.height()*.19f);
  int[] colors=style==SEA?(light?new int[]{0xdc70dfcd,0xb249c7bf,0x973eafa8,0xb34cbbb7}:new int[]{0xaba0ffeb,0x6173e7d2,0x4744b9a6,0x7875dfc8}):
    light?new int[]{0xe6ffffff,0xb3ffffff,0x97faffff,0xcefaffff}:
    style==BAR?new int[]{0x3ebde8ff,0x15c2e1f9,0x18a3dce9,0x32c1e5fa}:
    new int[]{0x66c5f7ff,0x30bee1f4,0x18c0d8e8,0x40c0dfef};
  surface=new LinearGradient(0,box.top,0,box.bottom,colors,new float[]{0,.19f,.73f,1},Shader.TileMode.CLAMP);
  edge=new LinearGradient(0,box.top,0,box.bottom,new int[]{0xb4dfffff,0x30d5ffff,0x21deebff,0x80e1fcff},new float[]{0,.22f,.72f,1},Shader.TileMode.CLAMP);
  shine=new LinearGradient(box.left,0,box.right,0,new int[]{0x00ffffff,0xb0d8ffff,0x00ffffff},null,Shader.TileMode.CLAMP);
 }
 @Override public void draw(Canvas c){
  if(box.isEmpty())return;
  paint.setStyle(Paint.Style.FILL);paint.setShader(null);paint.setColor(light?0x06113048:0x10001b2c);
  c.save();c.translate(0,1.2f*d);c.drawRoundRect(box,r,r,paint);c.restore();
  paint.setColor(Color.WHITE);paint.setShader(surface);c.drawRoundRect(box,r,r,paint);
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,.38f*d));paint.setShader(edge);c.drawRoundRect(box,r,r,paint);
  paint.setShader(shine);paint.setStrokeWidth(.64f*d);c.drawLine(box.left+r,box.top,box.right-r,box.top,paint);
 }
 @Override public void setAlpha(int a){}
 @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}

 static final class Key extends TextView {
  static final int MIC=1,DOWN=2,UP=3,SHIFT=4,DELETE=5,ENTER=6;
  Key(Context c){super(c);setBackground(null);setIncludeFontPadding(false);setSingleLine(true);setPadding(0,0,0,0);}
  void symbol(int n,String name){
   // Use the platform text pipeline even if the icon is missing on an OEM renderer.
   setContentDescription(name);setGravity(android.view.Gravity.CENTER);
   setCompoundDrawables(null,null,null,null);
   switch(n){
    case MIC:
     setText("语音");
     Drawable mic=getContext().getDrawable(R.drawable.mist_mic);
     if(mic!=null){mic=mic.mutate();mic.setTint(getCurrentTextColor());setCompoundDrawablesWithIntrinsicBounds(mic,null,null,null);setCompoundDrawablePadding(Math.round(getResources().getDisplayMetrics().density*2));}
     break;
    case DOWN:setText(name.startsWith("展开")?"展开":"收起");break;
    case UP:setText("收起");break;
    case SHIFT:setText("大写");break;
    case DELETE:setText("退格");break;
    case ENTER:setText("回车");break;
    default:setText(name);
   }
   setAutoSizeTextTypeUniformWithConfiguration(10,n==MIC?15:14,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
  }
  @Override public void setPressed(boolean down){
   boolean changed=down!=isPressed();super.setPressed(down);
   if(changed&&isAttachedToWindow())animate().scaleX(down?.935f:1f).scaleY(down?.935f:1f).alpha(down?.72f:1f).setDuration(down?48:115).start();
  }
 }
 static final class Wave extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final float[] values=new float[5],target=new float[5];long last,step;float peak;
  Wave(Context c,int color){super(c);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(color);}
  void sample(float db){System.arraycopy(values,1,values,0,4);values[4]=Levels.system(db);System.arraycopy(values,0,target,0,5);}
  void input(float v){last=android.os.SystemClock.uptimeMillis();peak=Math.max(peak,v);
   if(last-step>=50){step=last;System.arraycopy(target,1,target,0,4);target[4]=(float)Math.sqrt(peak);peak=0;}postInvalidateOnAnimation();}
  void rest(){last=0;peak=0;java.util.Arrays.fill(target,0);invalidate();}
  @Override protected void onDraw(Canvas c){
   float dx=Math.min(getWidth()/6f,getHeight()*.26f),y=getHeight()*.5f;p.setStrokeWidth(dx*.49f);
   if(last!=0&&android.os.SystemClock.uptimeMillis()-last>320)rest();boolean animate=last!=0;
   for(int i=0;i<5;i++){float delta=target[i]-values[i];if(Math.abs(delta)>.004f){values[i]+=delta*(delta>0?.42f:.23f);animate=true;}else values[i]=target[i];
    float a=y*(.025f+.79f*values[i]),x=getWidth()*.5f+(i-2)*dx;c.drawLine(x,y-a,x,y+a,p);}
   if(animate)postInvalidateOnAnimation();
  }
 }
}
