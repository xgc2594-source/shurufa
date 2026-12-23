/* Copyright (C) 2026 The SwiftFloris Contributors. Apache-2.0.
 * Java adaptation of AdaptiveTouchModel.kt for Suixin: separate geometry,
 * confirmation-only samples, bounded memory, conservative margin, no key log.
 */
package app.suixin.mist;
import java.util.*;
final class Touch {
 static final class Stats {
  int n;
  double x,y,xx,yy;
  void add(double a,double b){
   if(n>=512){n=256;xx*=.5;yy*=.5;}
   n++;double dx=a-x,dy=b-y;
   x+=dx/n;y+=dy/n;xx+=dx*(a-x);yy+=dy*(b-y);
  }
  double score(double a,double b){
   double vx=Math.max(.04,xx/(n-1)),vy=Math.max(.04,yy/(n-1));
   return -.5*((a-x)*(a-x)/vx+(b-y)*(b-y)/vy+Math.log(vx*vy));
  }
  String encode(){return n+","+x+","+y+","+xx+","+yy;}
  static Stats decode(String text){
   Stats s=new Stats();if(text==null)return s;
   try{
    String[] p=text.split(",");if(p.length<5)return new Stats();
    s.n=Integer.parseInt(p[0]);s.x=Double.parseDouble(p[1]);s.y=Double.parseDouble(p[2]);s.xx=Double.parseDouble(p[3]);s.yy=Double.parseDouble(p[4]);
    if(s.n<0||s.xx<0||s.yy<0||Double.isNaN(s.x)||Double.isNaN(s.y)||Double.isNaN(s.xx)||Double.isNaN(s.yy))return new Stats();
   }catch(RuntimeException ex){return new Stats();}return s;
  }
 }
 static final class Hit {
  final char physical;final double x,y;
  Hit(char c,double x,double y){this.physical=c;this.x=x;this.y=y;}
 }
 static final String[] rows={"qwertyuiop","asdfghjkl","zxcvbnm"};
 static double cx(char c){for(int i=0;i<3;i++){int col=rows[i].indexOf(c);if(col>=0)return col+(i==0?0:i==1?.5:1.5);}return -10;}
 static int cy(char c){for(int i=0;i<3;i++)if(rows[i].indexOf(c)>=0)return i;return -10;}
 static boolean near(char a,char b){double ax=cx(a),bx=cx(b);return a!=b&&ax>=0&&bx>=0&&Math.abs(ax-bx)<=1.01&&Math.abs(cy(a)-cy(b))<=1;}
 final Stats[] s=new Stats[26];
 Touch(){for(int i=0;i<26;i++)s[i]=new Stats();}
 void confirm(Hit hit,char intended){
  if(hit==null||intended<'a'||intended>'z')return;
  double x=hit.x+2*(cx(hit.physical)-cx(intended)),y=hit.y+2*(cy(hit.physical)-cy(intended));
  if(Math.abs(x)<1.5&&Math.abs(y)<1.5)s[intended-'a'].add(x,y);
 }
 char suggest(Hit h){
  char c=h.physical,best=c;if(c<'a'||c>'z')return c;Stats primary=s[c-'a'];
  if(primary.n<30||Math.max(Math.abs(h.x),Math.abs(h.y))<.70)return c;
  double score=primary.score(h.x,h.y)+1.5;
  for(char k='a';k<='z';k++){
   Stats t=s[k-'a'];if(t.n<30||!near(c,k))continue;
   double x=h.x+2*(cx(c)-cx(k)),y=h.y+2*(cy(c)-cy(k));
   if(Math.abs(x)>1.32||Math.abs(y)>1.32)continue;
   double v=t.score(x,y);if(v>score){score=v;best=k;}
  }return best;
 }
}
