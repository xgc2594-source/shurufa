package app.suixin.mist;
import java.util.*;
public class Skins {
 static double linear(int c){double v=(c&255)/255.;return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);}
 static double lum(int rgb){return .2126*linear(rgb>>16)+.7152*linear(rgb>>8)+.0722*linear(rgb);}
 static int atop(int color,int bed){int v=0;double a=(color>>>24)/255.;for(int i=0;i<24;i+=8)v|=(int)Math.round(a*((color>>i)&255)+(1-a)*((bed>>i)&255))<<i;return v;}
 static void contrast(Skin s,int fg,int bg){double x=lum(fg),y=lum(atop(bg,s.bed));double ratio=(Math.max(x,y)+.05)/(Math.min(x,y)+.05);if(ratio<4.5)throw new AssertionError(s.name+" contrast "+ratio+" fg="+Integer.toHexString(fg));}
 public static void main(String[] args){
  Set<String> ids=new HashSet<>(),names=new HashSet<>();int[] counts=new int[4];
  for(Skin s:Skin.all){
   if(!ids.add(s.id)||!names.add(s.name)||Skin.find(s.id,true)!=s||Skin.find(s.id,false)!=s)throw new AssertionError(s.id);
   counts[s.group]++;
   for(int role=1;role<=6;role++)for(int col=0;col<10;col++)contrast(s,s.foreground(role),s.color(role,col));
   contrast(s,s.body,s.bar);contrast(s,s.accent,s.bar);if(s.selection!=0)contrast(s,s.is("pbt")?-1:s.accent,s.selection);
  }
  if(!Arrays.equals(counts,new int[]{6,5,5,2})||!Skin.find("",true).is("tide")||!Skin.find("invalid",false).is("ocean"))throw new AssertionError("groups or migration");
  System.out.println("PASS 18 theme IDs, groups, legacy fallback, nominal palette contrast (not screenshots)");
 }
}
