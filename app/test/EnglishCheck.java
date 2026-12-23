package app.suixin.mist;
import java.io.*;
import java.util.*;

public class EnglishCheck {
 static int total;
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);total++;System.out.println("PASS "+what);}
 static boolean hasWord(List<Engine.Option> list,String word,int limit){
  for(int i=0;i<Math.min(limit,list.size());i++)if(list.get(i).text.equalsIgnoreCase(word))return true;
  return false;
 }
 static boolean hasFix(List<Engine.Option> list,String word,int limit){
  for(int i=0;i<Math.min(limit,list.size());i++)if(list.get(i).fix&&list.get(i).text.equalsIgnoreCase(word))return true;
  return false;
 }
 public static void main(String[] args)throws Exception{
  English en=new English(new FileInputStream("assets/en.bin"));
  check(en.keys.length>=18000&&en.bigrams.size()>=100,"dictionary loaded: "+en.keys.length+" words");
  for(int i=0;i<en.keys.length;i++){
   if(en.zh[i].isEmpty())throw new AssertionError("missing zh for "+en.keys[i]);
   if(en.keys[i].length()==1&&!en.keys[i].equals("a")&&!en.keys[i].equals("i"))throw new AssertionError("stray 1-letter entry: "+en.keys[i]);
  }
  check(true,"all entries have Chinese translations and clean 1-letter table");

  // 1. First-letter prediction + Chinese translation
  for(char c='a';c<='z';c++){
   String s=String.valueOf(c);
   List<Engine.Option> res=en.query(s,s,true,null,12);
   check(res.size()>=5&&res.stream().allMatch(o->!o.hint.isEmpty()&&o.used==1),"first letter "+s);
  }
  List<Engine.Option> tRes=en.query("t","t",true,null,12);
  check(tRes.get(0).text.equals("the")&&!tRes.get(0).hint.isEmpty(),"t -> the first (no stray T)");
  List<Engine.Option> hRes=en.query("h","h",true,null,12);
  check(hRes.get(0).text.equals("hello")&&hRes.get(0).hint.contains("你好"),"h -> hello[你好]");

  // 2. Prefix completion + Chinese translation
  List<Engine.Option> appRes=en.query("app","app",true,null,10);
  check(appRes.get(0).text.equals("App")&&hasWord(appRes,"apple",4)&&hasWord(appRes,"application",5)&&hasWord(appRes,"apply",6),"prefix app");
  List<Engine.Option> traRes=en.query("tra","tra",true,null,10);
  check(hasWord(traRes,"translate",3)&&hasWord(traRes,"translation",5),"prefix tra");

  // 3. Subsequence / abbreviation matching (first + later letters)
  for(String item:"bcs:because msg:message pwd:password kbrd:keyboard tmrw:tomorrow cmpt:computer trns:translate mgmt:management ppl:people".split(" ")){
   String[] kv=item.split(":");
   List<Engine.Option> res=en.query(kv[0],kv[0],true,null,10);
   check(hasWord(res,kv[1],4),"subseq "+item);
  }

  // 4. Later-letter / suffix / compound association
  check(hasWord(en.query("board","board",true,null,10),"keyboard",6),"later-letters board -> keyboard");
  check(hasWord(en.query("ware","ware",true,null,10),"software",6),"later-letters ware -> software");
  check(hasWord(en.query("phone","phone",true,null,10),"iPhone",6)||hasWord(en.query("phone","phone",true,null,10),"smartphone",6),"later-letters phone -> smartphone/iPhone");
  check(hasWord(en.query("load","load",true,null,10),"download",6),"later-letters load -> download");
  check(hasWord(en.query("tion","tion",true,null,10),"information",6)||hasWord(en.query("tion","tion",true,null,10),"translation",6),"later-letters tion");
  check(hasWord(en.query("ment","ment",true,null,12),"management",3)&&hasWord(en.query("ment","ment",true,null,12),"comment",12),"later-letters ment -> management & comment");

  // 5. Spell correction (transposition, deletion, doubled, adjacent key, 2-edit, prefix-typo)
  for(String item:"helo:hello wrold:world teh:the aple:apple recieve:receive becuase:because definately:definitely seperate:separate tomorow:tomorrow enviroment:environment keybaord:keyboard langauge:language heklo:hello gppd:good beut:beautiful trnas:translate keyba:keyboard".split(" ")){
   String[] kv=item.split(":");
   List<Engine.Option> res=en.query(kv[0],kv[0],true,null,10);
   check(hasFix(res,kv[1],4)||hasWord(res,kv[1],4),"correct "+item);
  }
  check(en.query("helo","helo",false,null,10).stream().noneMatch(o->o.fix),"English correction disabled");
  check(hasFix(en.query("gppd","good",true,null,8),"good",2),"English spatial suggestion");

  // 6. Casing preservation
  check(en.query("Hello","Hello",true,null,6).get(0).text.equals("Hello"),"Title Case preserved");
  check(en.query("APPLE","APPLE",true,null,6).get(0).text.equals("APPLE"),"ALL CAPS preserved");
  check(en.query("github","github",true,null,6).get(0).text.equals("GitHub"),"Brand casing GitHub");
  check(en.query("wifi","wifi",true,null,6).get(0).text.equals("Wi-Fi"),"Brand casing Wi-Fi");

  // 7. Next-word bigram associations & context-boosted prefix
  check(hasWord(en.nextWords("good",6),"morning",2),"bigram good -> morning");
  check(hasWord(en.nextWords("thank",6),"you",1),"bigram thank -> you");
  check(hasWord(en.nextWords("pull",6),"request",1),"bigram pull -> request");
  check(hasWord(en.nextWords("machine",6),"learning",1),"bigram machine -> learning");
  List<Engine.Option> ctx=en.query("m","m",true,"good",8);
  check(ctx.get(0).text.equals("morning"),"context boost good + m -> morning #1");

  // 8. Personal learning on long English words (> 6 chars) without crash
  Personal user=new Personal(new android.content.Context());user.reset(false,"portrait");
  List<Engine.Option> ap=en.query("app","app",true,null,10);
  Engine.Option appLong=ap.stream().filter(o->o.text.equals("application")).findFirst().get();
  user.confirm(null,appLong,"app",Arrays.asList(new Touch.Hit('a',0,0),new Touch.Hit('p',0,0),new Touch.Hit('p',0,0)),100);
  user.reorder(ap,"app");
  check(ap.get(0).text.equals("application")&&!ap.get(0).hint.isEmpty(),"English personal rank & hint preserved");

  // 9. Built-in modern AI vocabulary, translations, prefix/subseq/later-letter/correction & bigrams
  List<Engine.Option> antPref=en.query("ant","ant",true,null,10);
  check(hasWord(antPref,"Anthropic",6)&&hasWord(antPref,"Antigravity",6),"prefix ant -> Anthropic & Antigravity");
  List<Engine.Option> anthExact=en.query("anthropic","anthropic",true,null,6);
  check(anthExact.get(0).text.equals("Anthropic")&&anthExact.get(0).hint.contains("AI"),"exact Anthropic + zh");
  List<Engine.Option> agExact=en.query("antigravity","antigravity",true,null,6);
  check(agExact.get(0).text.equals("Antigravity")&&agExact.get(0).hint.contains("AI"),"exact Antigravity + zh");
  check(hasWord(en.query("antg","antg",true,null,10),"Antigravity",4),"subseq antg -> Antigravity");
  check(hasWord(en.query("gravity","gravity",true,null,10),"Antigravity",6),"later-letters gravity -> Antigravity");
  check(hasWord(en.query("antropic","antropic",true,null,8),"Anthropic",2),"missing-letter antropic -> Anthropic");
  check(hasWord(en.query("antigravty","antigravty",true,null,8),"Antigravity",2),"missing-letter antigravty -> Antigravity");
  check(hasFix(en.query("anthorpic","anthorpic",true,null,8),"Anthropic",2),"typo anthorpic -> ≈Anthropic");
  check(hasFix(en.query("antigrvaity","antigrvaity",true,null,8),"Antigravity",2),"typo antigrvaity -> ≈Antigravity");
  for(String ai:"claude:Claude gemini:Gemini deepseek:DeepSeek ollama:Ollama mcp:MCP rag:RAG llm:LLM qwen:Qwen kimi:Kimi huggingface:HuggingFace perplexity:Perplexity pytorch:PyTorch onnx:ONNX notebooklm:NotebookLM deepmind:DeepMind".split(" ")){
   String[] kv=ai.split(":");
   List<Engine.Option> res=en.query(kv[0],kv[0],true,null,5);
   check(res.get(0).text.equals(kv[1])&&!res.get(0).hint.isEmpty(),"built-in AI term "+kv[1]);
  }
  check(hasWord(en.nextWords("anthropic",6),"Claude",2),"bigram anthropic -> Claude");
  check(hasWord(en.nextWords("antigravity",6),"agent",2),"bigram antigravity -> agent");
  check(hasWord(en.nextWords("ai",6),"agent",2),"bigram ai -> agent");

  // 10. Custom Wordbook: multi-format import, preset packs, live sync, custom override, typo fix, export & clear
  android.content.Context mockCtx=new android.content.Context();
  android.content.SharedPreferences prefs=mockCtx.getSharedPreferences("prefs",0);
  android.content.SharedPreferences store=mockCtx.getSharedPreferences(Wordbook.STORE,0);
  String sampleImport="\uFEFF# comment line\n// another comment\nword,translation\n"
   +"MyAgentX\t我的专属智能体\n"
   +"FooBarTool\t/fuː/\t音标三列词\n"
   +"PromptKit,提示词工具包\n"
   +"NanoLLM:微型大模型\n"
   +"HyperFlow = 超流引擎\n"
   +"FastSync - 极速同步\n"
   +"CloudMesh 云网格\n"
   +"AlphaOne, BetaTwo, GammaThree\n"
   +"Anthropic\t我的自定义翻译\n";
  Wordbook.ImportResult ir=Wordbook.importText(store,prefs,sampleImport);
  check(ir.added==11&&ir.updated==0,"wordbook multi-format import count="+ir.added);
  en.syncCustom(store,prefs);
  check(en.query("myagentx","myagentx",true,null,6).get(0).text.equals("MyAgentX")&&en.query("myagentx","myagentx",true,null,6).get(0).hint.equals("我的专属智能体"),"custom exact TSV");
  check(en.query("foobartool","foobartool",true,null,6).get(0).hint.equals("音标三列词"),"custom 3-col phonetic TSV");
  check(en.query("promptkit","promptkit",true,null,6).get(0).hint.equals("提示词工具包"),"custom CSV");
  check(en.query("nanollm","nanollm",true,null,6).get(0).hint.equals("微型大模型"),"custom colon");
  check(en.query("hyperflow","hyperflow",true,null,6).get(0).hint.equals("超流引擎"),"custom equals");
  check(en.query("fastsync","fastsync",true,null,6).get(0).hint.equals("极速同步"),"custom dash");
  check(en.query("cloudmesh","cloudmesh",true,null,6).get(0).hint.equals("云网格"),"custom space");
  check(en.query("alphaone","alphaone",true,null,6).get(0).text.equals("AlphaOne")&&en.query("alphaone","alphaone",true,null,6).get(0).hint.equals("自定义词"),"custom comma bare list");
  check(en.query("anthropic","anthropic",true,null,6).get(0).hint.equals("我的自定义翻译"),"custom overrides built-in zh");
  check(hasWord(en.query("myag","myag",true,null,8),"MyAgentX",3),"custom prefix completion");
  check(hasWord(en.query("agentx","agentx",true,null,8),"MyAgentX",6),"custom later-letters contains");
  check(hasFix(en.query("myagnetx","myagnetx",true,null,8),"MyAgentX",3),"custom spell correction");
  String exported=Wordbook.exportText(store);
  check(exported.contains("MyAgentX\t我的专属智能体")&&exported.contains("PromptKit\t提示词工具包"),"wordbook export text");
  Wordbook.removeOne(store,prefs,"anthropic");
  en.syncCustom(store,prefs);
  check(en.query("anthropic","anthropic",true,null,6).get(0).hint.equals("AI安全公司"),"remove custom restores built-in");
  Wordbook.ImportResult packRes=Wordbook.importPack(store,prefs,-1);
  check(packRes.added>=200,"import all 4 preset packs: "+packRes.added);
  en.syncCustom(store,prefs);
  check(hasWord(en.query("vibe","vibe",true,null,8),"VibeCoding",4),"preset AI pack VibeCoding live");
  Wordbook.clearAll(store,prefs);
  en.syncCustom(store,prefs);
  check(Wordbook.count(store)==0&&en.custom.size()==0,"wordbook clearAll & live sync");

  // 11. Never-blank guarantee on random gibberish
  check(!en.query("fghjkl","fghjkl",true,null,8).isEmpty(),"gibberish fallback non-empty");
  Random r=new Random(42);
  for(int i=0;i<300;i++){
   StringBuilder sb=new StringBuilder();int n=r.nextInt(14)+1;
   while(n-->0)sb.append((char)('a'+r.nextInt(26)));
   List<Engine.Option> res=en.query(sb.toString(),sb.toString(),true,null,10);
   if(res.isEmpty())throw new AssertionError("blank English candidates for "+sb);
   for(Engine.Option o:res)if(o.text.isEmpty()||o.used!=sb.length())throw new AssertionError("invalid opt for "+sb);
  }
  check(true,"300 random English sequences non-empty");
  System.out.println(total+" English checks");
 }
}
