package app.suixin.mist;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.widget.*;import android.view.*;import android.view.inputmethod.*;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;
public class Setup extends Activity {
 static final int REQ_IMPORT_EN=101;
 LinearLayout box;SharedPreferences settings,shortcuts,enCustom;
 Button speechChoice,enManageBtn;
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 void label(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(size>=17?0xffa4efdb:0xffc1d2df);v.setPadding(dp(6),dp(14),dp(6),dp(9));box.addView(v);}
 Button button(String s,View.OnClickListener l){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setOnClickListener(l);box.addView(b);return b;}
 void toggle(String id,String title,boolean initial){Switch v=new Switch(this);v.setText(title);v.setTextSize(15);v.setMinHeight(dp(47));v.setChecked(settings.getBoolean(id,initial));v.setOnCheckedChangeListener((a,b)->settings.edit().putBoolean(id,b).apply());box.addView(v);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void reset(String title,String... stores){button(title,v->new AlertDialog.Builder(this).setMessage(title+"？此操作不可撤销。").setNegativeButton("取消",null).setPositiveButton("确认",(d,i)->{for(String k:stores)getSharedPreferences(k,0).edit().clear().apply();toast("已清除");}).show());}
 void phrase(){
  LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(20),0,dp(20),0);
  EditText code=new EditText(this),value=new EditText(this);code.setHint("字母缩写，例如 dz");code.setSingleLine(true);value.setHint("要输入的短语，最长 60 字");form.addView(code);form.addView(value);
  new AlertDialog.Builder(this).setTitle("新建或覆盖短语").setView(form).setNegativeButton("取消",null).setPositiveButton("保存",(d,i)->{
   String k=code.getText().toString().trim().toLowerCase(Locale.ROOT),s=value.getText().toString().trim();if(!k.matches("[a-z]{1,18}")||s.length()<1||s.length()>60){toast("缩写限 1–18 个字母，短语限 1–60 字");return;}
   shortcuts.edit().putString(k,s).apply();toast("已保存："+k);
  }).show();
 }
 void manage(){String[] keys=shortcuts.getAll().keySet().toArray(new String[0]);Arrays.sort(keys);if(keys.length==0){toast("尚未添加短语");return;}
  new AlertDialog.Builder(this).setTitle("个人短语").setItems(keys,(d,i)->new AlertDialog.Builder(this).setTitle(keys[i]).setMessage(shortcuts.getString(keys[i],"")).setNegativeButton("返回",null).setPositiveButton("删除",(a,b)->shortcuts.edit().remove(keys[i]).apply()).show()).show();}
 void updateWordbookLabel(){
  if(enManageBtn!=null)enManageBtn.setText("管理自定义英文词表（当前 "+Wordbook.count(enCustom)+" 词）");
 }
 void showImportSummary(Wordbook.ImportResult r){
  updateWordbookLabel();
  if(r.total()==0){toast(r.capped?"词表已达上限（5000 词）":"未识别到新的有效英文词条");return;}
  String msg="已导入：新增 "+r.added+" 词"+(r.updated>0?"，更新 "+r.updated+" 词":"")+(r.capped?"（已达 5000 上限）":"");
  toast(msg);
 }
 void importPresetPack(){
  String[] items=new String[Wordbook.PACK_NAMES.length+1];
  for(int i=0;i<Wordbook.PACK_NAMES.length;i++)items[i]=Wordbook.PACK_NAMES[i]+"\n"+Wordbook.PACK_DESCS[i];
  items[Wordbook.PACK_NAMES.length]="一键导入全部 4 套词表（AI + 开发 + 职场 + 学术）";
  new AlertDialog.Builder(this).setTitle("一键导入内置英文词表")
   .setItems(items,(d,i)->showImportSummary(Wordbook.importPack(enCustom,settings,i==Wordbook.PACK_NAMES.length?-1:i)))
   .setNegativeButton("取消",null).show();
 }
 void importFromFile(){
  try{
   Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
   intent.addCategory(Intent.CATEGORY_OPENABLE);
   intent.setType("*/*");
   intent.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/plain","text/csv","text/tab-separated-values","text/*","application/octet-stream"});
   startActivityForResult(intent,REQ_IMPORT_EN);
  }catch(RuntimeException err){toast("未找到可用的文件选择器");}
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(req!=REQ_IMPORT_EN||res!=RESULT_OK||data==null||data.getData()==null)return;
  Uri uri=data.getData();
  try(InputStream in=getContentResolver().openInputStream(uri)){
   if(in==null){toast("无法读取该文件");return;}
   ByteArrayOutputStream buf=new ByteArrayOutputStream();
   byte[] block=new byte[8192];int n;int limit=2*1024*1024;
   while((n=in.read(block))>0){
    if(buf.size()+n>limit){toast("文件超过 2 MB，请拆分后再导入");return;}
    buf.write(block,0,n);
   }
   showImportSummary(Wordbook.importText(enCustom,settings,new String(buf.toByteArray(),StandardCharsets.UTF_8)));
  }catch(Exception err){toast("读取文件失败，请确认文件为 UTF-8 文本");}
 }
 void importFromClipboardOrPaste(){
  String clip="";
  try{
   ClipboardManager cm=getSystemService(ClipboardManager.class);
   ClipData data=cm==null?null:cm.getPrimaryClip();
   if(data!=null&&data.getItemCount()>0&&data.getItemAt(0).getText()!=null)clip=data.getItemAt(0).getText().toString();
  }catch(RuntimeException ignored){}
  final String clipText=clip;
  LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(18),dp(8),dp(18),0);
  EditText input=new EditText(this);
  input.setHint("支持每行一个词或词表，例如：\nAnthropic  AI安全公司\nAntigravity,AI编程助手\nCursor:AI编辑器\nOllama, vLLM, MCP");
  input.setMinLines(5);input.setMaxLines(10);input.setGravity(Gravity.TOP|Gravity.START);
  if(!clipText.isEmpty()&&clipText.length()<=65536)input.setText(clipText);
  form.addView(input);
  new AlertDialog.Builder(this).setTitle("批量粘贴 / 剪贴板导入词表")
   .setMessage("支持 Tab、逗号、冒号、等号、空格分隔「英文词 + 中文翻译」，也支持纯英文词列表（已自动填入当前剪贴板内容）。")
   .setView(form)
   .setNegativeButton("取消",null)
   .setPositiveButton("一键导入",(d,i)->showImportSummary(Wordbook.importText(enCustom,settings,input.getText().toString())))
   .show();
 }
 void addSingleEnglish(){
  LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(20),0,dp(20),0);
  EditText word=new EditText(this),zh=new EditText(this);
  word.setHint("英文词语，例如 Antigravity");word.setSingleLine(true);
  zh.setHint("中文翻译（可选），例如 AI编程助手");zh.setSingleLine(true);
  form.addView(word);form.addView(zh);
  new AlertDialog.Builder(this).setTitle("添加英文词语").setView(form).setNegativeButton("取消",null).setPositiveButton("保存",(d,i)->{
   String w=word.getText().toString().trim(),z=zh.getText().toString().trim();
   if(!Wordbook.putOne(enCustom,settings,w,z)){toast("请输入 2–36 位有效英文词");return;}
   updateWordbookLabel();toast("已添加："+w);
  }).show();
 }
 void manageWordbook(){
  Map<String,?> all=enCustom.getAll();
  if(all.isEmpty()){toast("尚未导入自定义英文词表");return;}
  String[] keys=all.keySet().toArray(new String[0]);Arrays.sort(keys);
  String[] lines=new String[keys.length];
  for(int i=0;i<keys.length;i++){
   String raw=all.get(keys[i]) instanceof String?(String)all.get(keys[i]):"";
   String w=Wordbook.decodeWord(raw,keys[i]),z=Wordbook.decodeZh(raw);
   lines[i]=z.isEmpty()?w:(w+"   ·   "+z);
  }
  new AlertDialog.Builder(this).setTitle("自定义英文词表（"+keys.length+" 词 · 点击删除）")
   .setItems(lines,(d,i)->{
    final String k=keys[i];
    new AlertDialog.Builder(this).setTitle("删除词条").setMessage(lines[i])
     .setNegativeButton("返回",null)
     .setPositiveButton("删除",(a,b)->{Wordbook.removeOne(enCustom,settings,k);updateWordbookLabel();toast("已删除");}).show();
   })
   .setNeutralButton("复制导出",(d,i)->{
    ClipboardManager cm=getSystemService(ClipboardManager.class);
    if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("Suixin English Wordbook",Wordbook.exportText(enCustom)));toast("已复制 "+keys.length+" 个词条到剪贴板");}
   })
   .setNegativeButton("清空全部",(d,i)->new AlertDialog.Builder(this).setMessage("清空全部自定义英文词表？内置词库不受影响。")
    .setNegativeButton("取消",null).setPositiveButton("确认清空",(a,b)->{Wordbook.clearAll(enCustom,settings);updateWordbookLabel();toast("已清空");}).show())
   .setPositiveButton("关闭",null).show();
 }
 void fuzzyMenu(){
  int bits=settings.getInt("fuzzy",0);boolean[] checked=new boolean[Decoder.RULES.length];
  for(int i=0;i<checked.length;i++)checked[i]=(bits&(1<<i))!=0;
  new AlertDialog.Builder(this).setTitle("模糊音 · 可多选")
   .setMultiChoiceItems(Decoder.RULES,checked,(d,i,on)->checked[i]=on)
   .setNegativeButton("取消",null).setPositiveButton("保存",(d,i)->{
    int mask=0;for(int j=0;j<checked.length;j++)if(checked[j])mask|=1<<j;
    settings.edit().putInt("fuzzy",mask).apply();toast("已保存模糊音偏好");
   }).show();
 }
 void learned(){
  SharedPreferences p=getSharedPreferences("phrases",0);Map<String,?> data=p.getAll();
  String[] keys=data.keySet().toArray(new String[0]);if(keys.length==0){toast("暂时没有组合记录");return;}
  Arrays.sort(keys,(a,b)->Integer.compare((Integer)data.get(b),(Integer)data.get(a)));
  String[] lines=new String[keys.length];for(int i=0;i<keys.length;i++){
   String[] parts=keys[i].split(":");
   String head=parts.length>0?parts[0]:keys[i];
   String abbr=parts.length>2?parts[2]:"";
   lines[i]=head+"   ·   "+abbr+((Integer)data.get(keys[i])<2?"   待学习":"");
  }
  new AlertDialog.Builder(this).setTitle("组合词 · 点击查看或删除").setItems(lines,(d,i)->{
   String[] parts=keys[i].split(":");
   String body=parts.length>=5?("全拼："+parts[1]+"\n简拼："+parts[2]+"\n混拼："+parts[3]+"、"+parts[4]):keys[i];
   new AlertDialog.Builder(this).setTitle(parts.length>0?parts[0]:keys[i]).setMessage(body)
    .setNegativeButton("返回",null).setPositiveButton("删除组合",(a,b)->{p.edit().remove(keys[i]).apply();toast("已删除");}).show();
  }).show();
 }
 void modeLabel(){speechChoice.setText("识别方式："+Cloud.names[Cloud.mode(settings)]);}
 void selectSpeech(){
  new AlertDialog.Builder(this).setTitle("语音识别方式").setSingleChoiceItems(Cloud.names,Cloud.mode(settings),(d,i)->{
   d.dismiss();if(i==3){configureCloud();return;}
   settings.edit().putInt("voiceMode",i).apply();modeLabel();
  }).setNegativeButton("取消",null).show();
 }
 void configureCloud(){
  EditText input=new EditText(this);boolean has=settings.contains("asrSecret");
  input.setSingleLine();input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
  input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);input.setSaveEnabled(false);input.setHint(has?"留空沿用已存密钥":"输入自己的 DeepSeek API Key");
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("DeepSeek 云端听写").setMessage("开启后，每次主动听写结束（含 90 秒上限）会将本段录音发至 api.deepseek.com，可能产生费用。录音中点取消不上传。密钥使用 Android Keystore 加密保存。")
   .setView(input).setNegativeButton("取消",null).setPositiveButton("同意并启用",(d,i)->{
    String token=input.getText().toString().trim();
    try{if(token.isEmpty()&&has)settings.edit().putInt("voiceMode",3).apply();
     else if(token.matches("[!-~]{12,512}"))Cloud.save(settings,token);else{toast("请填写有效 API Key");return;}
     modeLabel();toast("已选择 DeepSeek，结束录音后转写");}catch(Exception err){toast("密钥保存失败");}
   }).create();if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
 }
 public void onCreate(Bundle state){super.onCreate(state);
  settings=getSharedPreferences("prefs",0);shortcuts=getSharedPreferences("shortcuts",0);enCustom=getSharedPreferences(Wordbook.STORE,0);
  getWindow().setStatusBarColor(Gallery.NIGHT);getWindow().setNavigationBarColor(Gallery.NIGHT);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Gallery.NIGHT);box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(14),dp(10),dp(14),dp(40));sc.addView(box);setContentView(sc);
  LinearLayout nav=new LinearLayout(this);box.addView(nav,-1,dp(48));
  TextView brand=new TextView(this);brand.setText("随心   /   0.6.4");brand.setGravity(Gravity.CENTER_VERTICAL);brand.setTextSize(17);brand.setTextColor(Gallery.SEA);nav.addView(brand,new LinearLayout.LayoutParams(0,-1,1));
  int[] sections=new int[3];
  for(int i=0;i<3;i++){
   int target=i;TextView item=new TextView(this);item.setText(new String[]{"启用","语音","设置"}[i]);item.setGravity(Gravity.CENTER);item.setTextColor(Gallery.WHITE);item.setTextSize(14);nav.addView(item,dp(51),-1);
   item.setOnClickListener(v->sc.smoothScrollTo(0,box.getChildAt(sections[target]).getTop()));
  }
  new Gallery(this,box);sections[0]=box.getChildCount();label("启用与试打",19);
  button("01   启用随心输入法",v->startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS)));
  button("02   切换键盘",v->getSystemService(InputMethodManager.class).showInputMethodPicker());
  EditText e=new EditText(this);e.setHint("点这里，可试打中英文或点麦克风试说一句");e.setMinLines(2);box.addView(e);
  label("剪贴板：没有待选字母时，点键盘左上角「剪贴板」。点第一行粘贴当前文字，点刷新重新读取。最近粘贴仅保留在内存，支持单条删除和清空，不影响系统剪贴板。切到无痕会清空记录。",14);
  label("输入拼音或英文后，点麦克风旁的箭头展开或收起候选。≈ 表示纠错，· 表示只转换前半段。长按完整候选可置顶或取消置顶。点顶部输入串或回车保留原文；在空格上左右滑动移动光标。",14);
  label("拼音与英文选词",19);
  toggle("english","中文模式下增强中英混输",true);
  toggle("enPredict","英文模式联想推荐与中文翻译",true);
  toggle("enCorrect","英文模式拼写自动纠错",true);
  toggle("enSpace","英文选词后自动空格",true);
  label("内置词库已预装 Anthropic、Antigravity、Claude、Gemini、DeepSeek、MCP、RAG 等 AI 与开发高频词。英文模式下支持首字母、连续前缀、辅音缩写（如 msg、tmrw、antg）和后段词根（如 board、gravity）推荐关联词，并同步显示中文释义与下一词搭配；双击大写键锁定全大写。",14);
  label("英文词表与一键导入",19);
  button("一键导入内置英文词表（AI / 开发 / 职场 / 学术）",v->importPresetPack());
  button("从文件一键导入词表（.txt / .csv / .tsv）",v->importFromFile());
  button("从剪贴板或粘贴文本批量导入",v->importFromClipboardOrPaste());
  button("手动添加单个英文词与翻译",v->addSingleEnglish());
  enManageBtn=button("",v->manageWordbook());updateWordbookLabel();
  label("导入后即时生效，无需重启输入法。自定义词条在首字母联想、前缀补全、缩写匹配、后段词根、拼写纠错及中英混输中均优先展示，最多保存 5000 词，全部保留在本机。",14);
  toggle("reselect","选词后显示「重选」",true);
  button("设置模糊音（8 组）",v->fuzzyMenu());
  label("整段上屏后 8 秒内可点「重选」，恢复原拼音。继续打字或移动光标即结束。长按候选可清除对应排序。默认不启用模糊音，≈ 表示独立的拼写纠错。",14);
  toggle("compose","自动造词 · 本地保存相邻词组",false);
  label("开启后，用全拼连续选两个中文词，重复两次即可用简拼或混拼。首次组合也会保存在本机，最多保存 256 组。无痕模式下暂停学习和显示。",14);
  button("查看与删除组合词",v->learned());reset("清空自动造词记录","phrases");
  sections[1]=box.getChildCount();label("语音输入",19);
  button("允许使用麦克风",v->requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},1));
  speechChoice=button("",v->selectSpeech());modeLabel();
  label("内置离线和 DeepSeek 使用真实麦克风音量。系统服务可能联网，也可能不返回音量。DeepSeek 需要自己的 API Key，录完转写，不是实时字幕。重新选择云端可更换密钥。",14);
  button("删除云端密钥",v->new AlertDialog.Builder(this).setMessage("删除本地保存的语音密钥？云端模式将切回内置离线。").setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->{
   SharedPreferences.Editor edit=settings.edit().remove("asrSecret");if(Cloud.mode(settings)==3)edit.putInt("voiceMode",0);edit.apply();modeLabel();toast("已删除");}).show());
  label("内置普通话识别 · 无需联网。点麦克风或长按空格，等出现「请说普通话」再开口。每段最长 90 秒，点结束可继续说、重说或改末尾标点，确认后上屏。录音不写入文件。",14);
  toggle("voicePunct","按停顿和句尾补简单标点",true);
  toggle("voiceAuto","安静约 2 秒后自动结束（仍须确认）",false);
  label("以上两项仅适用于内置离线。系统端侧需 Android 12+ 及系统语音包。",14);
  sections[2]=box.getChildCount();label("外观与操作",19);button("返回顶部 · 选择键盘主题",v->sc.smoothScrollTo(0,0));toggle("buzz","按键振动",true);toggle("correct","拼音纠错候选",true);
  button("调整键盘高度",v->new AlertDialog.Builder(this).setItems(new String[]{"紧凑","标准","宽松"},(d,i)->settings.edit().putInt("height",new int[]{47,54,61}[i]).apply()).show());
  label("个人习惯",19);toggle("spatial","自适应触控候选",true);toggle("link","本地下一词联想（保存词对）",false);
  label("选词次数按月降低权重。触控只统计确认选词的按键偏移，每键至少 30 次后才参与纠错。点击键盘「学习中」即可暂停并隐藏个人建议。密码与敏感字段不学习。所有偏好保留在本机。",14);
  button("添加个人短语",v->phrase());button("查看与删除短语",v->manage());
  reset("清空置顶候选","pins");reset("重置触控模型","touch");reset("清除词频和联想记录","rank","links");
  label("开源致谢",19);label("中文词典：万象拼音 amzxyz（CC BY 4.0），已筛选、去声调、重排并生成简拼索引。\n英文词典：ECDICT by skywind3000（MIT），已筛选常用词、词形变化与简明中文释义生成 en.bin。\n触控：SwiftFloris Contributors（Apache 2.0），移植并修改统计与判定逻辑。许可及来源见包内 assets。",14);
 }
}
