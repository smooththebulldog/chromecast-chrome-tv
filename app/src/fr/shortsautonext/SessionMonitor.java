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
 boolean connected=false, wasArmed=false, sent=false;
 String item=""; long previous=-1, lastSent=0, lastActive=0, lastArm=0;
 @Override public void onListenerConnected(){super.onListenerConnected();p=getSharedPreferences(MainActivity.PREF,0);manager=(MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);connected=true;h.removeCallbacks(tick);h.post(tick);}
 @Override public void onListenerDisconnected(){connected=false;h.removeCallbacks(tick);if(p!=null)p.edit().putLong("until",0).putString("status","Service déconnecté").apply();super.onListenerDisconnected();}
 @Override public void onDestroy(){connected=false;h.removeCallbacks(tick);super.onDestroy();}
 final Runnable tick=new Runnable(){public void run(){if(!connected)return;boolean active=p.getLong("until",0)>SystemClock.elapsedRealtime();try{check();}catch(RuntimeException e){status("Lecture multimédia indisponible");}if(connected)h.postDelayed(this,active?300:1500);}};
 void status(String s){if(!s.equals(p.getString("status","")))p.edit().putString("status",s).apply();}
 void stop(String s){p.edit().putLong("until",0).putString("status",s).apply();wasArmed=false;}
 void reset(){item="";previous=-1;sent=false;lastSent=0;lastActive=0;}
 String part(MediaMetadata m,String k){String x=m.getString(k);return x==null?"":x;}
 void check(){
  long now=SystemClock.elapsedRealtime(), until=p.getLong("until",0);
  if(until<=now){if(wasArmed){status("Session terminée");reset();}wasArmed=false;return;}
  if(!wasArmed||until!=lastArm){reset();wasArmed=true;lastArm=until;lastActive=now;}
  MediaController c=null;
  List<MediaController> sessions=manager.getActiveSessions(new ComponentName(this,SessionMonitor.class));
  for(MediaController candidate:sessions){if(MainActivity.TV.equals(candidate.getPackageName())){PlaybackState state=candidate.getPlaybackState();if(state!=null&&state.getState()==PlaybackState.STATE_PLAYING){c=candidate;break;}}}
  if(c==null){previous=-1;status("YouTube en pause ou absent");if(now-lastActive>120000)stop("YouTube inactif depuis 2 min");return;}
  lastActive=now;
  MediaMetadata m=c.getMetadata(); PlaybackState s=c.getPlaybackState();
  if(m==null||s==null||s.getState()!=PlaybackState.STATE_PLAYING){previous=-1;status("En attente des données");return;}
  long d=m.getLong(MediaMetadata.METADATA_KEY_DURATION);
  if(d>180000){stop("Vidéo de plus de 3 minutes détectée");return;}
  if(d<1000||s.getPosition()<0){previous=-1;status("Durée ou position non fournie");return;}
  String key=part(m,MediaMetadata.METADATA_KEY_MEDIA_ID)+"|"+part(m,MediaMetadata.METADATA_KEY_TITLE)+"|"+part(m,MediaMetadata.METADATA_KEY_DISPLAY_TITLE)+"|"+d;
  if(!key.equals(item)){item=key;previous=-1;sent=false;lastSent=0;}
  if(sent){if(now-lastSent>4500)stop("Commande envoyée, changement non confirmé");return;}
  if((s.getActions()&PlaybackState.ACTION_SKIP_TO_NEXT)==0){previous=-1;status("YouTube ne propose pas la commande Suivant");return;}
  long pos=s.getPosition();long ts=s.getLastPositionUpdateTime();
  if(ts>0&&ts<=now&&s.getPlaybackSpeed()>0)pos+=(long)((now-ts)*s.getPlaybackSpeed());
  pos=Math.min(d,pos);
  boolean loop=previous>=Math.max(d-1000,d*8/10)&&pos<Math.min(1500,d/3);
  boolean end=pos>=d;
  if(end||loop){c.getTransportControls().skipToNext();sent=true;lastSent=now;status("Commande Suivant envoyée");}
  else status("Lecture : "+(pos/1000)+" / "+(d/1000)+" s");
  previous=pos;
 }
}