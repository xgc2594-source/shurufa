package app.suixin.mist;
import java.util.*;
/** Successful explicit pastes only. No disk or clipboard listener. */
final class Clips {
 static final int LIMIT=20;
 final LinkedList<String> rows=new LinkedList<>();
 static boolean hasFourDigits(String s){
  int run=0;
  for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c>='0'&&c<='9'){if(++run>=4)return true;}else run=0;}
  return false;
 }
 static boolean privateText(String s){
  return s.length()>4096||s.trim().isEmpty()||hasFourDigits(s)||s.contains("验证码")||s.contains("密码")||s.contains("sk-")||s.toLowerCase(Locale.ROOT).contains("password");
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
