package app.suixin.mist;
import android.content.SharedPreferences;
import java.util.*;

/** Custom offline English wordbook: multi-format importer, curated one-click packs, and live sorted index. */
final class Wordbook {
 static final String STORE = "en_custom", VER_KEY = "enCustomVer";
 static final int LIMIT = 5000;

 static final String[] PACK_NAMES = {
  "AI 与大模型词表",
  "编程开发与云服务词表",
  "职场办公与常用缩写",
  "科研学术与论文词汇"
 };
 static final String[] PACK_DESCS = {
  "Anthropic、Antigravity、Claude、Gemini、MCP、RAG、LLM 等 85+ AI 高频词",
  "TypeScript、Rust、Docker、Kubernetes、PostgreSQL、OAuth、Next.js 等 70+ 开发词",
  "ASAP、FYI、BTW、LGTM、OKR、KPI、SaaS、MVP、Milestone 等 50+ 职场词",
  "Abstract、Ablation、Baseline、Convergence、ArXiv、BibTeX 等 45+ 学术词"
 };
 static final String[] PACK_DATA = {
  "Anthropic\tAI安全公司\nAntigravity\tAI编程助手\nClaude\tAI助手\nSonnet\tClaude中杯模型\nOpus\tClaude旗舰模型\nHaiku\tClaude轻量模型\n"
   + "OpenAI\t人工智能\nChatGPT\tAI对话\nDeepSeek\t深度求索\nGemini\t谷歌AI\nDeepMind\t谷歌深度思维\nNotebookLM\tAI笔记助手\n"
   + "Grok\txAI对话模型\nxAI\t马斯克AI\nLlama\t开源大模型\nMistral\t开源大模型\nQwen\t通义千问\nKimi\t月之暗面AI\n"
   + "Doubao\t豆包AI\nWenxin\t文心一言\nHunyuan\t腾讯混元\nZhipu\t智谱AI\nGLM\t智谱模型\nMiniMax\t稀宇AI\n"
   + "Cursor\tAI编辑器\nWindsurf\tAI编辑器\nCopilot\tAI编程助手\nDevin\tAI程序员\nCline\tAI编程插件\nAider\t命令行AI编程\n"
   + "Dify\tAI应用平台\nCoze\t扣子AI平台\nHuggingFace\t开源模型社区\nOllama\t本地大模型\nvLLM\t大模型推理引擎\nComfyUI\t生图工作流\n"
   + "LangChain\tAI开发框架\nLlamaIndex\t知识库框架\nPerplexity\tAI搜索引擎\nOpenRouter\t模型聚合路由\nGroq\t高速AI推理\nReplicate\t模型云平台\n"
   + "Midjourney\tAI绘图工具\nSora\tAI视频生成\nFlux\tAI生图模型\nRunway\tAI视频工具\nSuno\tAI音乐生成\nWhisper\t语音识别模型\n"
   + "MCP\t模型上下文协议\nRAG\t检索增强生成\nLLM\t大语言模型\nAGI\t通用人工智能\nAIGC\tAI生成内容\nLoRA\t低秩微调\n"
   + "RLHF\t人类反馈强化\nCoT\t思维链推理\nMoE\t混合专家架构\nASR\t语音识别\nTTS\t语音合成\nOCR\t文字识别\nNLP\t自然语言处理\n"
   + "PyTorch\t深度学习框架\nTensorFlow\t机器学习框架\nONNX\t开放模型格式\nCUDA\t英伟达计算\nNVIDIA\t英伟达\nSherpa\t语音识别框架\n"
   + "Transformer\t变换器架构\ntokenizer\t分词器\nembedding\t向量嵌入\nfinetune\t模型微调\npretrain\t预训练\nquantization\t量化压缩\n"
   + "inference\t模型推理\nbenchmark\t基准测试\nhallucination\t模型幻觉\nmultimodal\t多模态\nreasoning\t逻辑推理\nagentic\t智能体化\n"
   + "subagent\t子智能体\nsandbox\t沙盒环境\nguardrail\t安全护栏\nstreaming\t流式输出\nlatency\t响应延迟\nthroughput\t吞吐量\n"
   + "dataset\t数据集\ndistillation\t模型蒸馏\nvector\t向量\nsemantic\t语义的\nrerank\t重排序\nartifact\t产物/工件\n"
   + "SystemPrompt\t系统提示词\nToolUse\t工具调用\nFunctionCall\t函数调用\nVibeCoding\t氛围编程\nPromptEngineering\t提示工程\n",

  "TypeScript\t类型脚本\nJavaScript\t脚本语言\nPython\t编程语言\nKotlin\t编程语言\nGolang\tGo语言\nRust\t系统编程语言\n"
   + "Swift\t苹果编程语言\nFlutter\t跨端框架\nReact\t前端框架\nNext.js\tReact全栈框架\nVue\t前端框架\nAngular\t前端框架\n"
   + "Svelte\t前端框架\nTailwind\t原子CSS框架\nVite\t前端构建工具\nWebpack\t前端打包工具\nESLint\t代码检查工具\nPrettier\t代码格式化\n"
   + "Gradle\t安卓构建工具\nMaven\tJava构建工具\nCargo\tRust包管理\nHomebrew\tMac包管理\nDocker\t容器工具\nKubernetes\t容器编排\n"
   + "Terraform\t基础设施编排\nNginx\t反向代理服务\nRedis\t内存数据库\nPostgreSQL\t关系数据库\nPostgres\t开源数据库\nMongoDB\t文档数据库\n"
   + "SQLite\t轻量数据库\nMySQL\t关系数据库\nFirebase\t谷歌后端云\nSupabase\t开源后端云\nCloudflare\t边缘网络云\nVercel\t前端托管云\n"
   + "GitHub\t代码托管\nGitLab\t代码平台\nGraphQL\t图查询接口\ngRPC\t远程过程调用\nWebSocket\t双向长连接\nRESTful\t接口风格\n"
   + "OAuth\t开放授权\nJWT\t令牌鉴权\nwebhook\t网络钩子\nregex\t正则表达式\nMarkdown\t标记文档\nLaTeX\t论文排版\n"
   + "Playwright\t自动化测试\npytest\tPython测试\nJUnit\tJava单元测试\nNeovim\t终端编辑器\nVim\t命令行编辑器\ntmux\t终端复用器\n"
   + "Bash\t命令行脚本\nZsh\t终端外壳\nPowerShell\t微软命令行\nIntelliJ\tJava开发工具\nTermux\t安卓终端\nMagisk\t安卓面具\n"
   + "Shizuku\t安卓授权服务\nRime\t中州韵输入法\nFcitx\t小企鹅输入法\nGboard\t谷歌输入法\nmicroservice\t微服务\nserverless\t无服务器\n"
   + "DevOps\t开发运维一体\ntelemetry\t遥测监控\nobservability\t可观测性\nCLI\t命令行工具\nGUI\t图形界面\nTUI\t终端界面\nWASM\t网页汇编\n",

  "ASAP\t尽快\nFYI\t供参考\nBTW\t顺便说一下\nLGTM\t看起来不错\nTBD\t待定\nETA\t预计时间\n"
   + "KPI\t关键指标\nOKR\t目标关键成果\nROI\t投资回报率\nB2B\t企业对企业\nB2C\t企业对个人\nSaaS\t云端软件服务\n"
   + "MVP\t最小可行产品\nPOC\t概念验证\nPRD\t产品需求文档\nRFC\t意见征求稿\nSLA\t服务等级协议\nSOP\t标准作业流程\n"
   + "CEO\t首席执行官\nCTO\t首席技术官\nCFO\t首席财务官\nCOO\t首席运营官\nPM\t产品经理\nQA\t质量测试\n"
   + "HR\t人力资源\nPR\t拉取请求/公关\nFAQ\t常见问题\nTODO\t待办事项\nWIP\t进行中\nEOD\t下班前\nOOO\t休假不在\n"
   + "sync\t同步对齐\nfollowup\t跟进\nbrainstorm\t头脑风暴\nstandup\t每日站会\nretrospective\t复盘总结\ndeliverable\t交付物\n"
   + "milestone\t里程碑\nonboarding\t入职/引导\nstakeholder\t利益相关方\nroadmap\t路线图\nagenda\t议程\nalignment\t目标对齐\n"
   + "escalate\t升级上报\nactionable\t可落地的\nbandwidth\t精力/带宽\nkickoff\t启动会\nping\t联系提醒\nfeedback\t反馈意见\nworkflow\t工作流\n",

  "abstract\t摘要\nmethodology\t方法论\nhypothesis\t假设\nexperiment\t实验\nevaluation\t评估\nbaseline\t基线模型\n"
   + "ablation\t消融实验\nconvergence\t收敛\noptimization\t优化\ngradient\t梯度\nbackpropagation\t反向传播\nregularization\t正则化\n"
   + "overfitting\t过拟合\nunderfitting\t欠拟合\ngeneralization\t泛化能力\nvariance\t方差\ncovariance\t协方差\nBayesian\t贝叶斯\n"
   + "stochastic\t随机的\nheuristic\t启发式的\nasymptotic\t渐近的\ntheorem\t定理\nlemma\t引理\ncorollary\t推论\n"
   + "empirical\t实证的\nquantitative\t定量的\nqualitative\t定性的\nparadigm\t范式\ntaxonomy\t分类体系\nreproducibility\t可复现性\n"
   + "citation\t引用\nappendix\t附录\nmanuscript\t手稿/论文\npreprint\t预印本\nArXiv\t论文预印本库\nBibTeX\t参考文献格式\n"
   + "DOI\t数字对象标识\nPeerReview\t同行评审\nSOTA\t当前最优\nPerplexity\t困惑度\nEntropy\t熵\nMatrix\t矩阵\nTensor\t张量\nHyperparameter\t超参数\n"
 };

