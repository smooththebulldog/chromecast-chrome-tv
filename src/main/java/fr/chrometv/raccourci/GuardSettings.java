package fr.chrometv.raccourci;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
public final class GuardSettings extends Activity {
    private TextView status;
    private void showSettings(String action, boolean pkg){
        try{Intent i=new Intent(action);if(pkg)i.setData(Uri.parse("package:"+getPackageName()));startActivity(i);}
        catch(RuntimeException e){try{startActivity(new Intent(action));}catch(RuntimeException x){Toast.makeText(this,"Réglage indisponible sur ce téléviseur.",Toast.LENGTH_LONG).show();}}
    }
    private void add(LinearLayout l,String name,Runnable r){Button b=new Button(this);b.setText(name);b.setAllCaps(false);l.addView(b);b.setOnClickListener(v->r.run());}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(Gravity.CENTER);l.setPadding(32,16,32,16);l.setBackgroundColor(0xff10141c);
        ScrollView s=new ScrollView(this);s.setFillViewport(true);s.addView(l);setContentView(s);
        TextView t=new TextView(this);t.setText("Protection globale de Chrome (expérimentale)");t.setTextColor(Color.WHITE);t.setTextSize(23);l.addView(t);
        status=new TextView(this);status.setTextColor(Color.WHITE);l.addView(status);
        add(l,"1. Autoriser l’accès aux statistiques d’utilisation",()->showSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS,false));
        add(l,"2. Autoriser l’affichage par-dessus les applications",()->showSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,true));
        add(l,"3. Activer la protection",()->{
            if(!ChromeGuard.allowed(this)){Toast.makeText(this,"Les deux autorisations sont nécessaires.",Toast.LENGTH_LONG).show();return;}
            try{Intent i=new Intent(this,ChromeGuard.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("Démarrage demandé. Tester Chrome depuis les paramètres.");}
            catch(RuntimeException e){status.setText("Démarrage refusé par Android.");}
        });
        add(l,"Désactiver la protection",()->{stopService(new Intent(this,ChromeGuard.class));status.setText("Protection arrêtée.");});
        add(l,"Retour",this::finish);
        TextView n=new TextView(this);n.setText("Aucune donnée d’usage enregistrée ni transmise. La protection peut être interrompue par Android ou dans les paramètres. Réactiver après un redémarrage. Ne remplace pas un verrouillage système.");n.setTextColor(0xffc7d2e3);l.addView(n);
    }
    @Override protected void onResume(){super.onResume();if(status!=null)status.setText("Accès d’utilisation : "+(ChromeGuard.usageAllowed(this)?"OK":"non autorisé")+" | Affichage : "+(Settings.canDrawOverlays(this)?"OK":"non autorisé")+" | Service : "+(ChromeGuard.running?"actif":"inactif"));}
}
