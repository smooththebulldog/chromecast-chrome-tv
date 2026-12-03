package fr.chrometv.raccourci;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;

public final class GuardService extends AccessibilityService {
    static boolean connected;
    private static String nextGrant="";
    private static long nextUntil;
    static void grantNext(String target) { if(connected){nextGrant=target;nextUntil=SystemClock.elapsedRealtime()+15000;} }
    static void clearGrant(){nextGrant="";nextUntil=0;}
    private String current="",authorized="";
    private boolean screenOff,registered;
    private SharedPreferences prefs;
    private WindowManager wm;
    private LinearLayout gate;
    private TextView dots,message;
    private Button[] keys;
    private Button unlock,home;
    private String entry="";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){if(gate!=null){refresh();handler.postDelayed(this,250);}}};
    private final BroadcastReceiver screen=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())){screenOff=true;authorized="";clearGrant();hide();}
        else if(Intent.ACTION_SCREEN_ON.equals(i.getAction())){screenOff=false;evaluate();}
    }};
    @Override protected void onServiceConnected(){
        super.onServiceConnected(); connected=true; authorized="";clearGrant();
        prefs=getSharedPreferences("chrome_tv_pin",MODE_PRIVATE); wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        if(!registered){IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);filter.addAction(Intent.ACTION_SCREEN_ON);registerReceiver(screen,filter);registered=true;}
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(prefs==null || event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.getPackageName()==null)return;
        String pkg=event.getPackageName().toString();
        if(gate!=null && getPackageName().equals(pkg))return;
        if(GuardPolicy.transientWindow(pkg))return;
        String target=GuardPolicy.target(pkg);
        if(!target.equals(current)){authorized="";hide();current=target;}
        if(!target.isEmpty() && target.equals(nextGrant) && SystemClock.elapsedRealtime()<=nextUntil){authorized=target;clearGrant();}
        else if(!target.isEmpty() && !target.equals(nextGrant)){clearGrant();}
        evaluate();
    }
    private void evaluate(){
        if(prefs==null || screenOff || !GuardPolicy.requiresPin(current,authorized,prefs.getBoolean("guard_chrome",true),prefs.getBoolean("guard_settings",false),prefs.contains("pin"))){hide();return;}
        if(gate==null)show();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int edge){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(8));d.setStroke(dp(2),edge);return d;}
    private Button button(String text){
        Button b=new Button(this);b.setText(text);b.setTextColor(Color.WHITE);b.setTextSize(18);b.setAllCaps(false);b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(4),0,dp(4),0);
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{-android.R.attr.state_enabled},shape(0xff202530,0xff333b49));s.addState(new int[]{android.R.attr.state_focused},shape(0xff1259a0,0xff7ac7ff));s.addState(new int[]{},shape(0xff252e3d,0xff46556b));b.setBackground(s);b.setFocusable(true);b.setId(View.generateViewId());return b;
    }
    private TextView label(String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);return v;}
    private void show(){
        entry="";
        gate=new LinearLayout(this);gate.setOrientation(1);gate.setGravity(Gravity.CENTER);gate.setBackgroundColor(0xff10141c);gate.setPadding(dp(12),dp(8),dp(12),dp(8));
        gate.addView(label("Chrome TV • Accès protégé",24,Color.WHITE));
        gate.addView(label("settings".equals(current)?"Paramètres Android":"Google Chrome",17,0xffc7d2e3));
        dots=label("––––",25,Color.WHITE);gate.addView(dots);
        keys=new Button[12];String[] names={"1","2","3","4","5","6","7","8","9","C","0","⌫"};
        for(int r=0;r<4;r++){LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER);
            for(int c=0;c<3;c++){final int i=r*3+c;Button b=button(names[i]);keys[i]=b;LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(84),dp(40));p.setMargins(dp(4),dp(2),dp(4),dp(2));line.addView(b,p);b.setOnClickListener(v->key(i==11?"B":names[i]));}gate.addView(line);}
        message=label("",15,0xffffa7a7);gate.addView(message);
        unlock=button("Déverrouiller");gate.addView(unlock,new LinearLayout.LayoutParams(dp(276),dp(42)));unlock.setOnClickListener(v->validate());
        home=button("Retour à l’accueil");gate.addView(home,new LinearLayout.LayoutParams(dp(276),dp(42)));home.setOnClickListener(v->goHome());
        for(int i=0;i<12;i++){if(i%3>0)keys[i].setNextFocusLeftId(keys[i-1].getId());if(i%3<2)keys[i].setNextFocusRightId(keys[i+1].getId());if(i>=3)keys[i].setNextFocusUpId(keys[i-3].getId());keys[i].setNextFocusDownId(i<9?keys[i+3].getId():unlock.getId());}
        unlock.setNextFocusUpId(keys[10].getId());unlock.setNextFocusDownId(home.getId());home.setNextFocusUpId(unlock.getId());
        gate.setFocusableInTouchMode(true);
        gate.setOnKeyListener((v,k,e)->{if(k==KeyEvent.KEYCODE_BACK){if(e.getAction()==KeyEvent.ACTION_UP)goHome();return true;}return false;});
        for(Button b:keys)b.setOnKeyListener((v,k,e)->handleKey(k,e));unlock.setOnKeyListener((v,k,e)->handleKey(k,e));home.setOnKeyListener((v,k,e)->handleKey(k,e));
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_SECURE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.OPAQUE);
        try{wm.addView(gate,p);refresh();keys[0].requestFocus();handler.post(tick);}catch(RuntimeException e){gate=null;entry="";}
    }
    private boolean handleKey(int k,KeyEvent e){
        if(k==KeyEvent.KEYCODE_BACK){if(e.getAction()==KeyEvent.ACTION_UP)goHome();return true;}
        if(k>=KeyEvent.KEYCODE_0&&k<=KeyEvent.KEYCODE_9){if(e.getAction()==KeyEvent.ACTION_UP)key(Integer.toString(k-KeyEvent.KEYCODE_0));return true;}
        if(k>=KeyEvent.KEYCODE_NUMPAD_0&&k<=KeyEvent.KEYCODE_NUMPAD_9){if(e.getAction()==KeyEvent.ACTION_UP)key(Integer.toString(k-KeyEvent.KEYCODE_NUMPAD_0));return true;}
        if(k==KeyEvent.KEYCODE_DEL){if(e.getAction()==KeyEvent.ACTION_UP)key("B");return true;}return false;
    }
    private void goHome(){authorized="";clearGrant();if(!performGlobalAction(GLOBAL_ACTION_HOME))message.setText("Appuyez sur Accueil sur la télécommande.");}
    private long remaining(){return PinSecurity.remaining(prefs.getLong("until",0),System.currentTimeMillis());}
    private boolean wasLocked;
    private void refresh(){
        if(gate==null)return;long r=remaining();StringBuilder s=new StringBuilder();for(int i=0;i<Math.max(4,entry.length());i++)s.append(i<entry.length()?"●":"–");dots.setText(s);
        for(Button b:keys)b.setEnabled(r==0);unlock.setEnabled(r==0);
        if(r>0){message.setText("Accès bloqué : "+((r+999)/1000)+" s");if(!wasLocked)home.requestFocus();}
        else if(wasLocked){message.setText("");keys[0].requestFocus();}
        wasLocked=r>0;
    }
    private void key(String k){if(remaining()>0)return;if("C".equals(k))entry="";else if("B".equals(k)){if(!entry.isEmpty())entry=entry.substring(0,entry.length()-1);}else if(entry.length()<6)entry+=k;message.setText("");refresh();}
    private void validate(){
        if(remaining()>0||gate==null)return;
        if(!PinSecurity.valid(entry)){message.setText("Code de 4 ou 6 chiffres requis.");return;}
        boolean ok;try{ok=PinSecurity.verify(entry,prefs.getString("pin",null));}catch(RuntimeException e){message.setText("Vérification indisponible.");return;}entry="";
        if(ok){if(prefs.edit().putInt("errors",0).remove("until").commit()){authorized=current;hide();}return;}
        int errors=prefs.getInt("errors",0)+1;SharedPreferences.Editor ed=prefs.edit();
        if(errors>=3)ed.putInt("errors",0).putLong("until",System.currentTimeMillis()+PinSecurity.LOCK_MS);else ed.putInt("errors",errors);
        if(!ed.commit()){goHome();return;}message.setText("Code incorrect.");refresh();
    }
    private void hide(){handler.removeCallbacks(tick);entry="";wasLocked=false;if(gate!=null){try{wm.removeViewImmediate(gate);}catch(RuntimeException ignored){}gate=null;}}
    @Override public void onInterrupt(){hide();authorized="";clearGrant();}
    @Override public void onDestroy(){connected=false;hide();authorized="";clearGrant();if(registered){unregisterReceiver(screen);registered=false;}super.onDestroy();}
}