 static final class Entry {
  final String key, word, zh;
  Entry(String key, String word, String zh) { this.key = key; this.word = word; this.zh = zh; }
 }

 static final class ImportResult {
  final int added, updated, skipped;
  final boolean capped;
  ImportResult(int added, int updated, int skipped, boolean capped) {
   this.added = added; this.updated = updated; this.skipped = skipped; this.capped = capped;
  }
  int total() { return added + updated; }
 }

 static final class Index {
  static final Index EMPTY = new Index(new String[0], new String[0], new String[0], new int[0]);
  final String[] keys, words, zh;
  final int[] masks;
  Index(String[] keys, String[] words, String[] zh, int[] masks) {
   this.keys = keys; this.words = words; this.zh = zh; this.masks = masks;
  }
  int size() { return keys.length; }
  int findExact(String q) {
   int lo = 0, hi = keys.length - 1;
   while (lo <= hi) {
    int mid = (lo + hi) >>> 1;
    int cmp = keys[mid].compareTo(q);
    if (cmp < 0) lo = mid + 1;
    else if (cmp > 0) hi = mid - 1;
    else return mid;
   }
   return -1;
  }
  int lowerBound(String prefix) {
   int lo = 0, hi = keys.length;
   while (lo < hi) {
    int mid = (lo + hi) >>> 1;
    if (keys[mid].compareTo(prefix) < 0) lo = mid + 1;
    else hi = mid;
   }
   return lo;
  }
 }

