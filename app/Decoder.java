package app.suixin.mist;
import java.util.*;

/** Small N-best decoder over the existing word index. No network or editor reads. */
final class Decoder {
 static final String[] RULES={"in / ing","en / eng","an / ang","z / zh","c / ch","s / sh","n / l","f / h"};
 private static final Map<String,String> TERMS=new HashMap<>();
 static {
  for(String t:("GitHub GitLab Git GPT ChatGPT DeepSeek OpenAI Gemini Claude Anthropic Antigravity DeepMind NotebookLM Grok xAI Llama Mistral Qwen Kimi Doubao Cursor Windsurf Copilot Ollama vLLM HuggingFace Perplexity NVIDIA Codex AI LLM AGI AIGC MCP RAG LoRA Sora PyTorch ONNX Android APK App Wi-Fi iOS iPhone iPad macOS Windows Linux Ubuntu HarmonyOS "+
    "Python Java Kotlin Swift Flutter JavaScript TypeScript Golang Rust Node React NextJS Vue HTML CSS SQL JSON XML YAML HTTP HTTPS API SDK IDE CLI USB NFC VPN URL DNS SSH CPU GPU RAM SSD PC PDF ZIP MP3 MP4 PNG JPG GIF "+
    "Docker Kubernetes Chrome Google Microsoft Edge Word Excel PPT Office QQ WeChat Bilibili Steam Minecraft Bluetooth AirPods MacBook VSCode ADB Root Pro Max Plus UI UX Bug OK Hello World Test AndroidStudio Telegram YouTube TikTok").split(" ")){
   TERMS.put(t.replace("-","").toLowerCase(Locale.ROOT),t);
  }
 }
 static String term(String s){return TERMS.get(s);}
 static final class Path {
  final String text; final int cost;
  Path(String s,int score){text=s;cost=score;}
 }
 static void offer(ArrayList<Path> paths,String text,int cost){
  if(paths.size()==3&&cost>=paths.get(2).cost)return;
  for(int i=0;i<paths.size();i++)if(paths.get(i).text.equals(text)){
   if(paths.get(i).cost<=cost)return;paths.remove(i);break;
  }
  int at=0;while(at<paths.size()&&paths.get(at).cost<=cost)at++;
  paths.add(at,new Path(text,cost));if(paths.size()>3)paths.remove(3);
 }
 static int context(String s){
  // Only apply a bonus at a left context boundary, not to every isolated homophone.
  if(s.startsWith("去吃晚饭")||s.startsWith("想吃晚饭")||s.startsWith("刚吃完饭")||s.startsWith("我好想你"))return -65;
  if(s.startsWith("用AI")||s.startsWith("学AI")||s.startsWith("AI模型")||s.startsWith("AI助手"))return -80;
  return 0;
 }
 static List<Path> best(Engine e,String input,boolean mix){
  int n=input.length();ArrayList<ArrayList<Path>> rows=new ArrayList<>(n+1);
  for(int i=0;i<=n;i++)rows.add(new ArrayList<>(3));
  rows.get(n).add(new Path("",0));
  for(int i=n-1;i>=0;i--){
   ArrayList<Path> row=rows.get(i);
   for(int j=Math.min(n,i+32);j>i;j--){
    ArrayList<Path> suffixes=rows.get(j);if(suffixes.isEmpty())continue;
    String k=input.substring(i,j);int p=e.find(k);
    String technical=mix&&k.length()>1?term(k):null;
    if(technical!=null){
     int price=k.length()==2?175:65;
     if(k.equals("ai")&&i>=4&&input.regionMatches(i-4,"yong",0,4))price=25;
     for(Path tail:suffixes)offer(row,technical+tail.text,price+tail.cost);
    }
    if(p<0)continue;
    int count=Math.min(3,e.u(p++));
    for(int q=0;q<count;q++){
     int price=300-e.u(p)+(k.length()==1?70:0)+q*6;
     String w=e.word(p);p+=2+e.u(p+1);
     for(Path tail:suffixes){String full=w+tail.text;offer(row,full,price+tail.cost+context(full));}
    }
   }
  }return rows.get(0);
 }
 static void fuzzy(Engine e,Engine.Choices out,String raw,int mask){
  if(mask==0||raw.length()>25)return;
  ArrayDeque<String> queue=new ArrayDeque<>();
  ArrayDeque<Integer> depths=new ArrayDeque<>();
  HashSet<String> seen=new HashSet<>();
  queue.add(raw);depths.add(0);seen.add(raw);
  int found=0,probes=0;
  while(!queue.isEmpty()&&found<10&&probes<48){
   String cur=queue.poll();int depth=depths.poll();
   if(depth>=2)continue;
   for(int r=0;r<RULES.length&&found<10&&probes<48;r++){
    if((mask&(1<<r))==0)continue;
    String[] pair=RULES[r].split(" / ");
    for(int i=0;i<cur.length()&&found<10&&probes<48;i++){
     int side=cur.startsWith(pair[1],i)?1:cur.startsWith(pair[0],i)?0:-1;if(side<0)continue;
     int end=i+pair[side].length();
     if(r>=3&&(end==cur.length()||"aeiouv".indexOf(cur.charAt(end))<0))continue;
     String alt=cur.substring(0,i)+pair[1-side]+cur.substring(end);
     if(!seen.add(alt))continue;
     probes++;
     int p=e.find(alt);if(p<0)p=e.find("+"+alt);
     if(p>=0){
      int count=Math.min(3,e.u(p++));
      for(int j=0;j<count;j++){
       out.add(new Engine.Option(e.word(p),raw,false,raw.length()));p+=2+e.u(p+1);found++;
      }
     }else if(alt.length()>=5&&found<4){
      String sent=e.sentence(alt);
      if(sent!=null){out.add(new Engine.Option(sent,raw,false,raw.length()));found++;}
     }
     if(depth+1<2) {queue.add(alt);depths.add(depth+1);}
    }
   }
  }
 }
}
