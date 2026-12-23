package app.suixin.mist;
import android.content.SharedPreferences;
import java.util.*;

/** Opt-in, bounded phrase memory: pairs of explicit adjacent Chinese choices only. */
final class Phrases {
 final SharedPreferences store;
 static final int LIMIT=256;
 private Map<String,List<String>> lookup;
 private String lastText="",lastKey="",lastAbbr="";
 private long lastTime;
 Phrases(SharedPreferences store){this.store=store;}
 void boundary(){lastText=lastKey=lastAbbr="";lastTime=0;}
 void restart(){boundary();lookup=null;}
 // Match each Han character against its actual spelling (including polyphonic alternatives).
 static String initials(Engine e,String word,String raw,int wi,int start){
  if(wi==word.length())return start==raw.length()?"":null;
  for(int end=Math.min(start+6,raw.length()-(word.length()-wi-1));end>start;end--){
   int p=e.find(raw.substring(start,end));if(p<0)continue;
   int n=e.u(p++);
   for(int j=0;j<n;j++){
    if(e.u(p+1)==3&&e.word(p).charAt(0)==word.charAt(wi)){
     String rest=initials(e,word,raw,wi+1,end);
     if(rest!=null)return raw.charAt(start)+rest;break;
    }
    p+=2+e.u(p+1);
   }
  }return null;
 }
 void observe(Engine e,Engine.Option o,long now){
  if(o.fix||o.text.length()>5||!o.text.matches("[一-龥]+")){boundary();return;}
  String abbr=initials(e,o.text,o.code,0,0);
  if(abbr==null){boundary();return;}
  int size=lastText.length()+o.text.length();
  if(!lastText.isEmpty()&&now>=lastTime&&now-lastTime<10000&&size<=8&&!lastText.equals(o.text)){
   String name=lastText+o.text;
   String key=name+":"+lastKey+o.code+":"+lastAbbr+abbr+":"+lastKey+abbr+":"+lastAbbr+o.code;
   int count=store.getInt(key,0);
   Map<String,?> all=store.getAll();
   if(count==0&&all.size()>=LIMIT){
    String victim=null;int low=Integer.MAX_VALUE;
    for(Map.Entry<String,?> entry:all.entrySet()){
     int v=entry.getValue() instanceof Integer?(Integer)entry.getValue():0;
     if(v<low){low=v;victim=entry.getKey();if(v<=1)break;}
    }
    if(victim!=null)store.edit().remove(victim).apply();
   }
   if(count>0||store.getAll().size()<LIMIT){store.edit().putInt(key,Math.min(count+1,100)).apply();lookup=null;}
  }
  lastKey=o.code;lastText=o.text;lastAbbr=abbr;lastTime=now;
 }
 void suggest(List<Engine.Option> set,String raw){
  if(lookup==null){
   lookup=new HashMap<>();Map<String,?> data=store.getAll();
   List<String> rows=new ArrayList<>();
   for(Map.Entry<String,?> entry:data.entrySet())if(entry.getValue() instanceof Integer)rows.add(entry.getKey());
   Collections.sort(rows);
   rows.sort((a,b)->Integer.compare((Integer)data.get(b),(Integer)data.get(a)));
   for(String k:rows){if((Integer)data.get(k)<2)continue;
    String[] fields=k.split(":");for(int i=1;i<fields.length;i++){
     List<String> names=lookup.computeIfAbsent(fields[i],unused->new ArrayList<>());
     if(!names.contains(fields[0])&&names.size()<4)names.add(fields[0]);
    }
   }
  }
  List<String> names=lookup.get(raw);if(names==null)return;
  int at=0;for(String s:names){set.removeIf(o->o.text.equals(s)&&o.used==raw.length());set.add(at++,new Engine.Option(s,raw,false,raw.length()));}
 }
}
