"""Transform ECDICT (MIT) into Suixin's compact, sorted offline English-Chinese index."""
from pathlib import Path
import csv, math, re, struct, sys

SRC = Path(sys.argv[1]) if len(sys.argv) > 1 else Path('../refs/ECDICT/ecdict.csv')
OUT = Path(sys.argv[2]) if len(sys.argv) > 2 else Path('assets/en.bin')

# High-priority overrides for everyday words, modern tech terms, and proper casing.
# Format: lower_key -> (display_word, zh_hint, min_score)
OVERRIDES = {
 'a': ('a', '一个', 250), 'i': ('I', '我', 255), 'the': ('the', '这/那', 255),
 'apply': ('apply', '应用/申请', 242), 'separate': ('separate', '分开/独立的', 238),
 'definitely': ('definitely', '肯定/绝对', 238), 'learning': ('learning', '学习', 240),
 'load': ('load', '加载/负载', 238), 'loading': ('loading', '加载中', 236),
 'board': ('board', '板/董事会', 238), 'ware': ('ware', '器皿/制品', 220),
 'be': ('be', '是/成为', 250), 'to': ('to', '到/去', 254), 'of': ('of', '…的', 252),
 'and': ('and', '和/与', 254), 'in': ('in', '在…里', 252), 'that': ('that', '那个', 248),
 'have': ('have', '有/拥有', 250), 'it': ('it', '它', 250), 'for': ('for', '为了', 250),
 'not': ('not', '不/没有', 248), 'on': ('on', '在…上', 248), 'with': ('with', '和/用', 248),
 'he': ('he', '他', 246), 'as': ('as', '作为/像', 244), 'you': ('you', '你/你们', 254),
 'do': ('do', '做', 248), 'at': ('at', '在', 246), 'this': ('this', '这个', 248),
 'but': ('but', '但是', 246), 'his': ('his', '他的', 242), 'by': ('by', '通过/由', 242),
 'from': ('from', '从', 244), 'they': ('they', '他们', 244), 'we': ('we', '我们', 248),
 'say': ('say', '说', 242), 'her': ('her', '她的', 240), 'she': ('she', '她', 244),
 'or': ('or', '或者', 244), 'an': ('an', '一个', 240), 'will': ('will', '将要', 246),
 'my': ('my', '我的', 248), 'one': ('one', '一/一个', 246), 'all': ('all', '全部', 245),
 'would': ('would', '将会', 242), 'there': ('there', '那里', 244), 'their': ('their', '他们的', 240),
 'what': ('what', '什么', 248), 'so': ('so', '所以/如此', 244), 'up': ('up', '向上', 240),
 'out': ('out', '出去/外面', 240), 'if': ('if', '如果', 246), 'about': ('about', '关于', 246),
 'who': ('who', '谁', 244), 'get': ('get', '得到/获取', 246), 'which': ('which', '哪一个', 240),
 'go': ('go', '去', 246), 'me': ('me', '我', 246), 'when': ('when', '何时', 244),
 'make': ('make', '制作/使', 245), 'can': ('can', '能够', 250), 'like': ('like', '喜欢/像', 246),
 'time': ('time', '时间', 246), 'no': ('no', '不/没有', 248), 'just': ('just', '只是/刚刚', 244),
 'him': ('him', '他', 238), 'know': ('know', '知道', 246), 'take': ('take', '拿/花费', 244),
 'people': ('people', '人们', 245), 'into': ('into', '进入', 238), 'year': ('year', '年', 240),
 'your': ('your', '你的', 248), 'good': ('good', '好的', 252), 'some': ('some', '一些', 242),
 'could': ('could', '可以', 242), 'them': ('them', '他们', 240), 'see': ('see', '看见', 246),
 'other': ('other', '其他', 240), 'than': ('than', '比', 238), 'then': ('then', '然后', 242),
 'now': ('now', '现在', 246), 'look': ('look', '看/外观', 244), 'only': ('only', '仅仅', 242),
 'come': ('come', '来', 244), 'its': ('its', '它的', 236), 'over': ('over', '超过/结束', 238),
 'think': ('think', '思考/认为', 245), 'also': ('also', '也', 242), 'back': ('back', '返回/后面', 242),
 'after': ('after', '之后', 242), 'use': ('use', '使用', 245), 'two': ('two', '二', 240),
 'how': ('how', '如何/怎么', 248), 'our': ('our', '我们的', 242), 'work': ('work', '工作', 246),
 'first': ('first', '第一', 242), 'well': ('well', '好地/嗯', 242), 'way': ('way', '方式/路', 242),
 'even': ('even', '甚至', 238), 'new': ('new', '新的', 245), 'want': ('want', '想要', 246),
 'because': ('because', '因为', 246), 'any': ('any', '任何', 240), 'these': ('these', '这些', 238),
 'give': ('give', '给', 242), 'day': ('day', '天/日子', 244), 'most': ('most', '大多数', 240),
 'us': ('us', '我们', 240), 'is': ('is', '是', 252), 'are': ('are', '是', 250),
 'was': ('was', '是(过去)', 244), 'were': ('were', '是(过去)', 240), 'am': ('am', '是', 244),
 'been': ('been', '已经/曾是', 238), 'has': ('has', '有', 242), 'had': ('had', '有(过去)', 240),
 'did': ('did', '做(过去)', 240), 'does': ('does', '做', 240), 'done': ('done', '完成', 240),
 'should': ('should', '应该', 244), 'must': ('must', '必须', 240), 'may': ('may', '可能/五月', 238),
 'might': ('might', '也许', 236), 'need': ('need', '需要', 246), 'love': ('love', '爱/喜欢', 246),
 'feel': ('feel', '感觉', 240), 'try': ('try', '尝试', 242), 'leave': ('leave', '离开', 238),
 'call': ('call', '呼叫/称呼', 240), 'keep': ('keep', '保持', 240), 'let': ('let', '让', 242),
 'begin': ('begin', '开始', 236), 'seem': ('seem', '似乎', 236), 'help': ('help', '帮助', 246),
 'talk': ('talk', '谈话', 240), 'turn': ('turn', '转/轮到', 238), 'start': ('start', '开始', 244),
 'show': ('show', '展示', 242), 'hear': ('hear', '听见', 238), 'play': ('play', '玩/播放', 242),
 'run': ('run', '运行/跑', 242), 'move': ('move', '移动', 238), 'live': ('live', '生活/直播', 240),
 'believe': ('believe', '相信', 238), 'hold': ('hold', '握住/保持', 236), 'bring': ('bring', '带来', 238),
 'happen': ('happen', '发生', 238), 'write': ('write', '写', 242), 'provide': ('provide', '提供', 236),
 'sit': ('sit', '坐', 234), 'stand': ('stand', '站立', 236), 'lose': ('lose', '失去', 236),
 'pay': ('pay', '支付', 240), 'meet': ('meet', '遇见/开会', 240), 'include': ('include', '包含', 238),
 'continue': ('continue', '继续', 238), 'set': ('set', '设置/集合', 240), 'learn': ('learn', '学习', 244),
 'change': ('change', '改变', 242), 'lead': ('lead', '领导/导致', 236), 'understand': ('understand', '理解', 240),
 'watch': ('watch', '观看/手表', 240), 'follow': ('follow', '跟随/关注', 240), 'stop': ('stop', '停止', 242),
 'create': ('create', '创建', 242), 'speak': ('speak', '说话', 240), 'read': ('read', '阅读', 244),
 'allow': ('allow', '允许', 238), 'add': ('add', '添加', 242), 'spend': ('spend', '花费', 236),
 'grow': ('grow', '成长', 236), 'open': ('open', '打开', 244), 'walk': ('walk', '走路', 238),
 'win': ('win', '赢', 238), 'offer': ('offer', '提供', 236), 'remember': ('remember', '记得', 240),
 'consider': ('consider', '考虑', 236), 'appear': ('appear', '出现', 236), 'buy': ('buy', '买', 240),
 'wait': ('wait', '等待', 242), 'serve': ('serve', '服务', 236), 'send': ('send', '发送', 244),
 'expect': ('expect', '期望', 236), 'build': ('build', '构建/建造', 242), 'stay': ('stay', '停留', 238),
 'fall': ('fall', '落下/秋天', 236), 'cut': ('cut', '剪切/切', 236), 'reach': ('reach', '到达', 236),
 'remain': ('remain', '保持', 234), 'suggest': ('suggest', '建议', 238), 'pass': ('pass', '通过', 238),
 'sell': ('sell', '卖', 236), 'require': ('require', '需要', 236), 'report': ('report', '报告', 238),
 'decide': ('decide', '决定', 238), 'pull': ('pull', '拉取', 238), 'push': ('push', '推送/推', 238),
 'hello': ('hello', '你好', 252), 'hi': ('hi', '嗨/你好', 250), 'bye': ('bye', '再见', 246),
 'goodbye': ('goodbye', '再见', 238), 'yes': ('yes', '是的', 252), 'ok': ('OK', '好的', 252),
 'okay': ('okay', '好的', 244), 'please': ('please', '请', 250), 'thank': ('thank', '感谢', 250),
 'thanks': ('thanks', '谢谢', 252), 'sorry': ('sorry', '抱歉/对不起', 250), 'welcome': ('welcome', '欢迎', 244),
 'excuse': ('excuse', '原谅/借口', 238), 'great': ('great', '很棒的', 246), 'nice': ('nice', '不错的', 248),
 'fine': ('fine', '好的/晴朗', 244), 'cool': ('cool', '酷/凉爽', 244), 'awesome': ('awesome', '太棒了', 240),
 'best': ('best', '最好的', 246), 'better': ('better', '更好的', 244), 'bad': ('bad', '坏的', 240),
 'happy': ('happy', '开心的', 246), 'sure': ('sure', '确定的', 246),
 'ready': ('ready', '准备好的', 242), 'busy': ('busy', '忙碌的', 240), 'free': ('free', '免费/自由', 244),
 'right': ('right', '正确/右边', 245), 'left': ('left', '左边/离开', 240), 'true': ('true', '真的', 242),
 'false': ('false', '假的', 240), 'real': ('real', '真实的', 240), 'easy': ('easy', '容易的', 244),
 'hard': ('hard', '困难的/硬', 240), 'fast': ('fast', '快速的', 242), 'slow': ('slow', '慢的', 238),
 'quick': ('quick', '快速的', 240), 'simple': ('simple', '简单的', 242), 'clear': ('clear', '清晰的', 240),
 'clean': ('clean', '干净的/清理', 240), 'safe': ('safe', '安全的', 240), 'smart': ('smart', '聪明的/智能', 240),
 'big': ('big', '大的', 244), 'small': ('small', '小的', 242), 'long': ('long', '长的', 242),
 'short': ('short', '短的', 240), 'high': ('high', '高的', 242), 'low': ('low', '低的', 238),
 'old': ('old', '旧的/老的', 240), 'young': ('young', '年轻的', 238), 'full': ('full', '满的', 240),
 'empty': ('empty', '空的', 238), 'main': ('main', '主要的', 240), 'same': ('same', '相同的', 242),
 'different': ('different', '不同的', 244), 'important': ('important', '重要的', 246),
 'beautiful': ('beautiful', '美丽的', 244), 'interesting': ('interesting', '有趣的', 240),
 'available': ('available', '可用的', 240), 'necessary': ('necessary', '必要的', 238),
 'possible': ('possible', '可能的', 242), 'special': ('special', '特别的', 240),
 'today': ('today', '今天', 248), 'tomorrow': ('tomorrow', '明天', 246), 'yesterday': ('yesterday', '昨天', 240),
 'tonight': ('tonight', '今晚', 242), 'morning': ('morning', '早晨/早上', 246), 'afternoon': ('afternoon', '下午', 240),
 'evening': ('evening', '傍晚/晚上', 240), 'night': ('night', '夜晚', 244), 'week': ('week', '星期/周', 242),
 'month': ('month', '月', 240), 'soon': ('soon', '很快', 242), 'later': ('later', '稍后', 242),
 'already': ('already', '已经', 242), 'still': ('still', '仍然', 242), 'always': ('always', '总是', 244),
 'never': ('never', '从不', 244), 'often': ('often', '经常', 240), 'sometimes': ('sometimes', '有时', 240),
 'maybe': ('maybe', '也许', 244), 'really': ('really', '真的', 246), 'very': ('very', '非常', 248),
 'much': ('much', '许多', 244), 'many': ('many', '许多', 244), 'more': ('more', '更多', 246),
 'less': ('less', '更少', 238), 'too': ('too', '也/太', 244),
 'here': ('here', '这里', 246), 'where': ('where', '哪里', 246), 'why': ('why', '为什么', 246),
 'again': ('again', '再次', 242), 'together': ('together', '一起', 240), 'before': ('before', '之前', 242),
 'between': ('between', '之间', 240), 'without': ('without', '没有', 240), 'during': ('during', '在…期间', 238),
 'world': ('world', '世界', 248), 'home': ('home', '家/主页', 246), 'life': ('life', '生活/生命', 244),
 'friend': ('friend', '朋友', 246), 'family': ('family', '家庭/家人', 244), 'name': ('name', '名字', 246),
 'word': ('word', '单词/话', 244), 'text': ('text', '文本', 242), 'book': ('book', '书/预订', 244),
 'school': ('school', '学校', 242), 'study': ('study', '学习/研究', 242), 'problem': ('problem', '问题', 246),
 'question': ('question', '问题/提问', 244), 'answer': ('answer', '回答/答案', 242), 'idea': ('idea', '主意/想法', 244),
 'plan': ('plan', '计划', 242), 'note': ('note', '笔记/注意', 242), 'list': ('list', '列表', 242),
 'page': ('page', '页面', 242), 'link': ('link', '链接', 242), 'view': ('view', '视图/查看', 240),
 'team': ('team', '团队', 242), 'project': ('project', '项目', 244), 'system': ('system', '系统', 244),
 'design': ('design', '设计', 242), 'music': ('music', '音乐', 244), 'video': ('video', '视频', 244),
 'photo': ('photo', '照片', 242), 'image': ('image', '图片', 242), 'picture': ('picture', '图片/照片', 240),
 'phone': ('phone', '手机/电话', 246), 'voice': ('voice', '语音/声音', 242), 'sound': ('sound', '声音', 240),
 'color': ('color', '颜色', 240), 'light': ('light', '光/浅色', 240), 'dark': ('dark', '深色/黑暗', 240),
 'water': ('water', '水', 242), 'food': ('food', '食物', 242), 'coffee': ('coffee', '咖啡', 240),
 'apple': ('apple', '苹果', 244), 'weather': ('weather', '天气', 242), 'money': ('money', '钱', 244),
 'price': ('price', '价格', 240), 'news': ('news', '新闻/消息', 242), 'story': ('story', '故事', 240),
 'game': ('game', '游戏', 244), 'movie': ('movie', '电影', 242), 'car': ('car', '汽车', 242),
 'city': ('city', '城市', 242), 'country': ('country', '国家', 240), 'place': ('place', '地方', 242),
 'room': ('room', '房间', 240), 'house': ('house', '房子', 240), 'office': ('office', '办公室', 242),
 'company': ('company', '公司', 242), 'business': ('business', '商业/业务', 242), 'market': ('market', '市场', 240),
 'service': ('service', '服务', 242), 'product': ('product', '产品', 242), 'result': ('result', '结果', 242),
 'reason': ('reason', '原因', 240), 'example': ('example', '例子', 242), 'number': ('number', '数字/号码', 242),
 'level': ('level', '等级/水平', 240), 'point': ('point', '点/观点', 240), 'part': ('part', '部分', 240),
 'group': ('group', '组/群体', 240), 'order': ('order', '顺序/订单', 242), 'case': ('case', '情况/案例', 240),
 'issue': ('issue', '问题/议题', 242), 'feature': ('feature', '功能/特性', 240), 'version': ('version', '版本', 242),
 'option': ('option', '选项', 240), 'status': ('status', '状态', 240), 'error': ('error', '错误', 242),
 'detail': ('detail', '细节', 240), 'review': ('review', '审查/评论', 242), 'comment': ('comment', '评论/注释', 240),
 'support': ('support', '支持', 242), 'check': ('check', '检查', 244), 'test': ('test', '测试', 244),
 'fix': ('fix', '修复', 242), 'update': ('update', '更新', 244), 'delete': ('delete', '删除', 242),
 'save': ('save', '保存', 244), 'copy': ('copy', '复制', 242), 'paste': ('paste', '粘贴', 240),
 'search': ('search', '搜索', 244), 'share': ('share', '分享', 244), 'close': ('close', '关闭', 242),
 'next': ('next', '下一个', 244), 'file': ('file', '文件', 244), 'folder': ('folder', '文件夹', 238),
 'code': ('code', '代码', 246), 'data': ('data', '数据', 246), 'user': ('user', '用户', 246),
 'account': ('account', '账号/账户', 242), 'message': ('message', '消息', 246), 'password': ('password', '密码', 244),
 'email': ('email', '电子邮件', 244), 'website': ('website', '网站', 242), 'internet': ('internet', '互联网', 242),
 'network': ('network', '网络', 242), 'online': ('online', '在线', 244), 'offline': ('offline', '离线', 242),
 'download': ('download', '下载', 244), 'upload': ('upload', '上传', 240), 'login': ('login', '登录', 242),
 'logout': ('logout', '退出登录', 232), 'signup': ('signup', '注册', 232), 'register': ('register', '注册', 238),
 'settings': ('settings', '设置', 244), 'config': ('config', '配置', 240), 'default': ('default', '默认', 240),
 'server': ('server', '服务器', 242), 'client': ('client', '客户端', 240), 'database': ('database', '数据库', 240),
 'memory': ('memory', '内存/记忆', 240), 'cache': ('cache', '缓存', 238), 'cloud': ('cloud', '云/云端', 242),
 'model': ('model', '模型', 244), 'prompt': ('prompt', '提示词', 238), 'token': ('token', '令牌', 238),
 'agent': ('agent', '智能体/代理', 240), 'plugin': ('plugin', '插件', 238), 'script': ('script', '脚本', 238),
 'function': ('function', '功能/函数', 244), 'method': ('method', '方法', 242), 'class': ('class', '类/班级', 242),
 'string': ('string', '字符串', 238), 'array': ('array', '数组', 238), 'object': ('object', '对象', 240),
 'value': ('value', '值/价值', 242), 'type': ('type', '类型/打字', 242), 'input': ('input', '输入', 244),
 'output': ('output', '输出', 240), 'format': ('format', '格式', 240), 'style': ('style', '样式/风格', 240),
 'theme': ('theme', '主题', 242), 'layout': ('layout', '布局', 238), 'screen': ('screen', '屏幕', 242),
 'button': ('button', '按钮', 242), 'window': ('window', '窗口', 242), 'menu': ('menu', '菜单', 240),
 'panel': ('panel', '面板', 238), 'dialog': ('dialog', '对话框', 238), 'icon': ('icon', '图标', 240),
 'font': ('font', '字体', 238), 'cursor': ('cursor', '光标', 236), 'keyboard': ('keyboard', '键盘', 244),
 'mouse': ('mouse', '鼠标/老鼠', 240), 'laptop': ('laptop', '笔记本电脑', 240), 'computer': ('computer', '电脑', 246),
 'software': ('software', '软件', 244), 'hardware': ('hardware', '硬件', 240), 'firmware': ('firmware', '固件', 230),
 'program': ('program', '程序/项目', 244), 'application': ('application', '应用/申请', 244), 'developer': ('developer', '开发者', 242),
 'engineer': ('engineer', '工程师', 240), 'framework': ('framework', '框架', 238), 'library': ('library', '库/图书馆', 240),
 'package': ('package', '包/包裹', 240), 'module': ('module', '模块', 238), 'component': ('component', '组件', 238),
 'interface': ('interface', '接口/界面', 240), 'algorithm': ('algorithm', '算法', 238), 'protocol': ('protocol', '协议', 236),
 'request': ('request', '请求', 244), 'response': ('response', '响应/回复', 242), 'commit': ('commit', '提交', 240),
 'branch': ('branch', '分支', 240), 'merge': ('merge', '合并', 238), 'deploy': ('deploy', '部署', 238),
 'debug': ('debug', '调试', 240), 'release': ('release', '发布', 240),
 'compile': ('compile', '编译', 236), 'install': ('install', '安装', 242), 'uninstall': ('uninstall', '卸载', 234),
 'upgrade': ('upgrade', '升级', 240), 'backup': ('backup', '备份', 240), 'sync': ('sync', '同步', 238),
 'async': ('async', '异步', 234), 'frontend': ('frontend', '前端', 236), 'backend': ('backend', '后端', 236),
 'fullstack': ('fullstack', '全栈', 228), 'workflow': ('workflow', '工作流', 238), 'deadline': ('deadline', '截止日期', 238),
 'feedback': ('feedback', '反馈', 242), 'roadmap': ('roadmap', '路线图', 234), 'clipboard': ('clipboard', '剪贴板', 238),
 'screenshot': ('screenshot', '截图', 240), 'smartphone': ('smartphone', '智能手机', 240), 'bluetooth': ('Bluetooth', '蓝牙', 240),
 'hotspot': ('hotspot', '热点', 236), 'emoji': ('emoji', '表情符号', 238), 'avatar': ('avatar', '头像', 236),
 'selfie': ('selfie', '自拍', 234), 'podcast': ('podcast', '播客', 234), 'startup': ('startup', '创业公司', 236),
 'translate': ('translate', '翻译', 244), 'translation': ('translation', '翻译', 242), 'recommend': ('recommend', '推荐', 242),
 'language': ('language', '语言', 244), 'knowledge': ('knowledge', '知识', 242), 'information': ('information', '信息', 244),
 'environment': ('environment', '环境', 242), 'development': ('development', '开发/发展', 242), 'management': ('management', '管理', 242),
 'government': ('government', '政府', 242), 'international': ('international', '国际的', 242), 'schedule': ('schedule', '日程/安排', 242),
 'calendar': ('calendar', '日历', 240), 'template': ('template', '模板', 240), 'dictionary': ('dictionary', '词典', 240),
 'notebook': ('notebook', '笔记本', 240), 'whiteboard': ('whiteboard', '白板', 234), 'dashboard': ('dashboard', '仪表盘', 238),
 'highlight': ('highlight', '高亮/亮点', 238), 'timeline': ('timeline', '时间线', 236), 'homework': ('homework', '家庭作业', 240),
 'teamwork': ('teamwork', '团队合作', 238), 'headphone': ('headphone', '耳机', 236), 'microphone': ('microphone', '麦克风', 240),
 'telephone': ('telephone', '电话', 238), 'textbook': ('textbook', '教科书', 236), 'sunlight': ('sunlight', '阳光', 236),
 'midnight': ('midnight', '午夜', 236), 'reload': ('reload', '重新加载', 236),
 # Proper nouns, brands, tech acronyms (all Decoder.TERMS + more)
 'english': ('English', '英语', 248), 'chinese': ('Chinese', '中文/中国人', 246),
 'china': ('China', '中国', 246), 'japan': ('Japan', '日本', 242), 'japanese': ('Japanese', '日语/日本人', 240),
 'america': ('America', '美国', 240), 'american': ('American', '美国的', 240), 'europe': ('Europe', '欧洲', 238),
 'monday': ('Monday', '星期一', 242), 'tuesday': ('Tuesday', '星期二', 240), 'wednesday': ('Wednesday', '星期三', 240),
 'thursday': ('Thursday', '星期四', 240), 'friday': ('Friday', '星期五', 242), 'saturday': ('Saturday', '星期六', 240),
 'sunday': ('Sunday', '星期日', 242), 'january': ('January', '一月', 238), 'february': ('February', '二月', 238),
 'march': ('March', '三月/前进', 238), 'april': ('April', '四月', 238), 'june': ('June', '六月', 238),
 'july': ('July', '七月', 238), 'august': ('August', '八月', 238), 'september': ('September', '九月', 238),
 'october': ('October', '十月', 238), 'november': ('November', '十一月', 238), 'december': ('December', '十二月', 238),
 'github': ('GitHub', '代码托管', 244), 'gitlab': ('GitLab', '代码平台', 234), 'git': ('Git', '版本控制', 242),
 'gpt': ('GPT', '生成式AI', 244), 'chatgpt': ('ChatGPT', 'AI对话', 242), 'deepseek': ('DeepSeek', '深度求索', 244),
 'openai': ('OpenAI', '人工智能', 238), 'gemini': ('Gemini', '双子座AI', 240), 'claude': ('Claude', 'AI助手', 238),
 'codex': ('Codex', '编程模型', 234), 'ai': ('AI', '人工智能', 248), 'android': ('Android', '安卓系统', 246),
 'apk': ('APK', '安卓安装包', 240), 'app': ('App', '应用程序', 248), 'wifi': ('Wi-Fi', '无线网络', 244),
 'ios': ('iOS', '苹果系统', 242), 'iphone': ('iPhone', '苹果手机', 244), 'ipad': ('iPad', '苹果平板', 240),
 'macos': ('macOS', '苹果桌面系统', 238), 'macbook': ('MacBook', '苹果笔记本', 238), 'airpods': ('AirPods', '苹果耳机', 236),
 'windows': ('Windows', '微软系统', 242), 'linux': ('Linux', '开源系统', 242), 'ubuntu': ('Ubuntu', '开源桌面', 236),
 'harmonyos': ('HarmonyOS', '鸿蒙系统', 238), 'python': ('Python', '编程语言', 244), 'java': ('Java', '编程语言', 244),
 'kotlin': ('Kotlin', '编程语言', 238), 'swift': ('Swift', '编程语言', 238), 'flutter': ('Flutter', '跨端框架', 238),
 'javascript': ('JavaScript', '脚本语言', 242), 'typescript': ('TypeScript', '类型脚本', 240), 'node': ('Node', '节点/运行环境', 240),
 'react': ('React', '前端框架', 240), 'html': ('HTML', '网页标记', 240), 'css': ('CSS', '样式表', 240),
 'sql': ('SQL', '数据库语言', 240), 'json': ('JSON', '数据格式', 242), 'xml': ('XML', '标记语言', 236),
 'yaml': ('YAML', '配置格式', 236), 'http': ('HTTP', '超文本协议', 240), 'https': ('HTTPS', '加密协议', 240),
 'api': ('API', '编程接口', 244), 'sdk': ('SDK', '开发工具包', 240), 'ide': ('IDE', '开发环境', 238),
 'usb': ('USB', '通用接口', 240), 'nfc': ('NFC', '近场通信', 236), 'vpn': ('VPN', '虚拟专网', 240),
 'url': ('URL', '网址链接', 240), 'dns': ('DNS', '域名解析', 236), 'ssh': ('SSH', '安全远程登录', 238),
 'cpu': ('CPU', '处理器', 242), 'gpu': ('GPU', '显卡芯片', 242), 'ram': ('RAM', '运行内存', 238),
 'ssd': ('SSD', '固态硬盘', 238), 'pc': ('PC', '个人电脑', 242), 'pdf': ('PDF', '文档格式', 242),
 'zip': ('ZIP', '压缩包', 240), 'png': ('PNG', '图片格式', 238), 'jpg': ('JPG', '图片格式', 238),
 'gif': ('GIF', '动图格式', 238), 'docker': ('Docker', '容器工具', 240), 'kubernetes': ('Kubernetes', '容器编排', 234),
 'chrome': ('Chrome', '谷歌浏览器', 240), 'google': ('Google', '谷歌', 244), 'microsoft': ('Microsoft', '微软', 240),
 'edge': ('Edge', '边缘/浏览器', 240), 'excel': ('Excel', '电子表格', 240), 'ppt': ('PPT', '演示文稿', 240),
 'qq': ('QQ', '腾讯QQ', 240), 'wechat': ('WeChat', '微信', 244), 'bilibili': ('Bilibili', '哔哩哔哩', 240),
 'steam': ('Steam', '游戏平台', 240), 'minecraft': ('Minecraft', '我的世界', 236), 'vscode': ('VSCode', '代码编辑器', 240),
 'adb': ('ADB', '安卓调试桥', 236), 'root': ('root', '根目录/权限', 240), 'pro': ('Pro', '专业版', 240),
 'max': ('Max', '最大/顶配', 240), 'plus': ('Plus', '加/增强版', 240), 'ui': ('UI', '用户界面', 242),
 'ux': ('UX', '用户体验', 238), 'bug': ('bug', '程序缺陷', 242), 'telegram': ('Telegram', '电报', 238),
 'youtube': ('YouTube', '油管视频', 242), 'tiktok': ('TikTok', '海外抖音', 240), 'androidstudio': ('AndroidStudio', '安卓开发工具', 234),
 'christmas': ('Christmas', '圣诞节', 240), 'birthday': ('birthday', '生日', 242),
 'xmas': ('Xmas', '圣诞节', 230), 'xbox': ('Xbox', '游戏主机', 228), 'xray': ('X-ray', 'X射线/X光', 225),
 'xcode': ('Xcode', '苹果开发工具', 225), 'xiaomi': ('Xiaomi', '小米', 232), 'xylophone': ('xylophone', '木琴', 180),
 # Modern AI, LLM, Agents & Tools
 'anthropic': ('Anthropic', 'AI安全公司', 246), 'antigravity': ('Antigravity', 'AI编程助手', 246),
 'deepmind': ('DeepMind', '谷歌深度思维', 240), 'notebooklm': ('NotebookLM', 'AI笔记助手', 238),
 'sonnet': ('Sonnet', 'Claude中杯模型', 236), 'opus': ('Opus', 'Claude旗舰模型', 236), 'haiku': ('Haiku', 'Claude轻量模型', 234),
 'grok': ('Grok', 'xAI对话模型', 238), 'xai': ('xAI', '马斯克AI', 236), 'llama': ('Llama', '开源大模型', 238),
 'mistral': ('Mistral', '开源大模型', 236), 'qwen': ('Qwen', '通义千问', 240), 'kimi': ('Kimi', '月之暗面AI', 240),
 'doubao': ('Doubao', '豆包AI', 238), 'wenxin': ('Wenxin', '文心一言', 232), 'hunyuan': ('Hunyuan', '腾讯混元', 234),
 'zhipu': ('Zhipu', '智谱AI', 234), 'glm': ('GLM', '智谱模型', 234), 'minimax': ('MiniMax', '稀宇AI', 234),
 'sora': ('Sora', 'AI视频生成', 238), 'midjourney': ('Midjourney', 'AI绘图工具', 238), 'flux': ('Flux', 'AI生图模型', 236),
 'runway': ('Runway', 'AI视频工具', 234), 'suno': ('Suno', 'AI音乐生成', 236), 'whisper': ('Whisper', '语音识别模型', 236),
 'perplexity': ('Perplexity', 'AI搜索引擎', 238), 'windsurf': ('Windsurf', 'AI编辑器', 236), 'copilot': ('Copilot', 'AI编程助手', 240),
 'devin': ('Devin', 'AI程序员', 232), 'cline': ('Cline', 'AI编程插件', 234), 'aider': ('Aider', '命令行AI编程', 232),
 'dify': ('Dify', 'AI应用平台', 236), 'coze': ('Coze', '扣子AI平台', 236), 'huggingface': ('HuggingFace', '开源模型社区', 238),
 'ollama': ('Ollama', '本地大模型', 240), 'vllm': ('vLLM', '大模型推理引擎', 236), 'comfyui': ('ComfyUI', '生图工作流', 236),
 'langchain': ('LangChain', 'AI开发框架', 238), 'llamaindex': ('LlamaIndex', '知识库框架', 234), 'openrouter': ('OpenRouter', '模型聚合路由', 236),
 'groq': ('Groq', '高速AI推理', 234), 'replicate': ('Replicate', '模型云平台', 234), 'nvidia': ('NVIDIA', '英伟达', 242),
 'sherpa': ('Sherpa', '语音识别框架', 234), 'onnx': ('ONNX', '开放模型格式', 238), 'pytorch': ('PyTorch', '深度学习框架', 240),
 'tensorflow': ('TensorFlow', '机器学习框架', 238), 'cuda': ('CUDA', '英伟达计算', 238), 'tpu': ('TPU', '张量处理器', 234),
 'npu': ('NPU', '神经网络芯片', 234), 'llm': ('LLM', '大语言模型', 244), 'agi': ('AGI', '通用人工智能', 242),
 'aigc': ('AIGC', 'AI生成内容', 240), 'mcp': ('MCP', '模型上下文协议', 242), 'rag': ('RAG', '检索增强生成', 240),
 'lora': ('LoRA', '低秩微调', 238), 'rlhf': ('RLHF', '人类反馈强化', 234), 'cot': ('CoT', '思维链推理', 234),
 'moe': ('MoE', '混合专家架构', 234), 'asr': ('ASR', '语音识别', 238), 'tts': ('TTS', '语音合成', 238),
 'ocr': ('OCR', '文字识别', 238), 'nlp': ('NLP', '自然语言处理', 238), 'transformer': ('Transformer', '变换器架构', 240),
 'tokenizer': ('tokenizer', '分词器', 238), 'embedding': ('embedding', '向量嵌入', 238), 'finetune': ('finetune', '模型微调', 238),
 'pretrain': ('pretrain', '预训练', 234), 'quantization': ('quantization', '量化压缩', 236), 'inference': ('inference', '模型推理', 238),
 'benchmark': ('benchmark', '基准测试', 238), 'hallucination': ('hallucination', '模型幻觉', 236), 'multimodal': ('multimodal', '多模态', 238),
 'reasoning': ('reasoning', '逻辑推理', 238), 'agentic': ('agentic', '智能体化', 238), 'subagent': ('subagent', '子智能体', 236),
 'sandbox': ('sandbox', '沙盒环境', 238), 'guardrail': ('guardrail', '安全护栏', 234), 'streaming': ('streaming', '流式输出', 238),
 'latency': ('latency', '响应延迟', 238), 'throughput': ('throughput', '吞吐量', 234), 'checkpoint': ('checkpoint', '模型检查点', 236),
 'dataset': ('dataset', '数据集', 240), 'distillation': ('distillation', '模型蒸馏', 234), 'vector': ('vector', '向量', 238),
 'semantic': ('semantic', '语义的', 236), 'rerank': ('rerank', '重排序', 234), 'chunk': ('chunk', '分块/切片', 236),
 'context': ('context', '上下文', 244), 'artifact': ('artifact', '产物/工件', 236), 'playground': ('playground', '演练场', 236),
 'alignment': ('alignment', '模型对齐', 236), 'diffusion': ('diffusion', '扩散模型', 236), 'neural': ('neural', '神经网络的', 238),
 'systemprompt': ('SystemPrompt', '系统提示词', 232), 'tooluse': ('ToolUse', '工具调用', 232), 'functioncall': ('FunctionCall', '函数调用', 232),
 # Modern Dev, Cloud, Apps & Workplace
 'golang': ('Golang', 'Go语言', 238), 'rust': ('Rust', '系统编程语言', 240), 'markdown': ('Markdown', '标记文档', 240),
 'latex': ('LaTeX', '论文排版', 238), 'regex': ('regex', '正则表达式', 238), 'oauth': ('OAuth', '开放授权', 238),
 'jwt': ('JWT', '令牌鉴权', 236), 'webhook': ('webhook', '网络钩子', 236), 'graphql': ('GraphQL', '图查询接口', 236),
 'grpc': ('gRPC', '远程过程调用', 234), 'restful': ('RESTful', '接口风格', 234), 'websocket': ('WebSocket', '双向长连接', 236),
 'microservice': ('microservice', '微服务', 234), 'serverless': ('serverless', '无服务器', 234), 'terraform': ('Terraform', '基础设施编排', 234),
 'nginx': ('Nginx', '反向代理服务', 238), 'redis': ('Redis', '内存数据库', 238), 'postgres': ('Postgres', '开源数据库', 238),
 'postgresql': ('PostgreSQL', '关系数据库', 238), 'mongodb': ('MongoDB', '文档数据库', 236), 'sqlite': ('SQLite', '轻量数据库', 238),
 'mysql': ('MySQL', '关系数据库', 240), 'firebase': ('Firebase', '谷歌后端云', 238), 'supabase': ('Supabase', '开源后端云', 236),
 'cloudflare': ('Cloudflare', '边缘网络云', 238), 'vercel': ('Vercel', '前端托管云', 238), 'netlify': ('Netlify', '静态部署平台', 232),
 'homebrew': ('Homebrew', 'Mac包管理', 234), 'gradle': ('Gradle', '安卓构建工具', 238), 'maven': ('Maven', 'Java构建工具', 236),
 'cargo': ('Cargo', 'Rust包管理', 236), 'vite': ('Vite', '前端构建工具', 238), 'nextjs': ('Next.js', 'React全栈框架', 238),
 'vue': ('Vue', '前端框架', 238), 'angular': ('Angular', '前端框架', 234), 'svelte': ('Svelte', '前端框架', 234),
 'tailwind': ('Tailwind', '原子CSS框架', 236), 'webpack': ('Webpack', '前端打包工具', 234), 'eslint': ('ESLint', '代码检查工具', 234),
 'prettier': ('Prettier', '代码格式化', 234), 'playwright': ('Playwright', '自动化测试', 236), 'pytest': ('pytest', 'Python测试', 236),
 'junit': ('JUnit', 'Java单元测试', 234), 'figma': ('Figma', '界面设计工具', 238), 'notion': ('Notion', '协作笔记', 240),
 'obsidian': ('Obsidian', '双链笔记', 238), 'linear': ('Linear', '项目管理工具', 236), 'slack': ('Slack', '团队协作', 238),
 'discord': ('Discord', '语音社区', 238), 'twitter': ('Twitter', '推特', 238), 'reddit': ('Reddit', '海外论坛', 238),
 'instagram': ('Instagram', '图片社交', 238), 'whatsapp': ('WhatsApp', '即时通讯', 238), 'spotify': ('Spotify', '流媒体音乐', 238),
 'netflix': ('Netflix', '奈飞流媒体', 238), 'tesla': ('Tesla', '特斯拉', 240), 'meta': ('Meta', '元宇宙/脸书', 238),
 'amazon': ('Amazon', '亚马逊', 240), 'aws': ('AWS', '亚马逊云', 240), 'azure': ('Azure', '微软云', 238),
 'gcp': ('GCP', '谷歌云', 238), 'alibaba': ('Alibaba', '阿里巴巴', 238), 'tencent': ('Tencent', '腾讯', 238),
 'bytedance': ('ByteDance', '字节跳动', 238), 'huawei': ('Huawei', '华为', 240), 'neovim': ('Neovim', '终端编辑器', 236),
 'vim': ('Vim', '命令行编辑器', 238), 'tmux': ('tmux', '终端复用器', 236), 'bash': ('Bash', '命令行脚本', 238),
 'zsh': ('Zsh', '终端外壳', 234), 'powershell': ('PowerShell', '微软命令行', 234), 'intellij': ('IntelliJ', 'Java开发工具', 236),
 'termux': ('Termux', '安卓终端', 238), 'magisk': ('Magisk', '安卓面具', 236), 'shizuku': ('Shizuku', '安卓授权服务', 236),
 'rime': ('Rime', '中州韵输入法', 236), 'fcitx': ('Fcitx', '小企鹅输入法', 234), 'gboard': ('Gboard', '谷歌输入法', 236),
 'cli': ('CLI', '命令行工具', 240), 'gui': ('GUI', '图形界面', 238), 'tui': ('TUI', '终端界面', 234),
 'pr': ('PR', '拉取请求', 240), 'ci': ('CI', '持续集成', 238), 'cd': ('CD', '持续部署', 236),
 'saas': ('SaaS', '云端软件服务', 238), 'toml': ('TOML', '配置文件格式', 234), 'csv': ('CSV', '逗号表格文件', 238),
 'svg': ('SVG', '矢量图片', 238), 'webp': ('WebP', '网页图片格式', 234), 'wasm': ('WASM', '网页汇编', 234),
 'asap': ('ASAP', '尽快', 240), 'fyi': ('FYI', '供参考', 238), 'btw': ('BTW', '顺便说一下', 238),
 'lgtm': ('LGTM', '看起来不错', 238), 'tbd': ('TBD', '待定', 236), 'eta': ('ETA', '预计时间', 236),
 'kpi': ('KPI', '关键指标', 238), 'okr': ('OKR', '目标关键成果', 238), 'roi': ('ROI', '投资回报率', 236),
 'mvp': ('MVP', '最小可行产品', 238), 'ceo': ('CEO', '首席执行官', 240), 'cto': ('CTO', '首席技术官', 238),
 'pm': ('PM', '产品经理/下午', 238), 'qa': ('QA', '质量测试', 238), 'faq': ('FAQ', '常见问题', 238),
 'todo': ('TODO', '待办事项', 240), 'devops': ('DevOps', '开发运维一体', 236), 'telemetry': ('telemetry', '遥测监控', 232),
 'observability': ('observability', '可观测性', 232), 'onboarding': ('onboarding', '新手引导/入职', 234),
 'deliverable': ('deliverable', '交付物', 232), 'milestone': ('milestone', '里程碑', 236), 'standup': ('standup', '站会', 232),
}

