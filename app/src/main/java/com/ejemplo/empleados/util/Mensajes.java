package com.ejemplo.empleados.util;

import android.view.View;

import androidx.core.content.ContextCompat;

import com.ejemplo.empleados.R;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.DatabaseError;

/** Mensajes de éxito y error claros para el usuario. */
public final class Mensajes {

    public static final String SIN_CONEXION =
            "Sin conexión a Internet. Revise su red e inténtelo de nuevo.";

    private Mensajes() { }

    /** Traduce un error de una operación (Task) a un mensaje entendible. */
    public static String de(Exception e) {
        String msg = e == null || e.getMessage() == null ? "" : e.getMessage();
        String m = msg.toLowerCase();
        if (m.contains("permission")) {
            return "Permiso denegado: revise las reglas de seguridad de la base de datos.";
        }
        if (m.contains("network") || m.contains("disconnect") || m.contains("timeout")) {
            return SIN_CONEXION;
        }
        return "Ocurrió un error: " + msg;
    }

    /** Traduce un DatabaseError (onCancelled) a un mensaje entendible. */
    public static String de(DatabaseError error) {
        switch (error.getCode()) {
            case DatabaseError.PERMISSION_DENIED:
                return "Permiso denegado: revise las reglas de seguridad de la base de datos.";
            case DatabaseError.NETWORK_ERROR:
            case DatabaseError.DISCONNECTED:
                return SIN_CONEXION;
            default:
                return "Error al leer los datos: " + error.getMessage();
        }
    }

    public static void exito(View raiz, String texto) {
        Snackbar.make(raiz, texto, Snackbar.LENGTH_SHORT)
                .setBackgroundTint(ContextCompat.getColor(raiz.getContext(), R.color.exito))
                .show();
    }

    public static void error(View raiz, String texto) {
        Snackbar.make(raiz, texto, Snackbar.LENGTH_LONG)
                .setBackgroundTint(ContextCompat.getColor(raiz.getContext(), R.color.error))
                .show();
    }
}
