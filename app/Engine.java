package app.suixin.mist;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Immutable, memory-bounded lookup table. No word objects retained on startup. */
final class Engine {
 final byte[] b;
 final int[] offsets;
 volatile English englishDict;
 void attach(English dict){englishDict=dict;}

 static byte[] readAll(InputStream src)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream(Math.max(4096,src.available()));
  byte[] buf=new byte[16384];int n;
  while((n=src.read(buf))>0)out.write(buf,0,n);
  return out.toByteArray();
 }

 Engine(InputStream src)throws IOException{
  byte[] data=readAll(src);
  if(data.length<4)throw new IOException("word data");
  b=data;int count=new DataInputStream(new ByteArrayInputStream(b)).readInt();
  if(count<0||count>b.length)throw new IOException("word data");
  offsets=new int[count];int p=4;
  try{
   for(int i=0;i<count;i++){
    offsets[i]=p;p+=1+u(p);int size=u(p++);
    for(int j=0;j<size;j++)p+=2+u(p+1);
   }
  }catch(ArrayIndexOutOfBoundsException ex){throw new IOException("word data",ex);}
  if(p!=b.length)throw new IOException("word data");
 }
 int u(int i){return b[i]&255;}
 int find(String text){
  int l=0,r=offsets.length-1,len=text.length();
  while(l<=r){int m=(l+r)>>>1,p=offsets[m],n=u(p++),dif=0;
   for(int i=0;i<Math.min(len,n)&&dif==0;i++)dif=text.charAt(i)-u(p+i);
   if(dif==0)dif=len-n;
   if(dif<0)r=m-1;else if(dif>0)l=m+1;else return p+n;
  }return -1;
 }
 String word(int p){return new String(b,p+2,u(p+1),StandardCharsets.UTF_8);}
 static class Option {
  final String text,code,hint;final boolean fix; final int used;
  Option(String text,String code,boolean fix,int used){this(text,code,fix,used,"");}
  Option(String text,String code,boolean fix,int used,String hint){this.text=text;this.code=code;this.fix=fix;this.used=used;this.hint=hint==null?"":hint;}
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
 void complete(Choices out,String raw){complete(out,raw,raw.length());}
 void complete(Choices out,String raw,int used){
  int n=raw.length(),start=lower(raw),end=lower(raw+"{");
  int span=end-start;
  if(span<=0)return;
  int step=span>2200?Math.max(1,span/1600):1;
  int maxMiss=span>1400?3:5;
  int[] top=new int[12],score=new int[12];Arrays.fill(score,Integer.MIN_VALUE);
  for(int i=start;i<end;i+=step){
   int p=offsets[i],len=u(p),missing=len-n;
   if(missing<1||missing>maxMiss)continue;
   p+=len+1;int size=Math.min(4,u(p++));
   for(int j=0;j<size;j++){
    int value=u(p)-missing*10;
    if(value>score[11]&&u(p+1)>=6){int at=11;
     while(at>0&&value>score[at-1]){score[at]=score[at-1];top[at]=top[at-1];at--;}
     score[at]=value;top[at]=p;
    }p+=2+u(p+1);
   }
  }
  int added=0;
  for(int p:top)if(p>0){out.add(new Option(word(p),raw,false,used));added++;}
  if(added<3&&n>=3){
   String mp="+"+raw;int ms=lower(mp),me=lower(mp+"{");
   if(me>ms&&me-ms<=600){
    int[] mtop=new int[6],mscore=new int[6];Arrays.fill(mscore,Integer.MIN_VALUE);
    for(int i=ms;i<me;i++){
     int p=offsets[i],len=u(p),missing=len-mp.length();
     if(missing<1||missing>3)continue;
     p+=len+1;int size=Math.min(2,u(p++));
     for(int j=0;j<size;j++){
      int value=u(p)-missing*12;
      if(value>mscore[5]&&u(p+1)>=6){int at=5;
       while(at>0&&value>mscore[at-1]){mscore[at]=mscore[at-1];mtop[at]=mtop[at-1];at--;}
       mscore[at]=value;mtop[at]=p;
      }p+=2+u(p+1);
     }
    }
    for(int p:mtop)if(p>0)out.add(new Option(word(p),raw,false,used));
   }
  }
 }
 // Bidirectional optional alternate for common front/back nasal confusion (in/ing, en/eng, an/ang); keep exact matches first.
 void nasal(Choices out,String raw){
  int bestScore1=0,bestScore2=0;String k1=null,k2=null;int p1=-1,p2=-1;
  for(int i=1;i<raw.length();i++){
   String k=null;
   if(i>=2&&raw.charAt(i)=='g'&&raw.charAt(i-1)=='n'&&"aei".indexOf(raw.charAt(i-2))>=0){
    k=raw.substring(0,i)+raw.substring(i+1);
   }else if(raw.charAt(i)=='n'&&"aei".indexOf(raw.charAt(i-1))>=0&&(i+1==raw.length()||raw.charAt(i+1)!='g')){
    k=raw.substring(0,i+1)+"g"+raw.substring(i+1);
   }
   if(k==null)continue;
   int p=find(k);if(p<0)p=find("+"+k);
   if(p>=0&&u(p+2)>=6){
    int sc=u(p+1);
    if(sc>bestScore1){bestScore2=bestScore1;k2=k1;p2=p1;bestScore1=sc;k1=k;p1=p;}
    else if(sc>bestScore2&&!k.equals(k1)){bestScore2=sc;k2=k;p2=p;}
   }
  }
  if(p1>=0)out.add(new Option(word(p1+1),k1,true,raw.length()));
  if(p2>=0)out.add(new Option(word(p2+1),k2,true,raw.length()));
 }
 static final class Sentence {
  final String text;final int cost;
  Sentence(String t,int c){text=t;cost=c;}
 }
 Sentence sentenceScored(String code){
  int n=code.length();int[] best=new int[n+1];String[] out=new String[n+1];out[n]="";
  for(int i=n-1;i>=0;i--){best[i]=Integer.MAX_VALUE;
   for(int j=Math.min(i+32,n);j>i;j--){if(out[j]==null)continue;
    int p=find(code.substring(i,j));if(p<0)continue;
    int cost=best[j]+300-u(p+1)+(j-i==1?70:0);
    if(cost<best[i]){best[i]=cost;out[i]=word(p+1)+out[j];}
   }
  }return out[0]==null?null:new Sentence(out[0],best[0]);
 }
 String sentence(String code){Sentence s=sentenceScored(code);return s==null?null:s.text;}
 static final class FixEntry {
  final String key;final int score,penalty;final boolean mixed;
  FixEntry(String k,int s,int pen,boolean m){key=k;score=s;penalty=pen;mixed=m;}
 }
 static final class FixList {
  final ArrayList<FixEntry> items=new ArrayList<>(4);
  void tryIt(Engine engine,String k,int penalty,boolean allowMixed){
   int p=engine.find(k);boolean isMix=false;
   if(p<0&&allowMixed&&k.length()>=4){p=engine.find("+"+k);if(p>=0){isMix=true;penalty+=14;}}
   if(p<0)return;
   int rank=engine.u(p+1)-penalty;
   if(rank<=0)return;
   String lookupKey=isMix?"+"+k:k;
   for(int i=0;i<items.size();i++){
    if(items.get(i).key.equals(lookupKey)){
     if(rank<=items.get(i).score)return;
     items.remove(i);break;
    }
   }
   int at=0;while(at<items.size()&&items.get(at).score>=rank)at++;
   if(at<3){items.add(at,new FixEntry(lookupKey,rank,penalty,isMix));if(items.size()>3)items.remove(3);}
  }
 }
 List<FixEntry> repairs(String code){
  int n=code.length();if(n<3||n>20)return Collections.emptyList();
  FixList best=new FixList();boolean allowMix=n>=4;
  for(int i=0;i<n;i++){
   String a=code.substring(0,i),b=code.substring(i+1);char c=code.charAt(i);
   if(n>=4)best.tryIt(this,a+b,n==4?47:22,allowMix);
   else best.tryIt(this,a+b,58,false);
   if(i+1<n)best.tryIt(this,a+b.charAt(0)+c+b.substring(1),0,allowMix);
   for(char d='a';d<='z';d++){
    if(Touch.near(c,d))best.tryIt(this,a+d+b,n==3?18:6,allowMix);
    if(n>=4){
     best.tryIt(this,a+d+c+b,25,allowMix);
     if(i==n-1)best.tryIt(this,code+d,25,allowMix);
    }
   }
  }return best.items;
 }
 String repair(String code){List<FixEntry> list=repairs(code);return list.isEmpty()?null:list.get(0).key;}
 // Sentence-level typo repair for multi-word pinyin strings when whole-word lookup misses.
 Sentence repairSentence(String raw,int origCost){
  int n=raw.length();if(n<5||n>32)return null;
  boolean[] reachL=new boolean[n+1],reachR=new boolean[n+1];
  reachL[0]=true;
  for(int i=0;i<n;i++)if(reachL[i])for(int j=i+1;j<=Math.min(n,i+12);j++)if(find(raw.substring(i,j))>=0)reachL[j]=true;
  reachR[n]=true;
  for(int i=n-1;i>=0;i--)for(int j=i+1;j<=Math.min(n,i+12);j++)if(reachR[j]&&find(raw.substring(i,j))>=0){reachR[i]=true;break;}
  int lo=0,hi=n;
  if(!reachL[n]){
   int maxL=0,minR=n;
   for(int i=0;i<=n;i++){if(reachL[i])maxL=i;if(reachR[i]&&minR==n)minR=i;}
   lo=Math.max(0,Math.min(maxL,minR)-3);
   hi=Math.min(n,Math.max(maxL,minR)+3);
  }
  Sentence best=null;int bestCost=origCost==Integer.MAX_VALUE?Integer.MAX_VALUE:origCost-95;
  // Adjacent transpositions across failure window (fast: <= 31 probes)
  for(int i=lo;i<hi-1;i++){
   char c1=raw.charAt(i),c2=raw.charAt(i+1);if(c1==c2)continue;
   String alt=raw.substring(0,i)+c2+c1+raw.substring(i+2);
   Sentence s=sentenceScored(alt);
   if(s!=null&&s.cost<bestCost){bestCost=s.cost;best=s;}
  }
  // Only run deletions / adjacent substitutions / nasal edits inside a bounded failure window
  if(!reachL[n]&&hi-lo<=10){
   for(int i=lo;i<hi;i++){
    String a=raw.substring(0,i),b=raw.substring(i+1);char c=raw.charAt(i);
    Sentence del=sentenceScored(a+b);
    if(del!=null&&del.cost+24<bestCost){bestCost=del.cost+24;best=del;}
    for(char d='a';d<='z';d++){
     if(!Touch.near(c,d))continue;
     Sentence sub=sentenceScored(a+d+b);
     if(sub!=null&&sub.cost+12<bestCost){bestCost=sub.cost+12;best=sub;}
    }
    if(c=='n'&&i>0&&"aei".indexOf(raw.charAt(i-1))>=0&&(i+1==n||raw.charAt(i+1)!='g')){
     Sentence ins=sentenceScored(a+"ng"+b);
     if(ins!=null&&ins.cost+10<bestCost){bestCost=ins.cost+10;best=ins;}
    }
   }
  }
  return best;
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
  if(term!=null)set.add(new Option(term,raw,false,n,englishDict!=null&&englishDict.findExact(raw)>=0?englishDict.zh[englishDict.findExact(raw)]:""));
  words(set,raw,syllable?2:4,n,false);
  boolean mixed=n>=3&&find("+"+raw)>=0;
  if(mixed&&!syllable)words(set,"+"+raw,2,n,false);
  Decoder.fuzzy(this,set,raw,fuzzy);
  if(correct&&n>=4&&!syllable)nasal(set,raw);
  if(!raw.equals(spatial))words(set,spatial,2,n,true);
  if(syllable)words(set,raw,16,n,false);
  List<Decoder.Path> sentences=n>=5?Decoder.best(this,raw,english):Collections.emptyList();
  Sentence scoredWhole=sentences.isEmpty()?sentenceScored(raw):new Sentence(sentences.get(0).text,sentences.get(0).cost);
  int origCost=scoredWhole==null?Integer.MAX_VALUE:scoredWhole.cost;
  List<FixEntry> fixList=(correct&&exact<0)?repairs(raw):Collections.emptyList();
  // Promote high-confidence whole-word typo repair ahead of low-probability multi-syllable splits.
  if(correct&&exact<0&&!mixed&&!fixList.isEmpty()){
   FixEntry topFix=fixList.get(0);
   int fixWordCost=300-topFix.score+topFix.penalty*2;
   if(!topFix.mixed&&topFix.score>=150&&fixWordCost+110<origCost){
    words(set,topFix.key,2,n,true);
   }
  }
  boolean enExact=english&&englishDict!=null&&exact<0&&!mixed&&n>=3&&englishDict.findExact(raw)>=0;
  if(enExact&&origCost>220){
   int ei=englishDict.findExact(raw);
   if(englishDict.freq[ei]>=200)set.add(new Option(englishDict.words[ei],raw,false,n,englishDict.zh[ei]));
  }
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
  if(scoredWhole!=null)set.add(new Option(scoredWhole.text,raw,false,n));
  if(correct&&exact<0){
   for(FixEntry fx:fixList){
    String bare=fx.mixed?fx.key.substring(1):fx.key;
    if(!mixed||(!raw.startsWith(bare)&&u(find(fx.key)+2)>=6))words(set,fx.key,2,n,true);
   }
   if(n>=5&&!mixed&&!enExact){
    Sentence fixedSent=repairSentence(raw,origCost);
    if(fixedSent!=null&&fixedSent.cost<=n*58)set.add(new Option(fixedSent.text,raw,true,n));
   }
  }
  if(!spatial.equals(raw)){
   String alt=sentence(spatial);if(alt!=null)set.add(new Option(alt,spatial,true,n));
  }
  if(english&&englishDict!=null){
   englishDict.augmentChinese(set,raw,exact>=0,!set.isEmpty(),correct);
  }
  int blocks=0,firstLength=0;
  for(int i=Math.min(n-1,20);i>0&&blocks<3;i--){String sub=raw.substring(0,i);
   if(find(sub)>=0){if(firstLength==0)firstLength=i;words(set,sub,4,i,false);blocks++;}
   else if(blocks==0&&i>=2&&find("+"+sub)>=0){words(set,"+"+sub,3,i,false);blocks++;}
   else if(blocks==0&&i>=2&&find("~"+sub)>=0){words(set,"~"+sub,3,i,false);blocks++;}
  }
  words(set,raw,64,n,false);words(set,"~"+raw,24,n,false);
  if(mixed)words(set,"+"+raw,24,n,false);
  if(firstLength>0)words(set,raw.substring(0,firstLength),24,firstLength,false);
  // Guarantee candidate bar is never blank for any non-empty input.
  if(set.isEmpty()){
   for(int i=n-1;i>=2&&set.isEmpty();i--)complete(set,raw.substring(0,i),i);
   if(set.isEmpty()){
    int idx=raw.charAt(0)-'a';
    if(idx>=0&&idx<26){
     String chars=INITIALS[idx];
     for(int j=0;j<Math.min(5,chars.length());j++)set.add(new Option(chars.substring(j,j+1),raw.substring(0,1),false,1));
    }
    set.add(new Option(raw,raw,false,n));
   }
  }
  return new ArrayList<>(set.values());
 }
}
