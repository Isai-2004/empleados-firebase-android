package com.ejemplo.empleados;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.ejemplo.empleados.data.Sesion;
import com.ejemplo.empleados.util.Monitoreo;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * Recibe los mensajes de Firebase Cloud Messaging.
 *
 * - App en primer plano: Android NO muestra la notificación por sí solo,
 *   así que se construye aquí con NotificationCompat.
 * - App en segundo plano: el sistema la muestra en el canal por defecto
 *   (declarado en el AndroidManifest) y este método no se llama.
 */
public class MensajeriaService extends FirebaseMessagingService {

    public static final String CANAL_ID = "avisos_empleados";

    /** Firebase genera un token nuevo (instalación, borrado de datos, etc.). */
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Sesion.guardarToken(token); // solo lo guarda si hay sesión iniciada
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage mensaje) {
        super.onMessageReceived(mensaje);

        String titulo = null;
        String cuerpo = null;
        if (mensaje.getNotification() != null) {
            titulo = mensaje.getNotification().getTitle();
            cuerpo = mensaje.getNotification().getBody();
        }
        // También admite mensajes de "datos" (p. ej. enviados desde una API)
        if (titulo == null) titulo = mensaje.getData().get("titulo");
        if (cuerpo == null) cuerpo = mensaje.getData().get("cuerpo");
        if (titulo == null) titulo = getString(R.string.app_name);
        if (cuerpo == null) cuerpo = "";

        Monitoreo.log("Notificación FCM recibida en primer plano");
        mostrar(titulo, cuerpo);
    }

    @SuppressLint("MissingPermission") // se comprueba justo abajo
    private void mostrar(String titulo, String cuerpo) {
        // Android 13+: sin el permiso POST_NOTIFICATIONS no se puede mostrar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent abrir = new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder n = new NotificationCompat.Builder(this, CANAL_ID)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setColor(ContextCompat.getColor(this, R.color.primario))
                .setContentTitle(titulo)
                .setContentText(cuerpo)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(cuerpo))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi);

        NotificationManagerCompat.from(this)
                .notify((int) System.currentTimeMillis(), n.build());
    }
}