 static String normalizeKey(String word) {
  if (word == null) return "";
  StringBuilder sb = new StringBuilder(word.length());
  for (int i = 0; i < word.length(); i++) {
   char c = word.charAt(i);
   if (c >= 'A' && c <= 'Z') sb.append((char) (c + 32));
   else if (c >= 'a' && c <= 'z') sb.append(c);
  }
  return sb.toString();
 }

 static String stripQuotes(String s) {
  s = s.trim();
  if (s.length() >= 2 && ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'")))) {
   return s.substring(1, s.length() - 1).trim();
  }
  return s;
 }

 static boolean hasHan(String s) {
  for (int i = 0; i < s.length(); i++) {
   char c = s.charAt(i);
   if (c >= 0x4E00 && c <= 0x9FFF) return true;
  }
  return false;
 }

 static boolean isValidWord(String word) {
  if (word == null) return false;
  int len = word.length();
  if (len < 2 || len > 36) return false;
  int letters = 0;
  for (int i = 0; i < len; i++) {
   char c = word.charAt(i);
   boolean alpha = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
   boolean digit = c >= '0' && c <= '9';
   boolean punct = c == '-' || c == '.' || c == '\'' || c == '+' || c == '_';
   if (!alpha && !digit && !punct) return false;
   if (alpha) letters++;
  }
  return letters >= 2 && letters <= 32;
 }

 static String cleanZh(String zh) {
  if (zh == null) return "";
  String s = stripQuotes(zh).replace('\t', ' ').replace('\r', ' ').replace('\n', ' ').trim();
  if (s.length() > 24) s = s.substring(0, 24);
  return s;
 }

 static boolean isHeaderRow(String w, String zh) {
  String lw = w.toLowerCase(Locale.ROOT), lz = zh.toLowerCase(Locale.ROOT);
  return (lw.equals("word") || lw.equals("term") || lw.equals("english") || lw.equals("key"))
   && (lz.equals("translation") || lz.equals("meaning") || lz.equals("chinese") || lz.equals("zh") || lz.equals("翻译") || lz.equals("释义") || lz.equals("中文"));
 }

