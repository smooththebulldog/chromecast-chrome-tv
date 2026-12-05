package fr.shortsautonext;
import android.accessibilityservice.AccessibilityService;
import android.os.*;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.ArrayList;
import java.util.Locale;
public class ShortsNavigation extends AccessibilityService {
 static ShortsNavigation instance;
 final Handler h=new Handler(Looper.getMainLooper());
 SharedPreferences prefs;
 static final class Screen {
  boolean youtube, shorts, menu, dpad;
  int nodes;
  String summary(){return (youtube?"YouTube visible":"YouTube non visible")+" | Lecteur Shorts "+(shorts?"OUI":"NON")+" | Menu "+(menu?"OUI":"NON")+" | Flèche bas "+(dpad?"OUI":"NON")+" | Nœuds "+nodes;}
 }
 @Override protected void onServiceConnected(){instance=this;prefs=getSharedPreferences(MainActivity.PREF,0);h.removeCallbacks(test);h.post(test);}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){h.removeCallbacks(test);if(instance==this)instance=null;super.onDestroy();}
 final Runnable test=new Runnable(){public void run(){long t=prefs.getLong("testAt",0),now=SystemClock.elapsedRealtime();
  if(t>0&&now>=t){prefs.edit().putLong("testAt",0).apply();String result=now-t<2500?advance(true):"Test expiré";prefs.edit().putString("event","Test manuel : "+result).apply();}
  h.postDelayed(this,350);
 }};
 static Screen inspect(){if(instance==null)return new Screen();try{return instance.readScreen();}catch(RuntimeException e){return new Screen();}}
 static String advance(){return advance(false);}
 static String advance(boolean manual){if(instance==null)return "Service de navigation non connecté";try{return instance.pressDown(manual);}catch(RuntimeException e){return "Navigation indisponible : "+e.getClass().getSimpleName();}}
 String label(AccessibilityNodeInfo n){return (String.valueOf(n.getText())+" "+String.valueOf(n.getContentDescription())+" "+String.valueOf(n.getViewIdResourceName())).toLowerCase(Locale.ROOT);}
 Screen readScreen(){
  Screen s=new Screen();
  if(Build.VERSION.SDK_INT>=33){for(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction a:getSystemActions())if(a.getId()==GLOBAL_ACTION_DPAD_DOWN)s.dpad=true;}
  AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return s;
  ArrayList<AccessibilityNodeInfo> nodes=new ArrayList<>();nodes.add(root);
  try{
   s.youtube=MainActivity.TV.contentEquals(root.getPackageName()==null?"":root.getPackageName());if(!s.youtube)return s;
   boolean marker=false,player=false;
   for(int i=0;i<nodes.size()&&i<400;i++){
    AccessibilityNodeInfo n=nodes.get(i);if(!n.isVisibleToUser())continue;s.nodes++;
    String l=label(n),id=String.valueOf(n.getViewIdResourceName()).toLowerCase(Locale.ROOT);
    if(l.contains("short suivant")||l.contains("next short")||l.contains("short précédent")||l.contains("previous short")||id.contains("shorts_player")||id.contains("reel_player")||id.contains("shorts_video"))s.shorts=true;
    if(id.contains("shorts")||id.contains("reel")||l.trim().equals("shorts null null"))marker=true;
    if(l.contains("mettre en pause")||l.contains("pause video")||l.contains("pause vidéo")||l.contains("j’aime")||l.contains("j'aime")||l.contains("like this video")||id.contains("player"))player=true;
    if(l.contains("stats pour les nerds")||l.contains("stats for nerds")||l.contains("enregistrer dans une playlist")||l.contains("save to playlist")||id.contains("dialog"))s.menu=true;
    for(int j=0;j<n.getChildCount()&&nodes.size()<400;j++){AccessibilityNodeInfo c=n.getChild(j);if(c!=null)nodes.add(c);}
   }
   s.shorts=s.shorts||(marker&&player);
   return s;
  }finally{for(AccessibilityNodeInfo n:nodes)n.recycle();}
 }
 String pressDown(boolean manual){
  Screen s=readScreen();prefs.edit().putString("screen",s.summary()).apply();
  if(!s.youtube||s.menu)return "YouTube non visible ou menu ouvert ; aucune action";
  if(!manual&&!s.shorts)return "Lecteur Shorts non identifié ; aucune action";
  if(Build.VERSION.SDK_INT<33||!s.dpad)return "Flèche bas Android indisponible";
  return performGlobalAction(GLOBAL_ACTION_DPAD_DOWN)?"Flèche bas envoyée (changement à confirmer)":"Flèche bas refusée";
 }
}