package app.suixin.mist;

/** Stable IDs, not positions, are persisted across versions. Palettes are independent of Android. */
final class Skin {
 static final String[] groups={"光影","质感","留白","经典"};
 static final int LETTER=1,FN=2,ACTION=3,DELETE=4,LANG=5,SPACE=6;
 final String id,name,description;
 final int group,radius,bed,bar,key,ink,fn,fnInk,send,sendInk,body,accent,selection,line,depth;
 Skin(String id,String name,String description,int family,int radius,int depth,String colors){
  this.id=id;this.name=name;this.description=description;this.group=family;this.radius=radius;this.depth=depth;
  String[] values=colors.split(" ");if(values.length!=12)throw new IllegalArgumentException(id);
  int[] rgb=new int[12];for(int i=0;i<12;i++)rgb[i]=values[i].equals("-")?0:(int)Long.parseLong(values[i],16)|(values[i].length()==6?0xff000000:0);
  bed=rgb[0];bar=rgb[1];key=rgb[2];ink=rgb[3];fn=rgb[4];fnInk=rgb[5];send=rgb[6];sendInk=rgb[7];body=rgb[8];accent=rgb[9];selection=rgb[10];line=rgb[11];
 }
 // bed | header | key + text | utility + text | return + text | candidates | emphasis | first bg | stroke
 static final Skin[] all={
  new Skin("obsidian","黑曜","哑光炭黑，橙色回车",0,7,1,"191919 252525 272727 dddddd 212121 bbbbbb ff5100 151515 d0d0d0 ffffff - -"),
  new Skin("dawn","晨曦","浅灰陶瓷，黑白对比",0,10,1,"e4e4e4 eeeeee f8f8f8 151515 dadada 222222 111111 ffffff 444444 111111 - -"),
  new Skin("lunar","月晕","琥珀暖光，衬线字母",0,12,1,"f2e1a6 fff3c1 fff0bd 171717 ebd897 2d2614 111111 fff0bd 5c5030 171717 - -"),
  new Skin("halo","光环","明暗交替，小方格",0,5,0,"e9e9e9 ffffff ffffff 111111 dfdfdf 111111 111111 ffffff 555555 111111 - e0e0e0"),
  new Skin("prism","棱镜","深底上的柔彩渐变",0,11,0,"141418 27272c dcd8fa 141418 23232c e4e4ee ffffff 111111 d6d6e0 ffffff - -"),
  new Skin("equinox","分点","斜光掠过深灰玻璃",0,8,0,"171717 302f30 16ffffff eeeeee 0cffffff c5c5c5 ffffff 111111 d6d6d6 ffffff - 15ffffff"),
  new Skin("porcelain","素白","微弧瓷面，薄荷首选",1,10,1,"ffffff ffffff f1f1f3 333333 eeedf1 555555 eeedf1 222222 555555 263e36 c8e0d8 ededef"),
  new Skin("stone","墨石","暖白字，极简细框",1,5,0,"141416 141416 202024 ecebe6 1a1a1d b4b4bc ecebe6 141416 b4b4bc f2f1ec 2c2c30 2c2c31"),
  new Skin("seal","朱砂","宣纸圆键，朱砂短线",1,18,0,"f4efe6 f4efe6 ebe4d7 2c2824 e3dbcc 594f46 b54435 faf7f2 695e52 2c2824 - -"),
  new Skin("sage","雾苔","灰绿磨砂，松绿点缀",1,12,1,"e7ede9 e7ede9 b8ffffff 1f332a abd1ded6 354e42 2f4d3f f4f8f5 405b4e 203d30 e6ffffff d9ffffff"),
  new Skin("pbt","机械","立体键帽，珊瑚回车",1,7,3,"deddd8 e6e5e0 f7f6f2 222222 d5d4ce 3a3936 ff5a5f 231515 4c4b47 222222 222222 d5d4ce"),
  new Skin("moon","月光","白瓷浅影，湖蓝强调",2,9,2,"ffffff ffffff f8f6f6 222222 f0eeee 555555 2064c7 ffffff 555555 165bb8 eae8e8 dddddd"),
  new Skin("jade","墨玉","深夜蓝，哑光描边",2,7,2,"141416 141416 222227 ededf0 1b1b20 b7b7c1 2163cf ffffff bbbbc4 82bdff 2c2c33 2e2e35"),
  new Skin("washi","宣纸","米白纸感，深褐回车",2,12,2,"f4efe6 f4efe6 fdfbf7 3d352e e9e1d3 63574b 3d352e fdfbf7 63574b 9d432c fdfbf7 ebe3d5"),
  new Skin("bare","无界","无框字格，只留字母",2,22,0,"fafafa fafafa - 1a1a1a - 565656 2367ce ffffff 555555 111111 eaeaea -"),
  new Skin("mist","雾岚","灰粉渐变，轻透琉璃",2,11,1,"f1f0f2 66ffffff b8ffffff 2b2933 7affffff 5c5470 2066c7 ffffff 5c5470 524665 e0ffffff e0ffffff"),
  new Skin("ocean","雾海","原图海面，蓝绿玻璃",3,6,0,"101d2b 203848 284657 fafcff 284657 fafcff 30645d 93ffeb fafcff 93ffeb - -"),
  new Skin("tide","潮汐","浅色玻璃，薄荷渐变",3,6,0,"dce6f6 e6f0fa e8f2fa 102e43 e8f2fa 102e43 77d3ca 00564f 102e43 00564f - -")
 };
 static Skin find(String id,boolean light){for(Skin s:all)if(s.id.equals(id))return s;return all[light?17:16];}
 boolean is(String key){return id.equals(key);}
 boolean serif(){return is("seal")||is("lunar");}
 int color(int role,int column){
  if(role==DELETE&&group==0)return is("obsidian")?0xfff5f5f5:send;
  if(role==LANG&&group==2)return is("washi")?0xffa44a32:is("mist")?0xff5c5470:is("bare")?0xff222222:send;
  if(role==ACTION)return send;
  if(role==LETTER&&is("halo")&&column%2==1)return 0xfff2f2f2;
  return role==LETTER||role==SPACE?key:fn;
 }
 int foreground(int role){
  if(role==DELETE&&group==0)return is("obsidian")?0xff111111:sendInk;
  if(role==LANG&&group==2)return 0xffffffff;
  if(role==ACTION)return sendInk;
  return role==LETTER||role==SPACE?ink:fnInk;
 }
}
