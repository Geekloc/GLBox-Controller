package fr.glbox;
import android.app.*; import android.content.*; import android.os.IBinder;
import java.io.*; import java.net.*; import java.text.SimpleDateFormat; import java.util.Date;
import org.json.JSONObject;

public class Veille extends Service {
  volatile boolean actif; volatile HttpURLConnection liaison; Thread fil;
  public IBinder onBind(Intent i) { return null; }

  Notification note(String canal, String texte) {
    return new Notification.Builder(this, canal).setSmallIcon(android.R.drawable.ic_menu_camera)
      .setContentTitle("GL Box").setContentText(texte).setStyle(new Notification.BigTextStyle().bigText(texte))
      .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Main.class), PendingIntent.FLAG_IMMUTABLE)).build();
  }
  public int onStartCommand(Intent i, int f, int id) {
    NotificationManager n = getSystemService(NotificationManager.class);
    n.createNotificationChannel(new NotificationChannel("veille", "Surveillance", NotificationManager.IMPORTANCE_LOW));
    n.createNotificationChannel(new NotificationChannel("alertes", "Alertes", NotificationManager.IMPORTANCE_HIGH));
    startForeground(1, note("veille", "Surveillance active"));
    if (fil == null) { actif = true; fil = new Thread(() -> ecouter(n)); fil.start(); }
    return START_STICKY;
  }
  void ecouter(NotificationManager n) {
    SharedPreferences p = getSharedPreferences("glbox", 0);
    int numero = 2;
    while (actif) {
      try {
        liaison = (HttpURLConnection) new URL("https://ntfy.sh/glbox-" + p.getString("code", "") + "-a/json?since=" + p.getString("dernier", "12h")).openConnection();
        liaison.setReadTimeout(120000);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(liaison.getInputStream(), "UTF-8"))) {
          String ligne;
          while (actif && (ligne = r.readLine()) != null) {
            JSONObject o = new JSONObject(ligne);
            if (!o.optString("event").equals("message")) continue;
            String m = o.getString("message");
            String h = new SimpleDateFormat("dd/MM HH:mm").format(new Date(o.getLong("time") * 1000));
            String j = h + "  " + m + "\n\n" + p.getString("journal", "");
            p.edit().putString("journal", j.substring(0, Math.min(j.length(), 4000))).putString("dernier", o.getString("id")).apply();
            n.notify(numero++, note("alertes", m));
          }
        }
      } catch (Exception e) { /* reconnexion */ }
      try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
    }
  }
  public void onDestroy() { actif = false; fil.interrupt(); new Thread(() -> { if (liaison != null) liaison.disconnect(); }).start(); }
}
