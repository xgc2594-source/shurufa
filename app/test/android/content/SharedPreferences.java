package android.content;
import java.util.HashMap;
public class SharedPreferences extends HashMap<String,Object> {
 public java.util.Map<String,?> getAll(){return new HashMap<>(this);}
 public boolean contains(String k){return containsKey(k);}
 public int getInt(String k,int d){return (Integer)getOrDefault(k,d);}
 public long getLong(String k,long d){return (Long)getOrDefault(k,d);}
 public boolean getBoolean(String k,boolean d){return (Boolean)getOrDefault(k,d);}
 public String getString(String k,String d){return (String)getOrDefault(k,d);}
 public Editor edit(){return new Editor();}
 public class Editor {
  public Editor putString(String k,String s){put(k,s);return this;}
  public Editor putInt(String k,int i){put(k,i);return this;}
  public Editor putLong(String k,long l){put(k,l);return this;}
  public Editor remove(String k){SharedPreferences.this.remove(k);return this;}
  public Editor clear(){SharedPreferences.this.clear();return this;}
  public void apply(){}
 }
}
