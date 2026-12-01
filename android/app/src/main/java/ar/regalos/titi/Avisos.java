package ar.regalos.titi;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.util.Calendar;
import java.util.TimeZone;

/** Avisa a la medianoche de Buenos Aires (UTC-3) cuando se habilita cada regalo, del 1 al 24 de diciembre. */
public class Avisos extends BroadcastReceiver {
    static final int ANIO = 2026;
    static final String CANAL = "regalos";

    static long horaDeApertura(int dia) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("America/Argentina/Buenos_Aires"));
        c.clear();
        c.set(ANIO, Calendar.DECEMBER, dia, 0, 0, 0);
        return c.getTimeInMillis();
    }

    static void crearCanal(Context ctx) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CANAL, "Regalos nuevos", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Aviso cuando se puede abrir el regalo del día");
        nm.createNotificationChannel(ch);
    }

    /** Programa el aviso del próximo regalo que todavía no se abrió. */
    static void programar(Context ctx) {
        long ahora = System.currentTimeMillis();
        for (int dia = 1; dia <= 24; dia++) {
            long t = horaDeApertura(dia);
            if (t > ahora) {
                Intent i = new Intent(ctx, Avisos.class).putExtra("dia", dia);
                PendingIntent pi = PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                AlarmManager am = ctx.getSystemService(AlarmManager.class);
                try {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
                } catch (SecurityException e) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
                }
                return;
            }
        }
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        String accion = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(accion) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(accion)) {
            programar(ctx);
            return;
        }
        int dia = intent.getIntExtra("dia", 0);
        if (dia > 0 && System.currentTimeMillis() - horaDeApertura(dia) < 20L * 3600 * 1000) {
            crearCanal(ctx);
            PendingIntent abrir = PendingIntent.getActivity(ctx, 0, new Intent(ctx, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE);
            Notification n = new Notification.Builder(ctx, CANAL)
                    .setSmallIcon(R.drawable.ic_noti)
                    .setColor(0xFF9E1622)
                    .setContentTitle(dia == 24 ? "¡Llegó el último regalo! 🎁" : "¡Ya podés abrir el regalo " + dia + "! 🎁")
                    .setContentText(dia == 24 ? "Feliz Navidad, Titi." : "Tu regalo de hoy te está esperando.")
                    .setContentIntent(abrir)
                    .setAutoCancel(true)
                    .build();
            try { ctx.getSystemService(NotificationManager.class).notify(dia, n); } catch (SecurityException ignored) { }
        }
        programar(ctx);
    }
}
