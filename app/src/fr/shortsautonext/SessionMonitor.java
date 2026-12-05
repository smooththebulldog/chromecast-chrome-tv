package fr.shortsautonext;
import android.service.notification.NotificationListenerService;
import android.media.MediaMetadata;
import android.media.session.*;
import android.content.*;
import android.os.*;
import java.util.List;
public class SessionMonitor extends NotificationListenerService {
 final Handler h=new Handler(Looper.getMainLooper());
 SharedPreferences p; MediaSessionManager manager;
 boolean connected=false, wasArmed=false, sent=false, advanced=false;
 String item=""; long previous=-1, prevRaw=-1, prevTs=-1, lastSent=0, lastArm=0, lastDiag=0, lastSample=0, lastScreen=0, lastProgress=0;
 @Override public void onListenerConnected(){super.onListenerConnected();p=getSharedPreferences(MainActivity.PREF,0);manager=(MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);connected=true;h.removeCallbacks(tick);h.post(tick);}
 @Override public void onListenerDisconnected(){connected=false;h.removeCallbacks(tick);if(p!=null)p.edit().putLong("until",0).putString("status","Service déconnecté").apply();super.onListenerDisconnected();}
 @Override public void onDestroy(){connected=false;h.removeCallbacks(tick);super.onDestroy();}
 final Runnable tick=new Runnable(){public void run(){if(!connected)return;boolean active=p.getLong("until",0)>SystemClock.elapsedRealtime();try{check();}catch(RuntimeException e){status("Lecture multimédia indisponible : "+e.getClass().getSimpleName());}if(connected)h.postDelayed(this,active?300:1500);}};
 void status(String s){if(!s.equals(p.getString("status","")))p.edit().putString("status",s).apply();}
 void event(String s){p.edit().putString("event",s).apply();}
 void diag(String s,long now,boolean force){if(force||now-lastDiag>=1000){p.edit().putString("diag",s).apply();lastDiag=now;}}
 void resetSamples(){previous=-1;prevRaw=-1;prevTs=-1;advanced=false;lastSample=0;lastProgress=0;}
 void resetItem(){item="";sent=false;lastSent=0;resetSamples();}
 String part(MediaMetadata m,String k){String x=m.getString(k);return x==null?"":x;}
 String state(int n){switch(n){case PlaybackState.STATE_PLAYING:return "lecture";case PlaybackState.STATE_PAUSED:return "pause";case PlaybackState.STATE_BUFFERING:return "chargement";case PlaybackState.STATE_STOPPED:return "arrêt";default:return ""+n;}}
 void check(){
  long now=SystemClock.elapsedRealtime(), until=p.getLong("until",0);
  if(until<=now){if(wasArmed){if(until!=0)status("Session de 30 min terminée");resetItem();}wasArmed=false;return;}
  if(!wasArmed||until!=lastArm){resetItem();wasArmed=true;lastArm=until;lastDiag=0;lastScreen=0;}
  ShortsNavigation.Screen screen=ShortsNavigation.inspect();
  if(now-lastScreen>=1000){p.edit().putString("screen",screen.summary()).apply();lastScreen=now;}
  if(!screen.youtube||screen.menu){resetSamples();status("YouTube non visible ou menu ouvert ; surveillance suspendue");return;}
  MediaController c=null;
  List<MediaController> sessions=manager.getActiveSessions(new ComponentName(this,SessionMonitor.class));
  for(MediaController candidate:sessions){if(MainActivity.TV.equals(candidate.getPackageName())){PlaybackState st=candidate.getPlaybackState();if(st==null)continue;if(c==null)c=candidate;if(st.getState()==PlaybackState.STATE_PLAYING){c=candidate;break;}}}
  if(c==null){resetSamples();status("En attente de YouTube — dernier relevé conservé");return;}
  MediaMetadata m=c.getMetadata(); PlaybackState s=c.getPlaybackState();
  if(m==null||s==null){resetSamples();status("En attente des données YouTube");return;}
  long d=m.getLong(MediaMetadata.METADATA_KEY_DURATION), raw=s.getPosition(), ts=s.getLastPositionUpdateTime(), actions=s.getActions();
  boolean next=(actions&PlaybackState.ACTION_SKIP_TO_NEXT)!=0;
  String key=part(m,MediaMetadata.METADATA_KEY_MEDIA_ID)+"|"+part(m,MediaMetadata.METADATA_KEY_TITLE)+"|"+part(m,MediaMetadata.METADATA_KEY_DISPLAY_TITLE)+"|"+d;
  boolean changed=!key.equals(item);
  if(changed){if(sent)event("Changement de vidéo observé après commande");resetItem();item=key;}
  long pos=raw;
  boolean playing=s.getState()==PlaybackState.STATE_PLAYING;
  boolean fresh=ts>0&&ts<=now&&now-ts<=10000;
  if(playing&&raw>=0&&fresh&&s.getPlaybackSpeed()>0)pos+=(long)((now-ts)*s.getPlaybackSpeed());
  if(d>0&&pos>=0)pos=Math.min(d,pos);
  if(playing||changed||previous<0)diag("Durée "+d+" ms | position "+raw+" ms | estimée "+pos+" ms\nÉtat "+state(s.getState())+" | Suivant "+(next?"OUI":"NON")+" | commandes "+actions+" | âge "+(ts>0&&ts<=now?(now-ts)+" ms":"inconnu"),now,changed);
  if(!screen.shorts){resetSamples();status("Lecteur Shorts non identifié — aucune action");return;}
  if(d>180000){resetSamples();p.edit().putString("shortDiag","Durée incohérente : "+d+" ms ; session possiblement ancienne").apply();status("Données longues incohérentes — attente de données Shorts");return;}
  if(!EndLogic.eligible(d)||raw<0){resetSamples();status("Durée ou position non fournie — surveillance active");return;}
  if(!playing||s.getPlaybackSpeed()<=0){resetSamples();status("YouTube en pause ou chargement — surveillance active");return;}
  if(sent){status(now-lastSent>4500?"Tentative terminée — attente d’une autre vidéo":"Tentative de navigation — attente confirmation");return;}
  if(prevRaw>=0&&raw>prevRaw){advanced=true;lastProgress=now;}
  if(advanced&&!EndLogic.recentProgress(lastProgress,now)){advanced=false;previous=-1;}
  if(now-lastDiag<350||changed)p.edit().putString("shortDiag","Durée "+d+" ms | position "+raw+" ms | état "+state(s.getState())+" | progression "+(advanced?"OUI":"NON")).apply();
  boolean rawEnd=EndLogic.ended(d,prevRaw,raw,advanced,EndLogic.rawTrustworthy(prevRaw,raw,now-lastSample));
  boolean end=rawEnd||EndLogic.ended(d,previous,pos,advanced,fresh);
  if(end){
    String result=ShortsNavigation.advance();
    sent=true;lastSent=now;
    event("Fin ou boucle détectée ; "+result);
    status(result);
  }else if(!advanced){status("En attente de progression réelle du Short");}
  else if(!screen.dpad){status("Flèche bas Android non disponible");}
  else {status("Lecture : "+(pos/1000)+" / "+(d/1000)+" s");}
  previous=pos;prevRaw=raw;prevTs=ts;lastSample=now;
 }
}