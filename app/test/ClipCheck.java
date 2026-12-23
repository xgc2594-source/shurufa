package app.suixin.mist;
public class ClipCheck {
 public static void main(String[] args){
  Clips c=new Clips();for(int i=0;i<25;i++)c.remember("片段"+i);
  if(c.rows.size()!=20||!c.rows.getLast().equals("片段5"))throw new AssertionError();
  c.remember("片段6");if(!c.rows.getFirst().equals("片段6")||c.rows.size()!=20)throw new AssertionError();
  c.rows.clear();for(String s:new String[]{"验证码","001234","密码","sk-demo","Password","  ",new String(new char[4097])})c.remember(s);
  if(!c.rows.isEmpty())throw new AssertionError();
  String multi="中文\n第二行";c.remember(multi);if(!c.rows.getFirst().equals(multi)||!Clips.preview(multi).equals("中文 第二行"))throw new AssertionError();
  String prefix=new String(new char[95]).replace('\0','a');if(!Clips.preview(prefix+"😀").equals(prefix+"…"))throw new AssertionError();
  System.out.println("PASS clipboard bounds, dedup, filtering, multiline, Unicode preview");
 }
}
