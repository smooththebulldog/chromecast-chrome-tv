package fr.shortsautonext.playlist;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import org.json.JSONArray;
import org.json.JSONObject;
public class MainActivity extends Activity {
 WebView web; LinearLayout root, panel; EditText input; TextView status; boolean playing=false;
 static final String ORIGIN="https://fr.shortsautonext.playlist";
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.rgb(20,24,32));root.setPadding(24,16,24,16);setContentView(root);
  TextView title=new TextView(this);title.setText("Shorts Auto Next · 0.1.1");title.setTextSize(24);root.addView(title);
  panel=new LinearLayout(this);panel.setOrientation(1);root.addView(panel);
  TextView instructions=new TextView(this);instructions.setText("Lecteur autonome : collez le lien d’une playlist de Shorts, ou plusieurs liens de Shorts séparés par des espaces. Le flux personnalisé YouTube n’est pas disponible.");instructions.setTextSize(16);panel.addView(instructions);
  input=new EditText(this);input.setSingleLine(false);input.setMinLines(2);input.setMaxLines(3);input.setHint("https://www.youtube.com/playlist?list=...");input.setText(getPreferences(0).getString("input",""));panel.addView(input,new LinearLayout.LayoutParams(-1,-2));
  Button start=new Button(this);start.setText("Lire et enchaîner");panel.addView(start);start.setOnClickListener(v->start());
  status=new TextView(this);status.setText("Aucun accès aux notifications ou à l’accessibilité.");panel.addView(status);
  LinearLayout controls=new LinearLayout(this);root.addView(controls);
  add(controls,"Liste",v->showInput());add(controls,"Précédent",v->command("prev()"));add(controls,"Lecture / pause",v->command("toggle()"));add(controls,"Suivant",v->command("next()"));
  web=new WebView(this);web.setBackgroundColor(Color.BLACK);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));web.setVisibility(View.GONE);
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setMediaPlaybackRequiresUserGesture(false);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  web.setWebViewClient(new WebViewClient());
  web.setWebChromeClient(new WebChromeClient());
 }
 void add(LinearLayout row,String text,View.OnClickListener action){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setOnClickListener(action);row.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
 void command(String cmd){if(playing)web.evaluateJavascript("if(window."+cmd.substring(0,cmd.indexOf('('))+") "+cmd,null);}
 boolean valid(String s){return s!=null&&s.matches("[A-Za-z0-9_-]{11}");}
 boolean validList(String s){return s!=null&&s.matches("[A-Za-z0-9_-]{10,120}");}
 void start(){
  String raw=input.getText().toString().trim();String playlist=null;LinkedHashSet<String> ids=new LinkedHashSet<>();
  for(String token:raw.split("[\\s,;]+")){
   if(token.isEmpty())continue;
   if(valid(token)){ids.add(token);continue;}
   try{
    Uri u=Uri.parse(token);String host=u.getHost();if(host==null)continue;host=host.toLowerCase(java.util.Locale.ROOT);
    if(!(host.equals("youtu.be")||host.equals("youtube.com")||host.endsWith(".youtube.com")))continue;
    String list=u.getQueryParameter("list");if(validList(list)){playlist=list;break;}
    String id=u.getQueryParameter("v");java.util.List<String> seg=u.getPathSegments();
    if(host.equals("youtu.be")&&seg.size()>0)id=seg.get(0);
    if(seg.size()>1&&(seg.get(0).equals("shorts")||seg.get(0).equals("embed")))id=seg.get(1);
    if(valid(id))ids.add(id);
   }catch(Exception ignored){}
  }
  if(playlist==null&&ids.isEmpty()){status.setText("Lien invalide : utilisez une playlist ou des liens YouTube.");return;}
  if(ids.size()>100){status.setText("100 liens maximum.");return;}
  getPreferences(0).edit().putString("input",raw).apply();
  String source=playlist==null?"null":JSONObject.quote(playlist);
  String videos=new JSONArray(new ArrayList<String>(ids)).toString();
  String html="<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'><style>html,body{margin:0;background:#000;color:white;font:16px sans-serif;height:100%}#player{width:100%;height:calc(100% - 35px)}#info{height:35px;padding:5px;box-sizing:border-box}</style></head><body><div id='player'></div><div id='info'>Chargement de YouTube…</div><script>"+
   "var list="+source+",ids="+videos+",p,index=0,ready=false;function info(s){document.getElementById('info').textContent=s;}"+
   "function onYouTubeIframeAPIReady(){var opts={width:'100%',height:'100%',playerVars:{autoplay:0,controls:1,playsinline:1,rel:0,origin:'"+ORIGIN+"'},events:{onReady:function(){ready=true;if(list){p.cuePlaylist({listType:'playlist',list:list});}else{p.cueVideoById(ids[0]);}info('Prêt : appuyez sur Lecture / pause.');},onStateChange:function(e){if(e.data===0&&!list){if(index+1<ids.length){index++;p.loadVideoById(ids[index]);}else{info('Liste terminée');}}},onError:function(e){info('YouTube : vidéo non disponible ou intégration refusée ('+e.data+').');},onAutoplayBlocked:function(){info('Lecture automatique bloquée : appuyez sur Lecture / pause.');}}};p=new YT.Player('player',opts);}"+
   "function toggle(){if(!ready)return;if(p.getPlayerState()===1)p.pauseVideo();else p.playVideo();}function next(){if(!ready)return;if(list){p.nextVideo();}else if(index+1<ids.length){p.loadVideoById(ids[++index]);}}function prev(){if(!ready)return;if(list){p.previousVideo();}else if(index>0){p.loadVideoById(ids[--index]);}}"+
   "</script><script src='https://www.youtube.com/iframe_api'></script></body></html>";
  panel.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);playing=true;web.loadDataWithBaseURL(ORIGIN+"/",html,"text/html","UTF-8",null);
 }
 void showInput(){playing=false;web.loadUrl("about:blank");web.setVisibility(View.GONE);panel.setVisibility(View.VISIBLE);input.requestFocus();}
 @Override public void onBackPressed(){if(playing)showInput();else super.onBackPressed();}
 @Override protected void onPause(){if(playing)web.evaluateJavascript("if(window.p&&p.pauseVideo)p.pauseVideo()",null);super.onPause();}
 @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}