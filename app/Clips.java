package app.suixin.mist;
import java.util.*;
/** Successful explicit pastes only. No disk or clipboard listener. */
final class Clips {
 static final int LIMIT=20;
 final LinkedList<String> rows=new LinkedList<>();
 static boolean privateText(String s){
  return s.length()>4096||s.trim().isEmpty()||s.matches("(?s).*[0-9]{4,}.*")||s.contains("验证码")||s.contains("密码")||s.contains("sk-")||s.toLowerCase(Locale.ROOT).contains("password");
 }
 void remember(String s){
  if(privateText(s))return;
  rows.remove(s);rows.addFirst(s);if(rows.size()>LIMIT)rows.removeLast();
 }
 static String preview(String s){
  int end=Math.min(s.length(),96);if(end<s.length()&&Character.isHighSurrogate(s.charAt(end-1)))end--;
  return s.substring(0,end).replace('\n',' ').replace('\r',' ').replace('\t',' ')+(end<s.length()?"…":"");
 }
}
