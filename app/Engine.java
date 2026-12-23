package app.suixin.mist;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Immutable, memory-bounded lookup table. No word objects retained on startup. */
final class Engine {
 final byte[] b;
 final int[] offsets;
 Engine(InputStream src)throws IOException{
  // Both AssetInputStream and FileInputStream expose the uncompressed bytes remaining.
  byte[] data=new byte[src.available()];new DataInputStream(src).readFully(data);
  if(src.read()!=-1)throw new IOException("unknown asset size");
  b=data;int count=new DataInputStream(new ByteArrayInputStream(b)).readInt();
  offsets=new int[count];int p=4;
  for(int i=0;i<count;i++){
   offsets[i]=p;p+=1+u(p);int size=u(p++);
   for(int j=0;j<size;j++)p+=2+u(p+1);
  }
  if(p!=b.length)throw new IOException("word data");
 }
 int u(int i){return b[i]&255;}
 int find(String text){
  int l=0,r=offsets.length-1,len=text.length();
  while(l<=r){int m=(l+r)>>>1,p=offsets[m],n=u(p++),dif=0;
   for(int i=0;i<Math.min(len,n)&&dif==0;i++)dif=text.charAt(i)-b[p+i];
   if(dif==0)dif=len-n;
   if(dif<0)r=m-1;else if(dif>0)l=m+1;else return p+n;
  }return -1;
 }
 String word(int p){return new String(b,p+2,u(p+1),StandardCharsets.UTF_8);}
 static class Option {
  final String text,code;final boolean fix; final int used;
  Option(String text,String code,boolean fix,int used){this.text=text;this.code=code;this.fix=fix;this.used=used;}
 }
 static final class Choices extends LinkedHashMap<String,Option>{
  void add(Option o){putIfAbsent(o.text+"/"+o.used,o);}
 }
 void words(Choices set,String key,int limit,int used,boolean fix){
  int p=find(key);if(p<0)return;
  int n=Math.min(limit,u(p++));for(int i=0;i<n;i++){
    set.add(new Option(word(p),(key.startsWith("~")||key.startsWith("+"))?key.substring(1):key,fix,used));p+=2+u(p+1);
  }
 }
 int lower(String key){
  int lo=0,hi=offsets.length;
  while(lo<hi){int mid=(lo+hi)>>>1,p=offsets[mid],len=u(p++),dif=0;
   for(int i=0;i<Math.min(len,key.length())&&dif==0;i++)dif=u(p+i)-key.charAt(i);
   if(dif==0)dif=len-key.length();if(dif<0)lo=mid+1;else hi=mid;
  }return lo;
 }
 // Rank incomplete last syllables by frequency and number of missing letters.
 void complete(Choices out,String raw){
  int n=raw.length(),start=lower(raw),end=lower(raw+"{");
  if(end-start>700)return;
  int[] top=new int[12],score=new int[12];
  for(int i=start;i<end;i++){
   int p=offsets[i],len=u(p),missing=len-n;
   if(missing<1||missing>5)continue;
   p+=len+1;int size=Math.min(4,u(p++));
   for(int j=0;j<size;j++){
    int value=u(p)-missing*10;
    if(value>score[11]&&u(p+1)>=6){int at=11;
     while(at>0&&value>score[at-1]){score[at]=score[at-1];top[at]=top[at-1];at--;}
     score[at]=value;top[at]=p;
    }p+=2+u(p+1);
   }
  }
  for(int p:top)if(p>0)out.add(new Option(word(p),raw,false,n));
 }
 // Optional alternate for common front/back nasal confusion; keep exact matches first.
 void nasal(Choices out,String raw){
  for(int i=2;i<raw.length();i++){
   if(raw.charAt(i)!='g'||raw.charAt(i-1)!='n'||"aei".indexOf(raw.charAt(i-2))<0)continue;
   String k=raw.substring(0,i)+raw.substring(i+1);
   int p=find(k);if(p<0)p=find("+"+k);
   if(p>=0&&u(p+2)>=6){out.add(new Option(word(p+1),k,true,raw.length()));return;}
  }
 }
 String sentence(String code){
  int n=code.length();int[] best=new int[n+1];String[] out=new String[n+1];out[n]="";
  for(int i=n-1;i>=0;i--){best[i]=Integer.MAX_VALUE;
   for(int j=Math.min(i+32,n);j>i;j--){if(out[j]==null)continue;
    int p=find(code.substring(i,j));if(p<0)continue;
    int cost=best[j]+300-u(p+1)+(j-i==1?70:0);
    if(cost<best[i]){best[i]=cost;out[i]=word(p+1)+out[j];}
   }
  }return out[0];
 }
 static class Fix {int score=0;String key;
  void tryIt(Engine engine,String k,int penalty){int p=engine.find(k);if(p<0)return;
   int rank=engine.u(p+1)-penalty;if(rank>score){score=rank;key=k;}}
 }
 String repair(String code){
  int n=code.length();if(n<4||n>18)return null;Fix best=new Fix();
  for(int i=0;i<n;i++){
   String a=code.substring(0,i),b=code.substring(i+1);char c=code.charAt(i);
   best.tryIt(this,a+b,n==4?47:22);
   if(i+1<n)best.tryIt(this,a+b.charAt(0)+c+b.substring(1),0);
   for(char d='a';d<='z';d++){
    if(Touch.near(c,d))best.tryIt(this,a+d+b,6);
    best.tryIt(this,a+d+c+b,25);
    if(i==n-1)best.tryIt(this,code+d,25);
   }
  }return best.key;
 }
 // Only for one-key composition. The first five slots are common Han characters;
 // i/u/v are optional shortcuts for ch/sh/zh, not spelling rewrites.
 static final String[] INITIALS={
  "啊阿爱按安哎唉昂奥案暗哀岸碍熬傲澳矮俺",
  "不吧把被别比本帮并半办白边部变报保包北步便表板",
  "才从次出吃长成错此查车处常草存差层穿超传城场程词",
  "的到都对大得等但点地多打带当动第道定电懂掉单东读店",
  "额呃饿恶俄二而儿耳恩诶鹅尔鄂",
  "发分放饭非方反份法房服飞费风烦否福付复翻副封粉负富",
  "个给过跟高更刚该搞哥干国工关感够改共贵各光管根怪果公赶供格狗歌挂故告",
  "好和还会很后回话哈或换黑号花喝行坏红海活欢盒火画户",
  "吃出车成常长差查处超传穿场城程陈迟充持初重唱朝楚",
  "就见家几加进叫觉将今接间经讲机记件金解交急结姐近",
  "看可开快块空口考靠课卡哭肯客款困酷科康苦恐宽况颗刻",
  "了来里啦两老连六路利聊留量类脸离力冷林理另流李累",
  "没吗嘛么买们明每面忙美妈慢名卖妹梦门目民米满猫马毛",
  "你呢那能哪年女内拿难弄牛男南乃您脑念宁娘暖奶闹耐",
  "哦噢喔偶欧藕鸥呕殴沤瓯耦讴怄",
  "怕跑平拍配朋票片陪旁胖品盘牌评碰拼排骗偏破篇派皮普",
  "去起前请钱其全情亲清气确切求轻强七期群区却且千青",
  "人让日如然认热入任肉忍容若仍软融绕惹荣乳燃瑞染仁",
  "是说上时啥谁事十所三少四死手收生送算神试实睡水思随",
  "他她它太天听同头挺条提图通谈体台特退套题腿疼停推甜",
  "是说上时事谁啥十少手收生试实睡水书身什师山市声社树",
  "这中只知真找着之种主住正站直重转张准值者周至支",
  "我为问完玩无外晚位往万网忘文王五味物稳未围望微温喂",
  "想小下现先行新谢些学写像心需笑信性西许习选喜向相",
  "有一要也用又以已于与因样月原应意远越约眼呀音友衣",
  "在这怎再做走真只知自最早找中总字正着作组坐"
 };
 void single(Choices out,String raw){
  int i=raw.charAt(0)-'a';if(i<0||i>=26)return;
  String chars=INITIALS[i];
  for(int j=0;j<chars.length();j++){
   if(j==5){out.add(new Option(raw,raw,false,1));out.add(new Option(raw.toUpperCase(Locale.ROOT),raw,false,1));}
   out.add(new Option(chars.substring(j,j+1),raw,false,1));
  }
 }
 List<Option> query(String raw,String spatial,boolean correct){
  return query(raw,spatial,correct,0,true);
 }
 List<Option> query(String raw,String spatial,boolean correct,int fuzzy,boolean english){
  int n=raw.length();Choices set=new Choices();if(n==0)return new ArrayList<>();
  if(n==1)single(set,raw);
  int exact=find(raw);
  boolean syllable=exact>=0&&u(exact+2)==3;
  String term=english?Decoder.term(raw):null;
  if(syllable)words(set,raw,1,n,false);
  if(term!=null)set.add(new Option(term,raw,false,n));
  words(set,raw,syllable?2:4,n,false);
  boolean mixed=n>=3&&find("+"+raw)>=0;
  if(mixed&&!syllable)words(set,"+"+raw,2,n,false);
  Decoder.fuzzy(this,set,raw,fuzzy);
  if(correct&&n>=4&&!syllable)nasal(set,raw);
  if(!raw.equals(spatial))words(set,spatial,2,n,true);
  if(syllable)words(set,raw,16,n,false);
  List<Decoder.Path> sentences=n>=5?Decoder.best(this,raw,english):Collections.emptyList();
  if(n>=7&&!sentences.isEmpty()&&exact<0&&!mixed){
   set.add(new Option(sentences.get(0).text,raw,false,n));
  }
  if(n>1)words(set,"~"+raw,4,n,false);
  if(mixed&&!syllable)words(set,"+"+raw,16,n,false);
  if(english&&n<7)for(Decoder.Path path:sentences){
   for(int i=0;i<path.text.length();i++)if(path.text.charAt(i)<128){set.add(new Option(path.text,raw,false,n));break;}
  }
  if(n>=7&&exact<0)for(Decoder.Path path:sentences)set.add(new Option(path.text,raw,false,n));
  if(n>=3&&n<=31)complete(set,raw);
  String whole=sentences.isEmpty()?sentence(raw):sentences.get(0).text;
  if(whole!=null)set.add(new Option(whole,raw,false,n));
  if(correct&&exact<0){String k=repair(raw);if(k!=null&&(!mixed||(!raw.startsWith(k)&&u(find(k)+2)>=6)))words(set,k,2,n,true);}
  if(!spatial.equals(raw)){
   String alt=sentence(spatial);if(alt!=null)set.add(new Option(alt,spatial,true,n));
  }
  int blocks=0,firstLength=0;
  for(int i=Math.min(n-1,20);i>0&&blocks<3;i--){String sub=raw.substring(0,i);
   if(find(sub)>=0){if(firstLength==0)firstLength=i;words(set,sub,4,i,false);blocks++;}
  }
  words(set,raw,64,n,false);words(set,"~"+raw,24,n,false);
  if(mixed)words(set,"+"+raw,24,n,false);
  if(firstLength>0)words(set,raw.substring(0,firstLength),24,firstLength,false);
  return new ArrayList<>(set.values());
 }
}