 static Entry makeEntry(String rawWord, String rawZh) {
  String w = stripQuotes(rawWord);
  if (!isValidWord(w)) return null;
  String k = normalizeKey(w);
  if (k.length() < 2 || k.length() > 32) return null;
  String z = cleanZh(rawZh);
  if (isHeaderRow(w, z)) return null;
  return new Entry(k, w, z);
 }

 static List<Entry> parse(String text) {
  List<Entry> out = new ArrayList<>();
  if (text == null || text.isEmpty()) return out;
  if (text.charAt(0) == '\uFEFF') text = text.substring(1);
  String[] lines = text.split("\\r?\\n");
  for (String rawLine : lines) {
   String line = rawLine.trim();
   if (line.isEmpty() || line.startsWith("#") || line.startsWith("//") || line.startsWith(";")) continue;

   // 1. Tab-separated (TSV): word\tzh or word\tphonetic\tzh
   int tab = line.indexOf('\t');
   if (tab > 0) {
    String[] cols = line.split("\\t+");
    String w = cols[0];
    String z = cols.length > 1 ? cols[1] : "";
    if (cols.length >= 3 && !hasHan(z)) {
     for (int i = 2; i < cols.length; i++) {
      if (hasHan(cols[i])) { z = cols[i]; break; }
     }
    }
    Entry e = makeEntry(w, z);
    if (e != null) out.add(e);
    continue;
   }

   // 2. Comma/semicolon separated list of bare words on one line (e.g. "Anthropic, Antigravity, Cursor")
   if (!hasHan(line) && (line.indexOf(',') >= 0 || line.indexOf('，') >= 0 || line.indexOf(';') >= 0 || line.indexOf('；') >= 0)) {
    String[] parts = line.split("[,，;；]+");
    if (parts.length == 2 && isHeaderRow(stripQuotes(parts[0]), stripQuotes(parts[1]))) continue;
    boolean allWords = parts.length >= 2;
    for (String p : parts) {
     String t = stripQuotes(p);
     if (!t.isEmpty() && !isValidWord(t)) { allWords = false; break; }
    }
    if (allWords) {
     for (String p : parts) {
      Entry e = makeEntry(p, "");
      if (e != null) out.add(e);
     }
     continue;
    }
   }

   // 3. Explicit key-value delimiters: comma, colon, equals, spaced dash
   String w = null, z = "";
   int comma = line.indexOf(',');
   if (comma < 0) comma = line.indexOf('，');
   if (comma > 0) {
    w = line.substring(0, comma);
    z = line.substring(comma + 1);
   } else {
    int sep = -1, sepLen = 1;
    for (String d : new String[]{"：", ":", "=", " - ", " — ", " – "}) {
     int idx = line.indexOf(d);
     if (idx > 0 && (sep < 0 || idx < sep)) { sep = idx; sepLen = d.length(); }
    }
    if (sep > 0) {
     w = line.substring(0, sep);
     z = line.substring(sep + sepLen);
    } else {
     int sp = line.indexOf(' ');
     if (sp > 0) {
      w = line.substring(0, sp);
      z = line.substring(sp + 1);
     } else {
      w = line;
      z = "";
     }
    }
   }
   Entry e = makeEntry(w, z);
   if (e != null) out.add(e);
  }
  return out;
 }

 static void bumpVersion(SharedPreferences prefs) {
  if (prefs == null) return;
  prefs.edit().putLong(VER_KEY, prefs.getLong(VER_KEY, 0L) + 1L).apply();
 }

 static String encode(String word, String zh) {
  return zh.isEmpty() ? word : (word + "\t" + zh);
 }

 static String decodeWord(String stored, String fallbackKey) {
  if (stored == null || stored.isEmpty()) return fallbackKey;
  int t = stored.indexOf('\t');
  return t >= 0 ? stored.substring(0, t) : stored;
 }

 static String decodeZh(String stored) {
  if (stored == null || stored.isEmpty()) return "";
  int t = stored.indexOf('\t');
  return t >= 0 ? stored.substring(t + 1) : "";
 }

