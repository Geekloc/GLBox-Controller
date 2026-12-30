package fr.glbox;
import android.app.*; import android.content.*; import android.os.*; import android.text.InputType;
import android.widget.*; import android.view.Gravity; import android.graphics.drawable.GradientDrawable;
import java.net.*;

public class Main extends Activity {
  static final int OR = 0xFFC9A45C, FOND = 0xFF1C1B19, CREME = 0xFFF5EFE0;
  TextView journal; SharedPreferences p;
  final SharedPreferences.OnSharedPreferenceChangeListener suivi = (s, k) -> runOnUiThread(this::afficher);

  public void onCreate(Bundle b) {
    super.onCreate(b);
    p = getSharedPreferences("glbox", 0);
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(48, 80, 48, 48);
    ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.logo); l.addView(logo, -1, 360);
    TextView t = texte("GL BOX CONTROLLER", 22, OR); t.setGravity(Gravity.CENTER); l.addView(t);
    EditText code = new EditText(this); code.setHint("Code d’appairage"); code.setTextColor(CREME); code.setHintTextColor(OR);
    code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); code.setText(p.getString("code", "")); l.addView(code);
    bouton(l, "Connecter", () -> {
      p.edit().putString("code", code.getText().toString().trim()).remove("journal").remove("dernier").apply();
      stopService(new Intent(this, Veille.class)); startForegroundService(new Intent(this, Veille.class));
    });
    bouton(l, "Demander l’état", () -> envoyer("etat"));
    bouton(l, "Relancer le logiciel", () -> confirmer("logiciel"));
    bouton(l, "Redémarrer la Surface", () -> confirmer("surface"));
    l.addView(texte("Historique", 18, OR));
    journal = texte("", 15, CREME); l.addView(journal);
    ScrollView s = new ScrollView(this); s.setBackgroundColor(FOND); s.addView(l); setContentView(s);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    p.registerOnSharedPreferenceChangeListener(suivi);
    if (!p.getString("code", "").isEmpty()) startForegroundService(new Intent(this, Veille.class));
    afficher();
  }
  void afficher() { journal.setText(p.getString("journal", "Aucun message.")); }
  TextView texte(String s, int taille, int couleur) { TextView v = new TextView(this); v.setText(s); v.setTextSize(taille); v.setTextColor(couleur); v.setPadding(0, 24, 0, 12); return v; }
  void bouton(LinearLayout l, String s, Runnable action) {
    Button v = new Button(this); v.setText(s); v.setTextColor(FOND);
    GradientDrawable d = new GradientDrawable(); d.setColor(OR); d.setCornerRadius(60); v.setBackground(d);
    v.setOnClickListener(x -> action.run());
    LinearLayout.LayoutParams m = new LinearLayout.LayoutParams(-1, -2); m.topMargin = 24; l.addView(v, m);
  }
  void confirmer(String c) { new AlertDialog.Builder(this).setMessage("Confirmer le redémarrage ?").setPositiveButton("Oui", (d, w) -> envoyer(c)).setNegativeButton("Non", null).show(); }
  void envoyer(String commande) {
    new Thread(() -> {
      String r = "Commande envoyée";
      try {
        HttpURLConnection c = (HttpURLConnection) new URL("https://ntfy.sh/glbox-" + p.getString("code", "") + "-c").openConnection();
        c.setDoOutput(true); c.getOutputStream().write(commande.getBytes("UTF-8"));
        if (c.getResponseCode() != 200) r = "Échec de l’envoi";
      } catch (Exception e) { r = "Pas de connexion"; }
      String m = r; runOnUiThread(() -> Toast.makeText(this, m, 0).show());
    }).start();
  }
}
