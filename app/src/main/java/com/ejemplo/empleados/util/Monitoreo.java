package com.ejemplo.empleados.util;

import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.crashlytics.FirebaseCrashlytics;

/**
 * Registro de fallos con Firebase Crashlytics.
 *
 * Privacidad: solo se identifica al usuario por su uid. NUNCA se envía
 * el correo ni la contraseña a Crashlytics.
 */
public final class Monitoreo {

    private static final String TAG = "Monitoreo";

    private Monitoreo() { }

    private static FirebaseCrashlytics c() {
        return FirebaseCrashlytics.getInstance();
    }

    /** Asocia los reportes al uid del usuario (cadena vacía al cerrar sesión). */
    public static void usuario(@Nullable String uid) {
        c().setUserId(uid == null ? "" : uid);
    }

    /** Mensaje que aparece en la pestaña "Registros" del reporte. */
    public static void log(String mensaje) {
        Log.d(TAG, mensaje);
        c().log(mensaje);
    }

    /** Error NO fatal: la app sigue funcionando, pero queda en la consola. */
    public static void error(String contexto, Exception e) {
        Log.w(TAG, contexto, e);
        c().log(contexto);
        c().recordException(e);
    }

    /** Error no fatal de prueba, para verlo en la consola de Crashlytics. */
    public static void errorDePrueba() {
        log("Prueba: se registrará un error no fatal");
        c().setCustomKey("origen", "menu_prueba");
        c().recordException(new IllegalStateException("Error no fatal de prueba (Tarea 3.2)"));
    }

    /** Fallo de prueba: cierra la app. El reporte se envía al volver a abrirla. */
    public static void falloDePrueba() {
        log("Prueba: se provocará un fallo (crash)");
        throw new RuntimeException("Fallo de prueba para Crashlytics (Tarea 3.2)");
    }
}