 static ImportResult importEntries(SharedPreferences store, SharedPreferences prefs, List<Entry> entries) {
  if (store == null || entries == null || entries.isEmpty()) return new ImportResult(0, 0, 0, false);
  Map<String, ?> existing = store.getAll();
  int currentCount = existing.size();
  int added = 0, updated = 0, skipped = 0;
  boolean capped = false;
  SharedPreferences.Editor edit = store.edit();
  HashSet<String> addedKeys = new HashSet<>();
  for (Entry e : entries) {
   boolean exists = existing.containsKey(e.key) || addedKeys.contains(e.key);
   if (!exists && currentCount >= LIMIT) {
    capped = true;
    skipped++;
    continue;
   }
   String prevVal = existing.get(e.key) instanceof String ? (String) existing.get(e.key) : null;
   String zh = !e.zh.isEmpty() ? e.zh : decodeZh(prevVal);
   String encoded = encode(e.word, zh);
   if (exists && encoded.equals(prevVal)) {
    skipped++;
    continue;
   }
   edit.putString(e.key, encoded);
   if (exists) {
    updated++;
   } else {
    added++;
    currentCount++;
    addedKeys.add(e.key);
   }
  }
  if (added > 0 || updated > 0) {
   edit.apply();
   bumpVersion(prefs);
  }
  return new ImportResult(added, updated, skipped, capped);
 }

 static ImportResult importText(SharedPreferences store, SharedPreferences prefs, String text) {
  return importEntries(store, prefs, parse(text));
 }

 static ImportResult importPack(SharedPreferences store, SharedPreferences prefs, int packIndex) {
  if (packIndex == -1) {
   StringBuilder all = new StringBuilder();
   for (String p : PACK_DATA) all.append(p).append('\n');
   return importText(store, prefs, all.toString());
  }
  if (packIndex < 0 || packIndex >= PACK_DATA.length) return new ImportResult(0, 0, 0, false);
  return importText(store, prefs, PACK_DATA[packIndex]);
 }

 static boolean putOne(SharedPreferences store, SharedPreferences prefs, String word, String zh) {
  Entry e = makeEntry(word, zh);
  if (e == null) return false;
  ImportResult res = importEntries(store, prefs, Collections.singletonList(e));
  return res.total() > 0 || store.contains(e.key);
 }

 static void removeOne(SharedPreferences store, SharedPreferences prefs, String key) {
  if (store == null || key == null) return;
  store.edit().remove(key).apply();
  bumpVersion(prefs);
 }

 static void clearAll(SharedPreferences store, SharedPreferences prefs) {
  if (store == null) return;
  store.edit().clear().apply();
  bumpVersion(prefs);
 }

 static int count(SharedPreferences store) {
  return store == null ? 0 : store.getAll().size();
 }

 static String exportText(SharedPreferences store) {
  if (store == null) return "";
  Map<String, ?> all = store.getAll();
  if (all.isEmpty()) return "";
  List<String> keys = new ArrayList<>(all.keySet());
  Collections.sort(keys);
  StringBuilder sb = new StringBuilder();
  for (String k : keys) {
   Object v = all.get(k);
   if (!(v instanceof String)) continue;
   String s = (String) v;
   String w = decodeWord(s, k), z = decodeZh(s);
   sb.append(w);
   if (!z.isEmpty()) sb.append('\t').append(z);
   sb.append('\n');
  }
  return sb.toString();
 }

 static Index load(SharedPreferences store) {
  if (store == null) return Index.EMPTY;
  Map<String, ?> all = store.getAll();
  if (all.isEmpty()) return Index.EMPTY;
  List<Entry> list = new ArrayList<>(all.size());
  for (Map.Entry<String, ?> kv : all.entrySet()) {
   if (!(kv.getValue() instanceof String)) continue;
   String k = normalizeKey(kv.getKey());
   if (k.length() < 2 || k.length() > 32) continue;
   String raw = (String) kv.getValue();
   String w = decodeWord(raw, k);
   String z = decodeZh(raw);
   list.add(new Entry(k, w, z));
  }
  if (list.isEmpty()) return Index.EMPTY;
  list.sort((a, b) -> a.key.compareTo(b.key));
  int n = list.size();
  String[] keys = new String[n], words = new String[n], zh = new String[n];
  int[] masks = new int[n];
  for (int i = 0; i < n; i++) {
   Entry e = list.get(i);
   keys[i] = e.key;
   words[i] = e.word;
   zh[i] = e.zh;
   masks[i] = English.letterMask(e.key);
  }
  return new Index(keys, words, zh, masks);
 }
}
