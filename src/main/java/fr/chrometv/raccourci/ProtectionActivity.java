package fr.chrometv.raccourci;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import android.view.View;

public final class ProtectionActivity extends Activity {
    private SharedPreferences prefs;
    private TextView status;
    private boolean leaving;
    private int dp(int x) { return Math.round(x*getResources().getDisplayMetrics().density); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("chrome_tv_pin",MODE_PRIVATE);
        if (!prefs.contains("pin")) { finish(); return; }
        LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setGravity(Gravity.CENTER); l.setPadding(dp(36),dp(12),dp(36),dp(12)); l.setBackgroundColor(0xff10141c);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(l); setContentView(scroll);
        TextView title=new TextView(this); title.setText("Protection globale"); title.setTextSize(26); title.setTextColor(Color.WHITE); l.addView(title);
        status=new TextView(this); status.setTextColor(Color.WHITE); status.setTextSize(16); l.addView(status);
        CheckBox chrome=new CheckBox(this); chrome.setText("Verrouiller Google Chrome"); chrome.setTextColor(Color.WHITE); chrome.setChecked(prefs.getBoolean("guard_chrome",true)); l.addView(chrome);
        CheckBox settings=new CheckBox(this); settings.setText("Verrouiller les paramètres Android"); settings.setTextColor(Color.WHITE); settings.setChecked(prefs.getBoolean("guard_settings",false)); l.addView(settings);
        TextView note=new TextView(this); note.setText("Activez le service Chrome TV dans Accessibilité. Testez Chrome avant de verrouiller les paramètres. Aucun contenu de page ou saisie n’est lu."); note.setTextColor(0xffc7d2e3); note.setGravity(Gravity.CENTER); l.addView(note);
        chrome.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("guard_chrome",on).apply(); GuardService.clearGrant();});
        settings.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("guard_settings",on).apply(); GuardService.clearGrant();});
        Button enable=new Button(this); enable.setText("Ouvrir les réglages d’accessibilité"); l.addView(enable);
        enable.setOnClickListener(v->{try { GuardService.grantNext("settings"); leaving=true; startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); finish(); } catch(RuntimeException e) { leaving=false; GuardService.clearGrant(); status.setText("Ouvrez Paramètres > Accessibilité manuellement."); }});
        Button off=new Button(this); off.setText("Désactiver les deux protections"); l.addView(off);
        off.setOnClickListener(v->{chrome.setChecked(false); settings.setChecked(false); prefs.edit().putBoolean("guard_chrome",false).putBoolean("guard_settings",false).apply(); GuardService.clearGrant();});
        Button close=new Button(this); close.setText("Retour à l’accueil"); l.addView(close); close.setOnClickListener(v->finish());
        chrome.requestFocus();
    }
    @Override protected void onResume() { super.onResume(); if(status!=null) status.setText(GuardService.connected?"Service d’accessibilité actif":"Service d’accessibilité inactif"); }
    @Override protected void onPause() { super.onPause(); if(!leaving) finish(); }
}