# Curated high-utility English next-word associations (lowercase keys -> list of lowercase next words).
BIGRAMS = {
 'i': ['am', 'have', 'think', 'want', 'need', 'will', 'can', 'would', 'love', 'like', 'know'],
 'you': ['are', 'can', 'have', 'want', 'need', 'know', 'will', 'should', 'think', 'like'],
 'we': ['are', 'can', 'have', 'need', 'will', 'should', 'want', 'think'],
 'they': ['are', 'have', 'will', 'can', 'were', 'want', 'need'],
 'he': ['is', 'was', 'has', 'will', 'can', 'said', 'wants'],
 'she': ['is', 'was', 'has', 'will', 'can', 'said', 'wants'],
 'it': ['is', 'was', 'will', 'can', 'would', 'works', 'looks', 'seems'],
 'this': ['is', 'was', 'one', 'time', 'way', 'week', 'morning', 'project'],
 'that': ['is', 'was', 'would', 'will', 'sounds', 'means', 'makes'],
 'there': ['is', 'are', 'was', 'were', 'will'],
 'what': ['is', 'are', 'do', 'about', 'time', 'happened', 'a', 'kind'],
 'where': ['is', 'are', 'do', 'can', 'did', 'to'],
 'when': ['will', 'is', 'do', 'can', 'you', 'we', 'it'],
 'why': ['not', 'is', 'do', 'are', 'did', 'would'],
 'how': ['are', 'to', 'much', 'many', 'about', 'long', 'do', 'is'],
 'who': ['is', 'are', 'will', 'can', 'knows'],
 'good': ['morning', 'night', 'idea', 'luck', 'job', 'afternoon', 'evening', 'news', 'time'],
 'thank': ['you', 'goodness', 'god'],
 'thanks': ['for', 'a', 'so', 'very', 'again', 'everyone'],
 'hello': ['world', 'everyone', 'there', 'friend'],
 'hi': ['there', 'everyone', 'all', 'friend'],
 'nice': ['to', 'work', 'job', 'day', 'meeting', 'try'],
 'please': ['let', 'check', 'help', 'send', 'wait', 'try', 'make', 'see'],
 'sorry': ['about', 'for', 'to', 'for', 'I'],
 'excuse': ['me'],
 'welcome': ['to', 'back', 'home'],
 'see': ['you', 'the', 'if', 'what', 'how', 'it'],
 'look': ['at', 'forward', 'for', 'like', 'up', 'into'],
 'looking': ['forward', 'for', 'at', 'good'],
 'no': ['problem', 'worries', 'way', 'one', 'thanks', 'matter', 'need'],
 'of': ['course', 'the', 'all', 'us', 'them', 'my'],
 'in': ['the', 'order', 'fact', 'time', 'case', 'general', 'addition', 'front'],
 'on': ['the', 'time', 'top', 'my', 'your', 'this'],
 'at': ['the', 'least', 'all', 'first', 'home', 'work', 'night'],
 'for': ['example', 'you', 'the', 'sure', 'free', 'now', 'me', 'us'],
 'by': ['the', 'way', 'myself'],
 'as': ['soon', 'well', 'a', 'possible', 'much', 'far'],
 'to': ['be', 'the', 'do', 'make', 'get', 'see', 'go', 'have', 'know', 'help'],
 'with': ['you', 'the', 'me', 'us', 'this', 'a', 'my'],
 'from': ['the', 'my', 'here', 'now', 'time'],
 'about': ['the', 'it', 'this', 'that', 'you', 'to', 'what'],
 'make': ['sure', 'a', 'it', 'sense', 'up', 'the', 'money'],
 'take': ['care', 'a', 'time', 'it', 'off', 'out', 'the'],
 'have': ['a', 'to', 'you', 'been', 'fun', 'time', 'any', 'some'],
 'has': ['been', 'a', 'to', 'the'],
 'get': ['started', 'ready', 'up', 'back', 'out', 'it', 'the', 'a'],
 'go': ['to', 'ahead', 'back', 'home', 'out', 'for', 'on'],
 'come': ['on', 'back', 'in', 'here', 'from', 'to'],
 'let': ['me', 'us', 'go', 'know', 'it'],
 'give': ['me', 'you', 'up', 'it', 'a', 'us'],
 'keep': ['it', 'in', 'going', 'up', 'the'],
 'find': ['out', 'a', 'the', 'it', 'more'],
 'work': ['on', 'with', 'hard', 'well', 'together', 'from'],
 'working': ['on', 'with', 'well', 'from', 'hard'],
 'can': ['you', 'i', 'we', 'be', 'not', 'help', 'do', 'see'],
 'could': ['you', 'be', 'not', 'we', 'i', 'have'],
 'would': ['you', 'like', 'be', 'love', 'have', 'not'],
 'should': ['be', 'we', 'i', 'not', 'have', 'do'],
 'will': ['be', 'have', 'do', 'get', 'make', 'not', 'you'],
 'do': ['you', 'not', 'it', 'we', 'that', 'this'],
 'did': ['you', 'not', 'it', 'that'],
 'does': ['not', 'it', 'this', 'that'],
 'is': ['a', 'the', 'it', 'not', 'this', 'that', 'very', 'good'],
 'are': ['you', 'we', 'they', 'there', 'not', 'the', 'very'],
 'am': ['not', 'a', 'very', 'so', 'going', 'happy', 'sorry', 'ready'],
 'be': ['able', 'sure', 'careful', 'back', 'happy', 'ready', 'there'],
 'want': ['to', 'a', 'it', 'you', 'more', 'some'],
 'need': ['to', 'a', 'some', 'help', 'more', 'it', 'you'],
 'like': ['to', 'this', 'that', 'it', 'a', 'the'],
 'love': ['you', 'it', 'to', 'this', 'the'],
 'know': ['what', 'how', 'that', 'if', 'about', 'where', 'why'],
 'think': ['about', 'that', 'so', 'it', 'we', 'you', 'this'],
 'hope': ['you', 'to', 'so', 'this', 'it', 'we'],
 'wish': ['you', 'i', 'we'],
 'happy': ['birthday', 'new', 'to', 'with', 'day'],
 'merry': ['christmas'],
 'best': ['wishes', 'regards', 'friend', 'way', 'time', 'part'],
 'all': ['right', 'the', 'day', 'good', 'of', 'about'],
 'right': ['now', 'away', 'here', 'there'],
 'so': ['much', 'far', 'good', 'sorry', 'many', 'happy', 'nice'],
 'too': ['much', 'many', 'bad', 'late', 'long', 'fast'],
 'very': ['much', 'good', 'well', 'nice', 'important', 'happy', 'fast'],
 'a': ['lot', 'few', 'little', 'bit', 'good', 'new', 'great', 'long'],
 'the': ['best', 'same', 'most', 'first', 'next', 'world', 'way', 'time', 'new'],
 'my': ['friend', 'family', 'home', 'phone', 'name', 'time', 'work', 'life'],
 'your': ['time', 'help', 'name', 'work', 'phone', 'email', 'message', 'feedback'],
 'our': ['team', 'project', 'work', 'plan', 'system', 'product'],
 'new': ['year', 'version', 'feature', 'project', 'message', 'file', 'user'],
 'next': ['time', 'week', 'month', 'year', 'step', 'day'],
 'last': ['time', 'week', 'month', 'year', 'night'],
 'every': ['day', 'time', 'one', 'week', 'year', 'morning'],
 'open': ['source', 'the', 'up', 'a', 'file'],
 'pull': ['request', 'the', 'up', 'down'],
 'machine': ['learning'],
 'artificial': ['intelligence'],
 'software': ['engineer', 'development', 'update', 'design'],
 'user': ['interface', 'experience', 'name', 'account', 'input'],
 'input': ['method', 'text', 'data', 'box'],
 'code': ['review', 'base', 'block', 'quality'],
 'data': ['structure', 'analysis', 'science', 'base'],
 'english': ['input', 'word', 'language', 'translation'],
 'chinese': ['translation', 'language', 'new', 'food'],
 'check': ['out', 'in', 'the', 'it', 'this'],
 'sign': ['in', 'up', 'out'],
 'log': ['in', 'out'],
 'set': ['up', 'the', 'a'],
 'turn': ['on', 'off', 'up', 'down', 'around'],
 'pick': ['up', 'a', 'the'],
 'wake': ['up'],
 'hang': ['out', 'on', 'up'],
 'figure': ['out'],
 'carry': ['on', 'out'],
 'point': ['out', 'of'],
 'out': ['of', 'there', 'now'],
 'kind': ['of'],
 'sort': ['of'],
 'lot': ['of'],
 'part': ['of'],
 'instead': ['of'],
 'because': ['of', 'i', 'it', 'we', 'they', 'the'],
 'according': ['to'],
 'due': ['to'],
 'talk': ['to', 'about', 'with', 'later'],
 'listen': ['to'],
 'wait': ['for', 'a', 'me'],
 'agree': ['with', 'to', 'on'],
 'depend': ['on'],
 'focus': ['on'],
 'based': ['on'],
 'interested': ['in'],
 'different': ['from', 'ways', 'types'],
 'same': ['as', 'time', 'way', 'thing'],
 'more': ['than', 'information', 'details', 'time', 'about'],
 'most': ['important', 'of', 'people'],
 'soon': ['as', 'possible'],
 'well': ['done', 'known', 'as'],
 'long': ['time', 'ago', 'term'],
 'short': ['time', 'term'],
 'real': ['time', 'world', 'life'],
 'full': ['time', 'stack', 'name', 'screen'],
 'high': ['quality', 'level', 'speed', 'school'],
 'low': ['level', 'cost', 'speed'],
 'big': ['data', 'deal', 'problem', 'day'],
 'free': ['time', 'to', 'of'],
 'hard': ['work', 'to', 'time'],
 'easy': ['to', 'way'],
 'important': ['to', 'thing', 'part', 'note'],
 'ready': ['to', 'for'],
 'able': ['to'],
 'going': ['to', 'on', 'well'],
 'trying': ['to'],
 'used': ['to', 'for'],
 'supposed': ['to'],
 'feel': ['free', 'like', 'good', 'better'],
 'sounds': ['good', 'great', 'like'],
 'makes': ['sense', 'me', 'it'],
 'save': ['time', 'money', 'the', 'file'],
 'send': ['me', 'you', 'a', 'the', 'an'],
 'share': ['with', 'the', 'this', 'a'],
 'write': ['a', 'down', 'to', 'code'],
 'read': ['the', 'a', 'more', 'this'],
 'learn': ['more', 'about', 'to', 'from', 'english'],
 'build': ['a', 'the', 'up'],
 'run': ['the', 'out', 'away', 'into'],
 'start': ['with', 'up', 'a', 'the'],
 'stop': ['it', 'the', 'by'],
 'close': ['to', 'the', 'enough'],
 'ai': ['agent', 'model', 'assistant', 'coding', 'tool', 'prompt', 'chat', 'search'],
 'anthropic': ['claude', 'api', 'model', 'ai'],
 'antigravity': ['agent', 'ai', 'ide', 'app', 'code'],
 'claude': ['code', 'sonnet', 'opus', 'haiku', 'api', 'ai'],
 'google': ['gemini', 'cloud', 'antigravity', 'deepmind', 'chrome', 'search'],
 'gemini': ['pro', 'flash', 'api', 'model', 'ai'],
 'deepseek': ['api', 'model', 'chat', 'ai'],
 'openai': ['api', 'gpt', 'chatgpt', 'model'],
 'prompt': ['engineering', 'template', 'token'],
 'context': ['window', 'length', 'protocol'],
 'mcp': ['server', 'client', 'tool', 'plugin'],
 'large': ['language', 'scale', 'model'],
}

