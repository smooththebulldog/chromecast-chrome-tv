package fr.chrometv.raccourci;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;

public final class MainActivity extends Activity {
    private enum Mode { CREATE, CONFIRM, UNLOCK, CHANGE_AUTH, CHANGE_NEW, CHANGE_CONFIRM, PROTECT_AUTH }
    private Mode mode;
    private SharedPreferences prefs;
    private String pending = "", entry = "";
    private final Handler timer = new Handler(Looper.getMainLooper());
    private TextView heading, prompt, dots, status;
    private Button submit, change, protect;
    private final Button[] keys = new Button[12];
    private boolean leaving, wasLocked;
    private final Runnable tick = new Runnable() { public void run() { refresh(); timer.postDelayed(this, 250); } };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        prefs = getSharedPreferences("chrome_tv_pin", MODE_PRIVATE);
        mode = prefs.contains("pin") ? Mode.UNLOCK : Mode.CREATE;
        buildUI(); refresh(); keys[0].requestFocus();
    }
    @Override protected void onResume() { super.onResume(); timer.removeCallbacks(tick); timer.post(tick); }
    @Override protected void onPause() {
        timer.removeCallbacks(tick);
        entry = ""; pending = "";
        if (!leaving) { mode = prefs.contains("pin") ? Mode.UNLOCK : Mode.CREATE; refresh(); }
        super.onPause();
    }
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView label(int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private GradientDrawable shape(int fill, int stroke) {
        GradientDrawable d = new GradientDrawable(); d.setColor(fill); d.setCornerRadius(dp(10)); d.setStroke(dp(2), stroke); return d;
    }
    private Button button(String text) {
        Button b = new Button(this); b.setText(text); b.setTextColor(Color.WHITE); b.setTextSize(19); b.setAllCaps(false);
        b.setMinHeight(0); b.setMinimumHeight(0); b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(dp(6),0,dp(6),0);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{-android.R.attr.state_enabled},shape(0xff202530,0xff333b49));
        bg.addState(new int[]{android.R.attr.state_focused},shape(0xff1259a0,0xff7ac7ff));
        bg.addState(new int[]{},shape(0xff252e3d,0xff46556b));
        b.setBackground(bg); b.setFocusable(true); return b;
    }
    private void add(LinearLayout l, View v, int width, int height, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width<0?width:dp(width), height<0?height:dp(height));
        p.gravity=Gravity.CENTER; p.topMargin=dp(margin); l.addView(v,p);
    }
    private void buildUI() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(0xff10141c);
        LinearLayout body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setGravity(Gravity.CENTER);
        body.setPadding(dp(24),dp(10),dp(24),dp(10)); scroll.addView(body); setContentView(scroll);
        ImageView icon = new ImageView(this); icon.setImageResource(R.drawable.ic_launcher); icon.setContentDescription("Chrome TV");
        add(body,icon,44,44,0);
        heading=label(24,Color.WHITE,true); heading.setText("Chrome TV"); add(body,heading,-1,-2,2);
        prompt=label(15,0xffc7d2e3,false); add(body,prompt,-1,-2,2);
        dots=label(25,0xffe6f4ff,true); dots.setLetterSpacing(0.20f); add(body,dots,-1,35,3);
        String[] names={"1","2","3","4","5","6","7","8","9","Effacer","0","⌫"};
        for(int row=0;row<4;row++) {
            LinearLayout line=new LinearLayout(this); line.setGravity(Gravity.CENTER);
            for(int col=0;col<3;col++) {
                final int i=row*3+col; Button b=button(names[i]); keys[i]=b; b.setId(View.generateViewId());
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(96),dp(42)); p.setMargins(dp(4),dp(3),dp(4),dp(3)); line.addView(b,p);
                b.setOnClickListener(v -> key(i==9?"C":i==11?"B":names[i]));
            }
            add(body,line,-2,-2,0);
        }
        submit=button("Valider"); submit.setId(View.generateViewId()); add(body,submit,308,42,4); submit.setOnClickListener(v->validate());
        change=button("Modifier le code"); change.setId(View.generateViewId()); add(body,change,308,36,5); change.setOnClickListener(v->{entry=""; pending=""; mode=Mode.CHANGE_AUTH; status.setText(""); refresh(); keys[0].requestFocus();});
        protect=button("Protection globale"); protect.setId(View.generateViewId()); add(body,protect,308,36,5); protect.setOnClickListener(v->{entry=""; pending=""; mode=Mode.PROTECT_AUTH; status.setText(""); refresh(); keys[0].requestFocus();});
        status=label(14,0xffffa7a7,false); add(body,status,-1,30,3);
        for(int i=0;i<12;i++) {
            if(i%3>0) keys[i].setNextFocusLeftId(keys[i-1].getId());
            if(i%3<2) keys[i].setNextFocusRightId(keys[i+1].getId());
            if(i>=3) keys[i].setNextFocusUpId(keys[i-3].getId());
            keys[i].setNextFocusDownId(i<9?keys[i+3].getId():submit.getId());
        }
        submit.setNextFocusUpId(keys[10].getId()); change.setNextFocusUpId(submit.getId()); change.setNextFocusDownId(protect.getId()); protect.setNextFocusUpId(change.getId());
    }
    private long remaining() { return PinSecurity.remaining(prefs.getLong("until",0),System.currentTimeMillis()); }
    private boolean authMode() { return mode==Mode.UNLOCK || mode==Mode.CHANGE_AUTH || mode==Mode.PROTECT_AUTH; }
    private void refresh() {
        if(prompt==null) return;
        long rem=remaining(); boolean enabled=rem==0;
        String p;
        switch(mode) {
            case CREATE: p="Créez un code de 4 ou 6 chiffres"; break;
            case CONFIRM: p="Confirmez votre code"; break;
            case CHANGE_AUTH: p="Saisissez votre ancien code"; break;
            case PROTECT_AUTH: p="Confirmez votre PIN pour les réglages"; break;
            case CHANGE_NEW: p="Créez le nouveau code (4 ou 6 chiffres)"; break;
            case CHANGE_CONFIRM: p="Confirmez le nouveau code"; break;
            default: p="Saisissez votre code de sécurité";
        }
        prompt.setText(enabled?p:"Accès temporairement bloqué : " + ((rem+999)/1000) + " s");
        StringBuilder s=new StringBuilder(); int slots=Math.max(4,entry.length());
        for(int i=0;i<slots;i++) s.append(i<entry.length()?"●":"–"); dots.setText(s);
        for(Button b:keys) b.setEnabled(enabled);
        submit.setEnabled(enabled); change.setEnabled(enabled); change.setVisibility(mode==Mode.UNLOCK?View.VISIBLE:View.GONE); protect.setVisibility(mode==Mode.UNLOCK?View.VISIBLE:View.GONE); protect.setEnabled(enabled);
        submit.setNextFocusDownId(mode==Mode.UNLOCK?change.getId():submit.getId());
        submit.setText(mode==Mode.UNLOCK?"Déverrouiller":"Valider");
        if(wasLocked && enabled) { status.setText(""); keys[0].requestFocus(); }
        wasLocked=!enabled;
    }
    private void key(String k) {
        if(remaining()>0) return;
        if(k.equals("C")) entry="";
        else if(k.equals("B")) { if(!entry.isEmpty()) entry=entry.substring(0,entry.length()-1); }
        else if(entry.length()<6) entry+=k;
        status.setText(""); refresh();
    }
    private boolean savePin(String pin) {
        try { return prefs.edit().putString("pin",PinSecurity.create(pin)).putInt("errors",0).remove("until").commit(); }
        catch(RuntimeException e) { return false; }
    }
    private void validate() {
        if(remaining()>0 || leaving) return;
        if(!PinSecurity.valid(entry)) { status.setText("Le code doit contenir 4 ou 6 chiffres."); return; }
        if(authMode()) {
            boolean ok;
            try { ok=PinSecurity.verify(entry,prefs.getString("pin",null)); }
            catch(RuntimeException e) { status.setText("Vérification indisponible."); return; }
            entry="";
            if(!ok) {
                int errors=prefs.getInt("errors",0)+1;
                SharedPreferences.Editor ed=prefs.edit();
                if(errors>=PinSecurity.MAX_ERRORS) ed.putInt("errors",0).putLong("until",System.currentTimeMillis()+PinSecurity.LOCK_MS);
                else ed.putInt("errors",errors);
                if(!ed.commit()) { finish(); return; }
                status.setText(errors>=3?"Trop de tentatives. Patientez 30 secondes.":"Code incorrect. Encore "+(3-errors)+" tentative(s).");
            } else {
                if(!prefs.edit().putInt("errors",0).remove("until").commit()) { finish(); return; }
                if(mode==Mode.UNLOCK) { launchChrome(); return; }
                if(mode==Mode.PROTECT_AUTH) { leaving=true; startActivity(new Intent(this,ProtectionActivity.class)); finish(); return; }
                mode=Mode.CHANGE_NEW; status.setText("");
            }
        } else if(mode==Mode.CREATE || mode==Mode.CHANGE_NEW) {
            pending=entry; entry=""; mode=mode==Mode.CREATE?Mode.CONFIRM:Mode.CHANGE_CONFIRM; status.setText("");
        } else {
            boolean first=mode==Mode.CONFIRM;
            if(!pending.equals(entry)) { entry=""; status.setText("Les codes ne correspondent pas."); refresh(); return; }
            if(!savePin(entry)) { entry=""; status.setText("Enregistrement impossible."); refresh(); return; }
            entry=""; pending=""; mode=Mode.UNLOCK;
            if(first) { launchChrome(); return; }
            status.setText("Code modifié. Saisissez-le pour ouvrir Chrome.");
        }
        refresh(); if(remaining()==0) keys[0].requestFocus();
    }
    private void launchChrome() {
        Intent launch=new Intent(Intent.ACTION_MAIN); launch.setClassName("com.android.chrome","com.google.android.apps.chrome.Main"); launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { GuardService.grantNext("chrome"); leaving=true; startActivity(launch); finish(); }
        catch (RuntimeException e) { GuardService.clearGrant(); leaving=false; mode=Mode.UNLOCK; entry=""; pending=""; status.setText("Impossible d'ouvrir Google Chrome."); refresh(); }
    }
    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if(code>=KeyEvent.KEYCODE_0 && code<=KeyEvent.KEYCODE_9) { key(Integer.toString(code-KeyEvent.KEYCODE_0)); return true; }
        if(code>=KeyEvent.KEYCODE_NUMPAD_0 && code<=KeyEvent.KEYCODE_NUMPAD_9) { key(Integer.toString(code-KeyEvent.KEYCODE_NUMPAD_0)); return true; }
        if(code==KeyEvent.KEYCODE_DEL) { key("B"); return true; }
        return super.onKeyDown(code,event);
    }
    @Override public void onBackPressed() {
        if(mode==Mode.UNLOCK || mode==Mode.CREATE) { finish(); return; }
        entry=""; pending=""; mode=prefs.contains("pin")?Mode.UNLOCK:Mode.CREATE; status.setText(""); refresh(); keys[0].requestFocus();
    }
}
