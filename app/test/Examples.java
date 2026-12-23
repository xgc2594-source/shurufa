package app.suixin.mist;
import java.io.*;import java.util.*;
public class Examples {
 public static void main(String[] args)throws Exception{Engine e=new Engine(new FileInputStream("assets/words.bin"));for(String k:args){List<Engine.Option> l=e.query(k,k,true);System.out.print(k+" ["+l.size()+"] ");for(Engine.Option o:l.subList(0,Math.min(15,l.size())))System.out.print((o.fix?"≈":"")+o.text+(o.used<k.length()?"·":"")+" ");System.out.println();}}
}