POS_PREFIX = re.compile(
 r'^(?:(?:modal\s+)?(?:interj|conj|prep|pron|abbr|adj|adv|aux|art|num|det|int|pref|suf|vt|vi|pl|bl|n|v|a)\.?\s*)+'
)
TAG_PREFIX = re.compile(r'^(?:\[[^\]]+\]\s*)+')
PARENS = re.compile(r'（[^）]*）|\([^)]*\)|【[^】]*】|〈[^〉]*〉|\[[^\]]*\]|〔[^〕]*〕')
HAN = re.compile(r'[\u4e00-\u9fff]')

def clean_zh(raw):
 if not raw:
  return ''
 lines = [x.strip() for x in raw.replace('\\n', '\n').splitlines() if x.strip()]
 preferred, fallback = [], []
 for ln in lines:
  if any(ln.startswith(bad) for bad in ('[网络]', '[人名]', '[地名]', '[姓氏]', '[电影]', '[缩写]')):
   fallback.append(ln)
   continue
  if ln.startswith('['):
   fallback.append(ln)
  else:
   preferred.append(ln)
 candidates = preferred + fallback
 picked = []
 for ln in candidates:
  s = TAG_PREFIX.sub('', ln)
  s = POS_PREFIX.sub('', s)
  s = TAG_PREFIX.sub('', s)
  s = PARENS.sub('', s).strip()
  for seg in re.split(r'[，,;；、]', s):
   seg = seg.strip(' .。:："\'“”‘’~～')
   if not seg or not HAN.search(seg):
    continue
   if len(seg) > 10:
    continue
   if seg not in picked:
    picked.append(seg)
   if len(picked) >= 2:
    break
  if len(picked) >= 2:
   break
 if not picked and candidates:
  s = PARENS.sub('', POS_PREFIX.sub('', TAG_PREFIX.sub('', candidates[0]))).strip()
  seg = re.split(r'[，,;；、]', s)[0].strip(' .。:：')
  if HAN.search(seg):
   picked.append(seg[:10])
 res = '/'.join(picked[:2])
 if len(res) > 12:
  res = picked[0][:10]
 return res

