package app.suixin.mist;
import android.content.*;
import java.util.*;

final class Personal {
 final SharedPreferences settings,rank,links,taps,shortcuts,pins;
 final Phrases phrases;
 final Touch touch=new Touch();
 String bucket,prev="";
 boolean sensitive;
 Personal(Context c){
  settings=c.getSharedPreferences("prefs",0);rank=c.getSharedPreferences("rank",0);
  links=c.getSharedPreferences("links",0);taps=c.getSharedPreferences("touch",0);
  shortcuts=c.getSharedPreferences("shortcuts",0);
  pins=c.getSharedPreferences("pins",0);
  phrases=new Phrases(c.getSharedPreferences("phrases",0));
 }
 boolean enabled(){return !sensitive&&settings.getBoolean("learn",true);}
 boolean spatial(){return enabled()&&settings.getBoolean("spatial",true);}
 void reset(boolean protect,String layout){
  prev="";sensitive=protect;bucket=layout+":";phrases.restart();
  for(int i=0;i<26;i++)touch.s[i]=Touch.Stats.decode(spatial()?taps.getString(bucket+i,null):null);
 }
 String adapt(String raw,List<Touch.Hit> samples){
  if(!spatial())return raw;
  StringBuilder s=new StringBuilder(raw);
  for(int i=0;i<samples.size();i++)if(samples.get(i)!=null)s.setCharAt(i,touch.suggest(samples.get(i)));
  return s.toString();
 }
 static String id(Engine.Option o){return o.code+":"+o.text;}
 int weight(Engine.Option o){
  if(o.fix)return 0;
  int count=rank.getInt(id(o),0);
  long ago=Math.max(0,day()-rank.getLong("@"+id(o),day()));
  return count>>Math.min(10,ago/30);
 }
 static long day(){return System.currentTimeMillis()/86400000;}
 void reorder(List<Engine.Option> list,String raw){
  if(!enabled())return;
  if(settings.getBoolean("compose",false))phrases.suggest(list,raw);
  for(int i=0;i<list.size();i++){
   Engine.Option o=list.get(i);
   if(o.fix&&o.used==raw.length()){
    Engine.Option known=new Engine.Option(o.text,raw,false,raw.length());
    if(weight(known)>=2)list.set(i,known);
   }
  }
  list.sort((a,b)->Integer.compare(b.used==raw.length()?weight(b):0,a.used==raw.length()?weight(a):0));
  String own=shortcuts.getString(raw,"");
  if(!own.isEmpty()){list.removeIf(o->o.text.equals(own));list.add(0,new Engine.Option(own,raw,false,raw.length()));}
  String pin=pins.getString(raw,"");
  if(!pin.isEmpty()){list.removeIf(o->o.text.equals(pin));list.add(0,new Engine.Option(pin,raw,false,raw.length()));}
 }
 void forget(Engine.Option o){rank.edit().remove(id(o)).remove("@"+id(o)).apply();}
 void boundary(){prev="";phrases.boundary();}
 void confirm(Engine e,Engine.Option o,String typed,List<Touch.Hit> samples,long now){
  if(!enabled()){boundary();return;}
  if(o.fix&&o.text.length()<=6){
   Engine.Option learned=new Engine.Option(o.text,typed,false,typed.length());
   rank.edit().putInt(id(learned),Math.min(500,1+weight(learned))).putLong("@"+id(learned),day()).apply();
  }
  accept(o,samples);
  if(settings.getBoolean("compose",false)&&!shortcuts.contains(typed))phrases.observe(e,o,now);
  else phrases.boundary();
 }
 void accept(Engine.Option o,List<Touch.Hit> samples){
  if(!enabled())return;
  if(spatial()&&o.used==o.code.length()){
   SharedPreferences.Editor edit=taps.edit();
   for(int i=0;i<o.used;i++){
    char c=o.code.charAt(i);touch.confirm(samples.get(i),c);
    int j=c-'a';edit.putString(bucket+j,touch.s[j].encode());
   }edit.apply();
  }
  if(o.text.length()>6||shortcuts.contains(o.code)){prev="";return;}
  if(!o.fix)rank.edit().putInt(id(o),Math.min(500,1+weight(o))).putLong("@"+id(o),day()).apply();
  if(!prev.isEmpty()&&settings.getBoolean("link",false)){
   String winner=links.getString(prev,"");int v=links.getInt("@"+prev,0);
   if(v==0)winner=o.text;
   links.edit().putString(prev,winner).putInt("@"+prev,Math.min(12,v+(winner.equals(o.text)?1:-1))).apply();
  }
  prev=o.text;
 }
 String next(){return next(prev);}
 String next(String after){return enabled()&&settings.getBoolean("link",false)&&!after.isEmpty()&&links.getInt("@"+after,0)>=2?links.getString(after,""):"";}
}
