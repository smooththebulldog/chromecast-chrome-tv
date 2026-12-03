package fr.chrometv.raccourci;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
public final class ChromeGuard extends Service {
    static boolean running;
    private static ChromeGuard instance;
    private final GuardState state=new GuardState();
    private final Handler h=new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private WindowManager wm;
    private LinearLayout gate;
    private TextView dots,info;
    private String entry="";
    private long cursor;
    private boolean registered;
    private static final String CHANNEL="chrome_guard";
    static boolean usageAllowed(Context c){
        AppOpsManager a=(AppOpsManager)c.getSystemService(APP_OPS_SERVICE);
        return a!=null && a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;
    }
    static boolean allowed(Context c){return usageAllowed(c)&&Settings.canDrawOverlays(c);}
    static void authorizeLaunch(){if(instance!=null)instance.state.grant(SystemClock.elapsedRealtime());}
    static void cancelLaunch(){if(instance!=null)instance.state.cancel();}
    private final BroadcastReceiver screen=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){state.reset();hide();cursor=System.currentTimeMillis();}};
    @Override public void onCreate(){
        super.onCreate();prefs=getSharedPreferences("chrome_tv_pin",MODE_PRIVATE);wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        if(Build.VERSION.SDK_INT>=26){NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Protection Chrome TV",NotificationManager.IMPORTANCE_LOW));}
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        b.setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("Chrome TV — protection locale").setContentText("Protection facultative en cours").setContentIntent(open).setOngoing(true);
        try{if(Build.VERSION.SDK_INT>=34)startForeground(42,b.build(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(42,b.build());}
        catch(RuntimeException e){stopSelf();return;}
        if(!allowed(this)||!prefs.contains("pin")){stopSelf();return;}
        IntentFilter filter=new IntentFilter();filter.addAction(Intent.ACTION_SCREEN_OFF);filter.addAction(Intent.ACTION_SCREEN_ON);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,filter);registered=true;
        instance=this;running=true;cursor=System.currentTimeMillis()-1000;
        h.post(poll);
    }
    @Override public int onStartCommand(Intent i,int flags,int id){return START_NOT_STICKY;}
    @Override public IBinder onBind(Intent i){return null;}
    private final Runnable poll=new Runnable(){public void run(){
        if(!running)return;
        try{
            if(!allowed(ChromeGuard.this)){stopSelf();return;}
            PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
            if(!pm.isInteractive()){state.reset();hide();cursor=System.currentTimeMillis();h.postDelayed(this,1500);return;}
            long now=System.currentTimeMillis();if(now<cursor){state.reset();cursor=now-1000;}
            UsageStatsManager um=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
            UsageEvents ev=um.queryEvents(cursor,now);
            if(ev!=null){UsageEvents.Event e=new UsageEvents.Event();while(ev.hasNextEvent()){ev.getNextEvent(e);int type=e.getEventType();
                if(type==UsageEvents.Event.MOVE_TO_FOREGROUND||type==UsageEvents.Event.MOVE_TO_BACKGROUND)
                    state.event(e.getPackageName(),type==UsageEvents.Event.MOVE_TO_FOREGROUND,SystemClock.elapsedRealtime());
            }cursor=now;}
            if(state.locked()){if(gate==null)show();else refresh();}else hide();
        }catch(RuntimeException e){hide();stopSelf();return;}
        h.postDelayed(this,500);
    }};
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String t,int size){TextView v=new TextView(this);v.setText(t);v.setTextColor(Color.WHITE);v.setTextSize(size);v.setGravity(Gravity.CENTER);return v;}
    private Button btn(String t,Runnable r){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setOnClickListener(v->r.run());b.setFocusable(true);return b;}
    private void show(){
        entry="";
        LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(Gravity.CENTER);l.setBackgroundColor(0xff10141c);l.setPadding(dp(16),dp(10),dp(16),dp(10));
        l.addView(text("Chrome TV — Accès protégé",25));dots=text("",24);l.addView(dots);
        Button first=null;
        String[] names={"1","2","3","4","5","6","7","8","9","Effacer","0","Retour"};
        for(int row=0;row<4;row++){LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER);
            for(int col=0;col<3;col++){String k=names[row*3+col];Button b=btn(k,()->{
                if("Retour".equals(k)){if(!entry.isEmpty())entry=entry.substring(0,entry.length()-1);}
                else if("Effacer".equals(k))entry="";
                else if(entry.length()<6 && remaining()==0)entry+=k;
                refresh();
            });if(first==null)first=b;line.addView(b,new LinearLayout.LayoutParams(dp(96),dp(44)));}
            l.addView(line);
        }
        l.addView(btn("Valider",this::validate),new LinearLayout.LayoutParams(dp(288),dp(44)));
        l.addView(btn("Quitter vers l’accueil",this::home),new LinearLayout.LayoutParams(dp(288),dp(44)));
        info=text("",15);l.addView(info);
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,type,WindowManager.LayoutParams.FLAG_SECURE,PixelFormat.OPAQUE);
        wm.addView(l,p);gate=l;if(first!=null)first.requestFocus();refresh();
    }
    private void home(){try{Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_HOME);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}catch(RuntimeException e){if(info!=null)info.setText("Utilisez la touche Accueil de la télécommande.");}}
    private long remaining(){return PinSecurity.remaining(prefs.getLong("until",0),System.currentTimeMillis());}
    private void refresh(){if(gate==null)return;StringBuilder s=new StringBuilder();for(int i=0;i<Math.max(4,entry.length());i++)s.append(i<entry.length()?"●":"–");dots.setText(s);long r=remaining();if(r>0)info.setText("Réessayez dans "+((r+999)/1000)+" s");else if(info.getText().toString().startsWith("Réessayez"))info.setText("");}
    private void validate(){
        if(remaining()>0)return;
        if(!PinSecurity.valid(entry)){info.setText("4 ou 6 chiffres requis.");return;}
        boolean ok=PinSecurity.verify(entry,prefs.getString("pin",null));entry="";
        if(ok){if(prefs.edit().putInt("errors",0).remove("until").commit()){state.unlock();hide();}}
        else{int n=prefs.getInt("errors",0)+1;SharedPreferences.Editor ed=prefs.edit();if(n>=PinSecurity.MAX_ERRORS)ed.putInt("errors",0).putLong("until",System.currentTimeMillis()+PinSecurity.LOCK_MS);else ed.putInt("errors",n);ed.commit();info.setText("Code incorrect.");refresh();}
    }
    private void hide(){if(gate!=null){try{wm.removeViewImmediate(gate);}catch(RuntimeException ignored){}gate=null;}entry="";}
    @Override public void onDestroy(){running=false;if(instance==this)instance=null;h.removeCallbacksAndMessages(null);hide();if(registered)unregisterReceiver(screen);super.onDestroy();}
}