def score_row(bnc, frq, col, oxf, tag):
 best_rank = min(frq if frq > 0 else 99999, bnc if bnc > 0 else 99999)
 if best_rank < 99999:
  sc = 235 - int(math.log1p(best_rank) * 19)
 else:
  sc = 45
 if oxf:
  sc += 16
 sc += col * 4
 tags = set(tag.split())
 if 'zk' in tags:
  sc += 12
 elif 'gk' in tags:
  sc += 8
 elif 'cet4' in tags:
  sc += 5
 elif 'cet6' in tags or 'ky' in tags:
  sc += 3
 return max(10, min(245, sc))

# Pass 1: Read ECDICT and keep clean words
entries = {} # lower -> [display, zh, score]
exchanges = [] # (base_lower, base_zh, base_score, exchange_str)
ecdict_forms = set()

with SRC.open(encoding='utf-8') as f:
 for row in csv.DictReader(f):
  w = row['word'].strip()
  if not re.fullmatch('[A-Za-z]{1,24}', w):
   continue
  low = w.lower()
  if len(low) == 1 and low not in ('a', 'i'):
   continue
  ecdict_forms.add(low)
  zh = clean_zh(row['translation'])
  bnc = int(row['bnc'] or 0)
  frq = int(row['frq'] or 0)
  col = int(row['collins'] or 0)
  oxf = int(row['oxford'] or 0)
  tag = row['tag'] or ''
  tags = set(tag.split())
  keep = (
   (0 < bnc <= 20000) or (0 < frq <= 20000) or col >= 1 or oxf == 1
   or bool(tags & {'zk', 'gk', 'cet4', 'cet6', 'ky', 'toefl', 'ielts'})
  )
  if not keep or not zh:
   continue
  # Skip obscure capitalized/abbreviation/name-only entries with no standard corpus frequency
  if w.isupper() and len(w) >= 2 and not (oxf or 'zk' in tags or 'gk' in tags):
   continue
  if not w.islower() and bnc == 0 and frq == 0 and not (oxf or col >= 1 or tags & {'zk', 'gk'}):
   continue
  if bnc == 0 and frq == 0 and col == 0 and oxf == 0 and row['translation'].strip().startswith('abbr.'):
   continue
  if low in ('tion', 'ment', 'comp', 'pp', 'phd', 'ms', 'meg', 'capt', 'kurd'):
   continue
  sc = score_row(bnc, frq, col, oxf, tag)
  # Prefer lowercase form over capitalized duplicate unless capitalized is much higher ranked
  prev = entries.get(low)
  if prev is None:
   entries[low] = [w, zh, sc]
  else:
   prefer_new = (w.islower() and not prev[0].islower()) or (w.islower() == prev[0].islower() and sc > prev[2])
   if prefer_new:
    entries[low] = [w, zh, max(sc, prev[2])]
   else:
    prev[2] = max(prev[2], sc)
  ex = row['exchange'] or ''
  if ex and (oxf == 1 or col >= 3 or (0 < frq <= 3500) or (0 < bnc <= 3500)):
   exchanges.append((low, zh, sc, ex))

