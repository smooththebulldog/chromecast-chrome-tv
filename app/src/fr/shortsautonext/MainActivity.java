package fr.shortsautonext;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.content.*;
import android.provider.Settings;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
public class MainActivity extends Activity {
 static final String PREF="monitor", TV="com.google.android.youtube.tv";
 final Handler h=new Handler();
 TextView status;
 SharedPreferences p;
 @Override public void onCreate(Bundle b){
  super.onCreate(b); p=getSharedPreferences(PREF,0);
  ScrollView sc=new ScrollView(this); LinearLayout root=new LinearLayout(this);
  root.setOrientation(1); root.setPadding(64,36,64,36); root.setBackgroundColor(Color.rgb(20,24,32));
  sc.addView(root); setContentView(sc);
  TextView title=new TextView(this); title.setText("Shorts Auto Next  ·  0.1.4"); title.setTextSize(27); title.setTextColor(Color.WHITE); root.addView(title);
  TextView info=new TextView(this); info.setText("Prototype : activez uniquement pour les Shorts. Une session dure au maximum 30 min. Aucune donnée envoyée."); info.setTextSize(17); root.addView(info);
  status=new TextView(this); status.setTextSize(16); status.setPadding(0,14,0,14); root.addView(status);
  button(root,"1. Autoriser l’accès aux notifications",v->{try{startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(Exception e){Toast.makeText(this,"Réglage indisponible sur cette TV",Toast.LENGTH_LONG).show();}});
  button(root,"2. Autoriser la navigation YouTube",v->{try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception e){Toast.makeText(this,"Réglage indisponible sur cette TV",Toast.LENGTH_LONG).show();}});
  button(root,"3. Activer et ouvrir YouTube",v->{
   if(!allowed()||!navigationAllowed()){Toast.makeText(this,"Les deux autorisations sont requises",Toast.LENGTH_LONG).show();return;}
   Intent yt=getPackageManager().getLeanbackLaunchIntentForPackage(TV);
   if(yt==null)yt=getPackageManager().getLaunchIntentForPackage(TV);
   if(yt==null){Toast.makeText(this,"YouTube TV introuvable",Toast.LENGTH_LONG).show();return;}
   p.edit().putLong("until",SystemClock.elapsedRealtime()+1800000L).putString("status","En attente de YouTube").putString("diag","Aucune donnée reçue").putString("event","Aucune commande").putString("screen","Non observé").putString("shortDiag","Aucun relevé Shorts").putLong("testAt",0).apply();
   try{startActivity(yt);}catch(Exception e){p.edit().putLong("until",0).apply();}
  });
  button(root,"Test flèche bas (une seule fois, après 12 s)",v->{if(!navigationAllowed()){Toast.makeText(this,"Autorisation de navigation requise",Toast.LENGTH_LONG).show();return;}Intent yt=getPackageManager().getLeanbackLaunchIntentForPackage(TV);if(yt==null){Toast.makeText(this,"YouTube absent",Toast.LENGTH_LONG).show();return;}p.edit().putLong("until",0).putLong("testAt",SystemClock.elapsedRealtime()+12000).putString("event","Test : ouvrez un Short avant 12 secondes").apply();startActivity(yt);});
  button(root,"Désactiver",v->{p.edit().putLong("until",0).putLong("testAt",0).putString("status","Désactivé").apply();refresh();});
  TextView note=new TextView(this);note.setText("Ouvrez un Short après activation. Pour arrêter, revenez ici. Le test flèche bas est indépendant de la durée. Le dernier relevé Shorts reste visible après le retour ici.");note.setTextSize(15);root.addView(note);
 }
 void button(LinearLayout root,String label,android.view.View.OnClickListener cb){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setOnClickListener(cb);root.addView(b,new LinearLayout.LayoutParams(-1,-2));}
 boolean allowed(){String s=Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");return s!=null&&s.contains(getPackageName()+"/");}
 boolean navigationAllowed(){String s=Settings.Secure.getString(getContentResolver(),"enabled_accessibility_services");return s!=null&&(s.contains(getPackageName()+"/.ShortsNavigation")||s.contains(getPackageName()+"/"+getPackageName()+".ShortsNavigation"));}
 void refresh(){boolean active=p.getLong("until",0)>SystemClock.elapsedRealtime();status.setText("Accès : "+(allowed()?"autorisé":"non autorisé")+" | Navigation : "+(navigationAllowed()?"autorisée":"non autorisée")+"\n"+(active?"Actif — "+p.getString("status","En attente"):"Désactivé — "+p.getString("status","Prêt"))+"\nÉcran : "+p.getString("screen","—")+"\nDernier relevé Shorts : "+p.getString("shortDiag","—")+"\nSession YouTube : "+p.getString("diag","—")+"\nDernier événement : "+p.getString("event","—"));}
 final Runnable ui=new Runnable(){public void run(){refresh();h.postDelayed(this,1000);}};
 @Override protected void onResume(){super.onResume();h.removeCallbacks(ui);h.post(ui);}
 @Override protected void onPause(){h.removeCallbacks(ui);super.onPause();}
}