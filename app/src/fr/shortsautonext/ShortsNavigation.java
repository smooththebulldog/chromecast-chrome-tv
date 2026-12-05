package fr.shortsautonext;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.Locale;
public class ShortsNavigation extends AccessibilityService {
 static ShortsNavigation instance;
 @Override protected void onServiceConnected(){instance=this;}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
 static String advance(){if(instance==null)return "Service de navigation non connecté";try{return instance.scroll();}catch(RuntimeException e){return "Navigation indisponible : "+e.getClass().getSimpleName();}}
 boolean hasAction(AccessibilityNodeInfo n,int id){for(AccessibilityNodeInfo.AccessibilityAction a:n.getActionList())if(a.getId()==id)return true;return false;}
 String label(AccessibilityNodeInfo n){return (String.valueOf(n.getText())+" "+String.valueOf(n.getContentDescription())+" "+String.valueOf(n.getViewIdResourceName())).toLowerCase(Locale.ROOT);}
 String scroll(){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  if(root==null)return "Interface active indisponible";
  ArrayList<AccessibilityNodeInfo> nodes=new ArrayList<>();nodes.add(root);
  try{
   if(!MainActivity.TV.contentEquals(root.getPackageName()==null?"":root.getPackageName()))return "YouTube non visible";
   boolean shorts=false; AccessibilityNodeInfo explicit=null,down=null,forward=null;int downCount=0,forwardCount=0;
   for(int i=0;i<nodes.size()&&i<400;i++){
    AccessibilityNodeInfo n=nodes.get(i);
    if(!n.isVisibleToUser())continue;
    String l=label(n);
    if(l.contains("shorts")||l.contains("short suivant")||l.contains("next short"))shorts=true;
    if((l.contains("short suivant")||l.contains("next short"))&&n.isClickable()&&hasAction(n,AccessibilityNodeInfo.ACTION_CLICK))explicit=n;
    if(n.isScrollable()&&hasAction(n,AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN.getId())){down=n;downCount++;}
    if(n.isScrollable()&&hasAction(n,AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)){forward=n;forwardCount++;}
    for(int j=0;j<n.getChildCount()&&nodes.size()<400;j++){AccessibilityNodeInfo c=n.getChild(j);if(c!=null)nodes.add(c);}
   }
   if(!shorts)return "Écran Shorts non identifié ; aucune action";
   if(explicit!=null)return explicit.performAction(AccessibilityNodeInfo.ACTION_CLICK)?"Bouton Short suivant actionné":"Bouton suivant refusé";
   if(downCount==1)return down.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN.getId())?"Défilement bas demandé":"Défilement bas refusé";
   if(downCount==0&&forwardCount==1)return forward.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)?"Défilement avant demandé":"Défilement avant refusé";
   return "Aucune cible de défilement unique ; aucune action";
  }finally{for(AccessibilityNodeInfo n:nodes)n.recycle();}
 }
}