# Pass 2: Apply curated overrides BEFORE inflections so inflections inherit clean base translations
for low, (disp, zh, min_sc) in OVERRIDES.items():
 prev = entries.get(low)
 sc = max(min_sc, prev[2]) if prev else min_sc
 entries[low] = [disp, zh, min(255, sc)]

# Pass 3: Expand common inflections that actually appear in ECDICT, discounted below base words
EX_LABELS = {'s': '复数', 'p': '过去式', 'd': '过去分词', 'i': '进行时', '3': '三单', 'r': '比较级', 't': '最高级'}
for base_low, base_zh, base_sc, ex in exchanges:
 if base_low in OVERRIDES:
  base_zh = OVERRIDES[base_low][1]
  base_sc = max(base_sc, OVERRIDES[base_low][2])
 for part in ex.split('/'):
  if ':' not in part:
   continue
  kind, form = part.split(':', 1)
  if kind not in EX_LABELS or not re.fullmatch('[a-z]{2,24}', form):
   continue
  if form not in ecdict_forms:
   continue
  if form in entries:
   entries[form][2] = max(entries[form][2], max(40, base_sc - 42))
   continue
  short_base = base_zh.split('/')[0][:6]
  zh = f'{short_base}({EX_LABELS[kind]})'
  entries[form] = [form, zh, max(40, base_sc - 45)]

