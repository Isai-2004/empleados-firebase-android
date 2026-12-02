package com.ejemplo.empleados;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/**
 * Vigila la conexión a Internet del dispositivo.
 * (No se usa ".info/connected" para bloquear escrituras porque Firebase
 * cierra la conexión tras ~60 s sin listeners activos y se reconecta
 * sola al escribir: eso daba un falso "Sin conexión".)
 */
public class EmpleadosApp extends Application {

    private static final MutableLiveData<Boolean> estado = new MutableLiveData<>();
    private static ConnectivityManager cm;

    @Override
    public void onCreate() {
        super.onCreate();
        crearCanalNotificaciones();
        cm = getSystemService(ConnectivityManager.class);
        estado.setValue(hayInternet());
        if (cm != null) {
            cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(@NonNull Network network) {
                    estado.postValue(true);
                }

                @Override
                public void onLost(@NonNull Network network) {
                    estado.postValue(false);
                }

                @Override
                public void onCapabilitiesChanged(@NonNull Network network,
                                                  @NonNull NetworkCapabilities caps) {
                    estado.postValue(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
                }
            });
        }
    }

    /** Canal para las notificaciones de FCM (obligatorio desde Android 8). */
    private void crearCanalNotificaciones() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationChannel canal = new NotificationChannel(MensajeriaService.CANAL_ID,
                getString(R.string.canal_nombre), NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription(getString(R.string.canal_descripcion));
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.createNotificationChannel(canal);
    }

    public static boolean estaConectado() {
        return hayInternet();
    }

    public static LiveData<Boolean> estadoConexion() {
        return estado;
    }

    private static boolean hayInternet() {
        if (cm == null) return true;
        Network red = cm.getActiveNetwork();
        if (red == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(red);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
