package app.suixin.mist;
import java.util.*;import java.io.*;
public class Regression {
 static int total;
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);total++;System.out.println("PASS "+what);}
 public static void main(String[] args)throws Exception{
  Engine e=new Engine(new FileInputStream("assets/words.bin"));
  for(char c='a';c<='z';c++){
   String key=String.valueOf(c);List<Engine.Option> single=e.query(key,key,true);
   check(single.size()>=12&&single.get(5).text.equals(key)&&single.get(6).text.equals(key.toUpperCase(Locale.ROOT))&&single.stream().allMatch(v->v.used==1&&v.code.equals(key)&&!v.fix),"single "+key);
  }
  List<Engine.Option> one=e.query("g","g",false);
  check(one.get(0).text.equals("个")&&one.get(1).text.equals("给"),"g defaults");
  Personal user=new Personal(new android.content.Context());user.reset(false,"portrait");
  user.accept(one.get(1),Collections.singletonList(null));user.reorder(one,"g");check(one.get(0).text.equals("给"),"g personal rank");
  user.reset(true,"portrait");one=e.query("g","g",true);user.reorder(one,"g");check(one.get(0).text.equals("个"),"g sensitive rank hidden");
  for(String code:new String[]{"guo","gong","gg","gpt"})check(e.query(code,code,true).stream().noneMatch(v->v.used==1&&v.text.equals("个")),"no single leak: "+code);
  for(String item:"nihao:你好 nh:你好 ta:他 shurufa:输入法 woxihuanni:我喜欢你 bangwokanyixia:帮我看一下 wojintianxiangquchaoshimaidongxi:我今天想去超市买东西 nv:女 github:GitHub".split(" ")){
   String[] t=item.split(":");check(e.query(t[0],t[0],true).get(0).text.equals(t[1]),item);
  }
  for(String item:"nhao:你好 piny:拼音 zhongg:中国 zguo:中国 shuruf:输入法 shouj:手机 niha:你好 woxh:我喜欢".split(" ")){
   String[] t=item.split(":");Engine.Option first=e.query(t[0],t[0],false).get(0);
   check(first.text.equals(t[1])&&!first.fix&&first.code.equals(t[0])&&first.used==t[0].length(),"mixed "+item);
  }
  List<Engine.Option> ping=e.query("pingy","pingy",true);
  check(ping.stream().filter(o->o.used==5&&!o.fix&&o.text.length()==2).count()>=6,"pingy multiple complete words");
  check(ping.stream().limit(5).anyMatch(o->o.text.equals("评语")),"pingy 评语");
  check(ping.stream().limit(3).anyMatch(o->o.fix&&o.text.equals("拼音")),"pingy nasal alternative");
  check(ping.stream().anyMatch(o->o.used==4&&o.text.equals("平")),"pingy leave y after 平");
  Personal student=new Personal(new android.content.Context());student.reset(false,"portrait");
  student.accept(ping.stream().filter(o->o.text.equals("评语")).findFirst().get(),Arrays.asList(null,null,null,null,null));
  student.reorder(ping,"pingy");check(ping.get(0).text.equals("评语"),"mixed learning");
  for(String item:"nihso:你好 nihaoo:你好 nihoa:你好 zenmeyagn:怎么样".split(" ")){
   String[] t=item.split(":");check(e.query(t[0],t[0],true).stream().anyMatch(o->o.fix&&o.text.equals(t[1])),item);
  }
  check(e.query("nihso","nihso",false).stream().noneMatch(o->o.fix),"correction disabled");
  check(e.query("nihaozzz","nihaozzz",false).stream().anyMatch(o->o.used==5&&o.text.equals("你好")),"partial selection");
  Touch t=new Touch();Touch.Hit hit=new Touch.Hit('s',-.96,0);
  for(int i=0;i<29;i++){t.confirm(new Touch.Hit('s',.3,0),'s');t.confirm(new Touch.Hit('a',.4,0),'a');}
  check(t.suggest(hit)=='s',"warmup");t.confirm(new Touch.Hit('s',.3,0),'s');t.confirm(new Touch.Hit('a',.4,0),'a');
  check(t.suggest(hit)=='a',"learned boundary");check(t.suggest(new Touch.Hit('s',.1,0))=='s',"central tap stable");
  Personal p=new Personal(new android.content.Context());p.reset(false,"portrait");
  Engine.Option o=new Engine.Option("她","ta",false,2);List<Touch.Hit> hits=Arrays.asList(new Touch.Hit('t',0,0),new Touch.Hit('a',0,0));
  p.accept(o,hits);List<Engine.Option> opts=e.query("ta","ta",true);p.reorder(opts,"ta");check(opts.get(0).text.equals("她"),"personal rank");
  p.reset(false,"landscape");check(p.touch.s[0].n==0,"orientation separation");p.reset(false,"portrait");check(p.touch.s[0].n==1,"sample persisted");
  p.reset(true,"portrait");p.accept(o,hits);check(p.touch.s[0].n==0&&p.rank.getInt("ta:她",0)==1&&p.links.isEmpty(),"private suppresses all learning");
  p.reset(false,"portrait");p.rank.put("@ta:她",Personal.day()-31);check(p.weight(o)==0,"decay");p.forget(o);check(p.rank.isEmpty(),"forget");
  p.settings.put("link",true);Engine.Option b=new Engine.Option("好","hao",false,3);
  for(int i=0;i<2;i++){p.accept(o,hits);p.accept(b,Arrays.asList(null,null,null));}p.accept(o,hits);check(p.next().equals("好"),"next word");
  p.settings.put("learn",false);check(p.next().isEmpty(),"hidden suggestions");
  for(String item:"gpt:GPT app:App apk:APK android:Android wifi:Wi-Fi yonggpt:用GPT shiyongchatgpt:使用ChatGPT bangwokanyixiagithub:帮我看一下GitHub wohaoxiangni:我好想你 womenjintianquchiwanfan:我们今天去吃晚饭".split(" ")){
   String[] term=item.split(":");check(e.query(term[0],term[0],true).get(0).text.equals(term[1]),"v04 "+item);
  }
  check(e.query("ai","ai",true).get(0).text.equals("爱")&&e.query("ai","ai",true).stream().anyMatch(x->x.text.equals("AI")),"ambiguous English and Chinese");
  check(e.query("yongai","yongai",true).stream().anyMatch(x->x.text.equals("用AI")),"short mixed text");
  check(e.query("yonggpt","yonggpt",true,0,false).stream().noneMatch(x->x.text.equals("用GPT")),"English overlay disabled");
  check(e.query("wohaoxiangni","wohaoxiangni",true).stream().anyMatch(x->x.text.equals("我好像你")),"N-best alternatives");
  String[] fuzzyCases={"pingyin:拼音","fen:风","lan:浪","zongguo:中国","ci:吃","si:是","nan:蓝","fei:黑"};
  for(int i=0;i<fuzzyCases.length;i++){
   String[] f=fuzzyCases[i].split(":");List<Engine.Option> vals=e.query(f[0],f[0],false,1<<i,true);
   check(vals.stream().anyMatch(x->!x.fix&&x.text.equals(f[1])&&x.code.equals(f[0])),"fuzzy "+Decoder.RULES[i]);
  }
  Personal trained=new Personal(new android.content.Context());trained.reset(false,"portrait");
  for(int i=0;i<2;i++){
   List<Engine.Option> choices=e.query("pingy","pingy",true);trained.reorder(choices,"pingy");
   Engine.Option fix=choices.stream().filter(x->x.text.equals("拼音")).findFirst().get();
   trained.confirm(e,fix,"pingy",Collections.nCopies(5,null),100L*i);
  }
  List<Engine.Option> ranked=e.query("pingy","pingy",true);trained.reorder(ranked,"pingy");
  check(!ranked.get(0).fix&&ranked.get(0).text.equals("拼音"),"pingy corrected choice promoted after two confirmations");
  trained.forget(ranked.get(0));ranked=e.query("pingy","pingy",true);trained.reorder(ranked,"pingy");check(!ranked.get(0).text.equals("拼音"),"correction forgetting");
  trained.pins.edit().putString("pingy","评语").apply();trained.reorder(ranked,"pingy");check(ranked.get(0).text.equals("评语"),"pinned first");
  trained.reset(true,"private");ranked=e.query("pingy","pingy",true);trained.reorder(ranked,"pingy");check(!ranked.get(0).text.equals("评语"),"pins private");
  trained.reset(false,"portrait");trained.pins.edit().remove("pingy").apply();
  check(e.query("woxiangshiyongai","woxiangshiyongai",true).get(0).text.equals("我想使用AI"),"AI in Chinese context");
  Engine.Option left=new Engine.Option("随心","suixin",false,6),right=new Engine.Option("输入法","shurufa",false,7);
  trained.confirm(e,left,left.code,Collections.nCopies(6,null),30);trained.confirm(e,right,right.code,Collections.nCopies(7,null),60);
  check(trained.phrases.store.getAll().isEmpty(),"phrase collection defaults off");trained.settings.put("compose",true);
  trained.confirm(e,left,left.code,Collections.nCopies(6,null),1000);trained.boundary();trained.confirm(e,right,right.code,Collections.nCopies(7,null),1100);
  check(trained.phrases.store.getAll().isEmpty(),"boundary between fields");
  for(int i=0;i<2;i++){
   trained.boundary();trained.confirm(e,left,left.code,Collections.nCopies(6,null),1500+i*1000);trained.confirm(e,right,right.code,Collections.nCopies(7,null),2000+i*1000);
   List<Engine.Option> learned=new ArrayList<>();trained.reorder(learned,"sxsrf");check(i==0?learned.isEmpty():!learned.isEmpty(),"phrase threshold "+(i+1));
  }
  for(String k:"suixinshurufa sxsrf suixinsrf sxshurufa".split(" ")){
   List<Engine.Option> learned=new ArrayList<>();trained.reorder(learned,k);check(learned.get(0).text.equals("随心输入法"),"phrase code "+k);
  }
  trained.reset(true,"portrait");List<Engine.Option> hidden=new ArrayList<>();trained.reorder(hidden,"sxsrf");check(hidden.isEmpty(),"hide phrases in private fields");
  Reselect undo=new Reselect(left,"suixin",Collections.nCopies(6,null),5,100);
  check(undo.valid(7,7,null,"随心",500),"reselect exact");
  check(!undo.valid(8,8,null,"随心",500)&&!undo.valid(7,7,null,"随性",500)&&!undo.valid(7,7,"选区","随心",500)&&!undo.valid(7,7,null,"随心",8100),"reselect rejects stale/moved/changed/selected");
  // v0.6.5+ checks: non-blank fallback, bidirectional nasal, 3-letter/mixed/sentence repair, multi-fuzzy, Touch.near bounds
  English enDict=new English(new FileInputStream("assets/en.bin"));
  e.attach(enDict);
  check(!Touch.near('A','B')&&!Touch.near('1','2'),"Touch.near rejects non-lowercase");
  for(String k:new String[]{"vv","ii","uu","hi","shruf","pniy","hoa","xei","gie","zhon","zzzzz","fghj","translate"}){
   check(!e.query(k,k,true).isEmpty(),"never blank: "+k);
  }
  for(String item:"hoa:好 xei:写 gie:给 shruf:输入法 pniy:拼音 zhogg:中国 penyou:朋友 mintian:明天 fanfa:方法 dianyin:电影 womne:我们 jintina:今天 mingtina:明天 zhonggou:中国 zaijina:再见 jintiantianqihoa:今天天气好 woxiangquchifna:我想去吃饭 mingtianqushagnban:明天去上班".split(" ")){
   String[] kv=item.split(":");
   check(e.query(kv[0],kv[0],true).stream().anyMatch(x->x.fix&&x.text.equals(kv[1])),"enhanced fix "+item);
  }
  check(e.query("womne","womne",true).get(0).text.equals("我们"),"womne promotes 我们");
  check(e.query("jintina","jintina",true).get(0).text.equals("今天"),"jintina promotes 今天");
  check(e.query("sisi","sisi",false,1<<5,true).stream().anyMatch(x->x.text.equals("试试")||x.text.equals("事实")),"multi-syllable fuzzy s/sh");
  check(e.query("cangceng","cangceng",false,(1<<4)|(1<<1),true).stream().anyMatch(x->x.text.equals("长城")),"multi-syllable fuzzy c/ch + en/eng");
  check(e.query("translate","translate",true).stream().anyMatch(x->x.text.equals("translate")&&!x.hint.isEmpty()),"mixed mode English dict + translation");
  check(e.query("apple","apple",true).stream().anyMatch(x->x.text.equals("apple")&&x.hint.contains("苹果")),"mixed mode apple + translation");
  Random r=new Random(26);for(int i=0;i<500;i++){
   StringBuilder s=new StringBuilder();int n=r.nextInt(48)+1;while(n-->0)s.append((char)('a'+r.nextInt(26)));
   List<Engine.Option> randOpts=e.query(s.toString(),s.toString(),true);
   if(randOpts.isEmpty())throw new AssertionError("empty candidates for "+s);
   for(Engine.Option opt:randOpts)if(opt.used<1||opt.used>s.length()||opt.text.isEmpty())throw new AssertionError();
  }check(true,"500 random sequences (all non-empty)");System.out.println(total+" checks");
 }
}