# Keep top 22,000 entries by score, then sort alphabetically by lowercase key
if len(entries) > 22000:
 top_keys = set(k for k, _ in sorted(entries.items(), key=lambda kv: (-kv[1][2], kv[0]))[:22000])
 entries = {k: v for k, v in entries.items() if k in top_keys}

sorted_keys = sorted(entries.keys())
key_to_idx = {k: i for i, k in enumerate(sorted_keys)}

# Build bigram table
bigram_rows = []
for prev_w, next_list in sorted(BIGRAMS.items()):
 pi = key_to_idx.get(prev_w)
 if pi is None:
  continue
 seen = set()
 ids = []
 for nw in next_list:
  ni = key_to_idx.get(nw)
  if ni is not None and ni != pi and ni not in seen:
   seen.add(ni)
   ids.append(ni)
 if ids:
  bigram_rows.append((pi, ids[:12]))

OUT.parent.mkdir(parents=True, exist_ok=True)
with OUT.open('wb') as f:
 f.write(b'SXEN')
 f.write(struct.pack('>II', len(sorted_keys), len(bigram_rows)))
 for k in sorted_keys:
  disp, zh, sc = entries[k]
  kb = k.encode('ascii')
  while len(zh.encode('utf-8')) > 120:
   zh = zh[:-1]
  zb = zh.encode('utf-8')
  if disp == k:
   f.write(bytes([len(kb)]) + kb + bytes([0, sc, len(zb)]) + zb)
  else:
   db = disp.encode('utf-8')
   f.write(bytes([len(kb)]) + kb + bytes([len(db)]) + db + bytes([sc, len(zb)]) + zb)
 for pi, ids in bigram_rows:
  f.write(struct.pack('>HB', pi, len(ids)))
  for ni in ids:
   f.write(struct.pack('>H', ni))

print(f'wrote {OUT}: {len(sorted_keys)} words, {len(bigram_rows)} bigrams, {OUT.stat().st_size} bytes')
