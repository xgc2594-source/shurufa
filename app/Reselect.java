package app.suixin.mist;
import java.util.*;

/** One in-memory edit. A pending candidate isn't trained until kept. */
final class Reselect {
 static final long WINDOW=8000;
 final Engine.Option choice;
 final String raw;
 final List<Touch.Hit> hits;
 final int end;
 final long time;
 Reselect(Engine.Option o,String typed,List<Touch.Hit> samples,int cursor,long now){
  choice=o;raw=typed;hits=new ArrayList<>(samples);end=cursor<0?-1:cursor+o.text.length();time=now;
 }
 boolean valid(int start,int stop,CharSequence selected,CharSequence before,long now){
  return end>=0&&start==end&&stop==end&&now>=time&&now-time<WINDOW&&
    (selected==null||selected.length()==0)&&before!=null&&choice.text.contentEquals(before);
 }
}
