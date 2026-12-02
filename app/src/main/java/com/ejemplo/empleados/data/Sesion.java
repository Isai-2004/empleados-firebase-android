package com.ejemplo.empleados.data;

import android.util.Log;

import androidx.annotation.Nullable;

import com.ejemplo.empleados.util.Monitoreo;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.ServerValue;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;

/** Sesión del usuario: uid actual, token FCM y cierre de sesión. */
public final class Sesion {

    private static final String TAG = "Sesion";

    /** Nodo donde se guarda el token FCM de cada usuario: usuarios/{uid}. */
    public static final String NODO_USUARIOS = "usuarios";

    private Sesion() { }

    @Nullable
    public static FirebaseUser usuario() {
        return FirebaseAuth.getInstance().getCurrentUser();
    }

    @Nullable
    public static String uid() {
        FirebaseUser u = usuario();
        return u == null ? null : u.getUid();
    }

    public static boolean activa() {
        return usuario() != null;
    }

    /**
     * Se llama al entrar a la lista con sesión iniciada:
     * identifica al usuario en Crashlytics (solo uid) y guarda el token FCM.
     */
    public static void alIniciar() {
        String uid = uid();
        if (uid == null) return;
        Monitoreo.usuario(uid);
        Monitoreo.log("Sesión iniciada; se abre la lista de empleados");

        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(Sesion::guardarToken)
                .addOnFailureListener(e -> Monitoreo.error("No se pudo obtener el token FCM", e));
    }

    /** Guarda el token del dispositivo en usuarios/{uid}. */
    public static void guardarToken(String token) {
        String uid = uid();
        if (uid == null || token == null) return;
        Log.d(TAG, "Token FCM: " + token);
        Map<String, Object> datos = new HashMap<>();
        datos.put("fcmToken", token);
        datos.put("actualizado", ServerValue.TIMESTAMP);
        FirebaseConfig.db().getReference(NODO_USUARIOS).child(uid)
                .updateChildren(datos)
                .addOnFailureListener(e -> Monitoreo.error("No se pudo guardar el token FCM", e));
    }

    public static void cerrar() {
        Monitoreo.log("Cierre de sesión");
        Monitoreo.usuario("");
        FirebaseAuth.getInstance().signOut();
    }
}
