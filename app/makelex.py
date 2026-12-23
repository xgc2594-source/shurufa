"""Transform Wanxiang CC BY 4.0 into Suixin's compact, sorted offline index."""
from pathlib import Path
import unicodedata,re,heapq,math,struct,sys
from functools import lru_cache
src=Path(sys.argv[1]) if len(sys.argv)>1 else Path('../refs/rime_wanxiang/selected')
@lru_cache(None)
def plain(s):
 s=s.lower().translate(str.maketrans('ǖǘǚǜü','vvvvv'))
 return ''.join(c for c in unicodedata.normalize('NFD',s) if 'a'<=c<='z')
def lines(key):
 with (src/(key+'.dict.yaml')).open(encoding='utf8') as file:
  for line in file:
   a=line.strip().split('\t')
   if len(a)<3 or not a[2].isdigit():continue
   w,p,n=a[:3]
   if not 1<=len(w)<=7 or not re.fullmatch('[一-龥]+',w):continue
   try:w.encode('gb2312')
   except UnicodeError:
    if int(n)<100:continue
   yield int(n),w,p
index={}
def add(k,w,n):
 if not re.fullmatch('[~+]?[a-z]{1,32}',k):return
 r=index.setdefault(k,{});r[w]=max(n,r.get(w,0))
for group in (lines('zi'),heapq.nlargest(235000,lines('jichu'))):
 for rank,(n,w,p) in enumerate(group):
  a=[plain(x) for x in p.split()];
  if not a or not all(a):continue
  add(''.join(a),w,n)
  if len(a)>1:add('~'+''.join(x[0] for x in a),w,n)
  # Keep syllable boundaries at build time: zhong+g and z+guo both match 中国.
  if 2<=len(a)<=4:
   for mask in range(1,(1<<len(a))-1):
    if len(a)>2 and rank>=60000 and mask!=(1<<(len(a)-1))-1:continue
    if len(a)==4 and mask not in (1,3,7,8,12,14):continue
    mixed=''.join(x if mask&(1<<i) else x[0] for i,x in enumerate(a))
    if len(mixed)>len(a) and mixed!=''.join(a):add('+'+mixed,w,n)
for line in (src/'mixed.dict.yaml').read_text().splitlines():
 a=line.split('\t');
 if len(a)==2 and re.fullmatch('[a-zA-Z]{3,14}',a[0]):add(a[0].lower(),a[0],500)
for item in '''nihao:你好 nh:你好 wo:我 ni:你 ta:他 de:的 le:了 shi:是 zai:在 ma:吗 hao:好 a:啊 ai:爱 xiexie:谢谢 shurufa:输入法 suixin:随心 suixinshurufa:随心输入法 yuyinshuru:语音输入 keyi:可以 zaijian:再见 shenme:什么 woaini:我爱你 nihaoma:你好吗 yinggai:应该 zenmeyang:怎么样 jintian:今天 mingtian:明天 wojuede:我觉得 shouji:手机 woxiang:我想 qu:去 chaoshi:超市 mai:买 dongxi:东西 woxihuan:我喜欢 yige:一个 yg:一个 github:GitHub deepseek:DeepSeek weixin:微信 bangwo:帮我 nengbuneng:能不能 kandao:看到 kan:看 yixia:一下 huijia:回家 wanshang:晚上 mingtiankaihui:明天开会'''.split():
 k,w=item.split(':');add(k,w,50000000)
add('yg','应该',40000000);add('yg','YG',30000000)
with open('assets/words.bin','wb') as f:
 f.write(struct.pack('>I',len(index)));count=0
 for k,r in sorted(index.items()):
  values=sorted(r.items(),key=lambda x:-x[1])[:64 if k[0] not in '~+' else 24]
  f.write(bytes([len(k)])+k.encode()+bytes([len(values)]))
  for w,n in values:
   b=w.encode();f.write(bytes([min(255,int(math.log1p(n)*12)),len(b)])+b);count+=1
print(len(index),'keys',count,'entries')
