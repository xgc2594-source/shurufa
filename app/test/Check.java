package app.suixin.mist;
import java.io.*;import java.util.*;
public class Check {
 public static void main(String[] args)throws Exception{
 Engine e=new Engine(new FileInputStream("assets/words.bin"));
 for(String k:"nihao nh wo ni ta ma zhongguo shurufa suixinshurufa woaini woxihuanni tianqi nihso nihaoo nihoa nhao zenmeyagn wojintianxiangquchaoshimaidongxi bangwokanyixia yg nv lv keyi jintiande wode zaijian shenme zzzzz".split(" ")){
  List<Engine.Option> opts=e.query(k,k,true);System.out.print(k+": ");for(Engine.Option o:opts.subList(0,Math.min(6,opts.size())))System.out.print((o.fix?"*":"")+o.text+(o.used<k.length()?"…":"")+" ");System.out.println();
 }
 }
}
