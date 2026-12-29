package com.fieldscout.app;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.content.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
public class MainActivity extends Activity {
 WebView web; SharedPreferences prefs; String exportText="";
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("fieldscout",0);web=new WebView(this);setContentView(web);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.addJavascriptInterface(new Bridge(),"Native");web.setWebViewClient(new WebViewClient(){public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}});web.loadUrl("file:///android_asset/index.html");}
 public class Bridge {
 @JavascriptInterface public String load(){return prefs.getString("data","[]");}
 @JavascriptInterface public void save(String s){prefs.edit().putString("data",s).commit();}
 @JavascriptInterface public String settings(){return prefs.getString("settings","{}");}
 @JavascriptInterface public void config(String s){prefs.edit().putString("settings",s).commit();}
 @JavascriptInterface public void exportCsv(String s){exportText=s;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/csv");i.putExtra(Intent.EXTRA_TITLE,"fieldscout.csv");startActivityForResult(i,42);});}
 @JavascriptInterface public void sync(String endpoint,String payload){new Thread(()->{String result;try{URL u=new URL(endpoint);if(!u.getProtocol().equals("https"))throw new Exception("HTTPS required");HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream o=c.getOutputStream()){o.write(payload.getBytes(StandardCharsets.UTF_8));}int code=c.getResponseCode();if(code>=200&&code<300){try(BufferedReader br=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){StringBuilder body=new StringBuilder();String line;while((line=br.readLine())!=null)body.append(line);result=body.toString();}}else result="Server response "+code;c.disconnect();}catch(Exception e){result="Sync failed: "+e.getMessage();}final String msg=result;runOnUiThread(()->web.evaluateJavascript("window.syncResult("+JSONObject.quote(msg)+")",null));}).start();}
 }
 protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==42&&res==RESULT_OK&&data!=null&&data.getData()!=null){try(OutputStream o=getContentResolver().openOutputStream(data.getData())){o.write(exportText.getBytes(StandardCharsets.UTF_8));}catch(Exception e){android.widget.Toast.makeText(this,"Export failed",0).show();}}}
}