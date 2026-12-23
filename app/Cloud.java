package app.suixin.mist;
import android.content.SharedPreferences;
import android.security.keystore.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Explicit opt-in only. No shared accounts, logging, persistent audio, redirects or retries. */
final class Cloud {
 static final String ALIAS="suixin.voice.key1";
 static final String[] names={"内置离线","系统端侧","系统服务（允许联网）","DeepSeek 云端"};
 static int mode(SharedPreferences p){return p.getInt("voiceMode",p.getBoolean("useSystem05",false)?(p.getBoolean("systemSpeech",false)?2:1):0);}
 static SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  if(!create)throw new IOException();
  KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());return gen.generateKey();
 }
 static void save(SharedPreferences p,String secret)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));
  String data=Base64.getEncoder().encodeToString(c.getIV())+":"+Base64.getEncoder().encodeToString(c.doFinal(secret.getBytes(StandardCharsets.UTF_8)));
  p.edit().putString("asrSecret",data).putInt("voiceMode",3).apply();
 }
 static String secret(SharedPreferences p)throws Exception{
  String[] parts=p.getString("asrSecret","").split(":");if(parts.length!=2)throw new IOException();
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.getDecoder().decode(parts[0])));
  return new String(c.doFinal(Base64.getDecoder().decode(parts[1])),StandardCharsets.UTF_8);
 }
 volatile HttpsURLConnection active;volatile boolean stopped;
 void cancel(){stopped=true;HttpsURLConnection h=active;if(h!=null)new Thread(h::disconnect,"voice-cancel").start();}
 static class Failure extends IOException{Failure(String s){super(s);}}
 String send(byte[] wav,SharedPreferences prefs)throws Exception{
  if(mode(prefs)!=3||stopped)throw new Failure("云端模式已关闭");
  String token;try{token=secret(prefs);}catch(Exception e){throw new Failure("请重新设置语音 API Key");}
  HttpsURLConnection h=(HttpsURLConnection)new URL("https://api.deepseek.com/v1/tools/asr").openConnection();active=h;
  try{
   String b="Suixin"+UUID.randomUUID();byte[] lead=("--"+b+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"speech.wav\"\r\nContent-Type: audio/wav\r\n\r\n").getBytes("US-ASCII"),end=("\r\n--"+b+"--\r\n").getBytes("US-ASCII");
   h.setInstanceFollowRedirects(false);h.setUseCaches(false);h.setConnectTimeout(6500);h.setReadTimeout(18000);h.setRequestMethod("POST");h.setDoOutput(true);
   h.setRequestProperty("Authorization","Bearer "+token);h.setRequestProperty("Content-Type","multipart/form-data; boundary="+b);h.setFixedLengthStreamingMode(lead.length+wav.length+end.length);
   if(stopped)throw new IOException();try(OutputStream o=h.getOutputStream()){if(stopped)throw new IOException();o.write(lead);o.write(wav);o.write(end);}
   int status=h.getResponseCode();if(status!=200)throw new Failure(status==401?"请检查 API Key":status==402?"请检查账户余额":status==429?"请求过多，请稍后重试":"转写失败：HTTP "+status);
   ByteArrayOutputStream buf=new ByteArrayOutputStream();try(InputStream in=h.getInputStream()){byte[] block=new byte[4096];int n;while((n=in.read(block))>0){if(stopped||buf.size()+n>262144)throw new IOException();buf.write(block,0,n);}}
   return new JSONObject(buf.toString("UTF-8")).optString("text","").trim();
  }finally{active=null;h.disconnect();}
 }
}
