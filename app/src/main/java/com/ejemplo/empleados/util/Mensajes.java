package com.ejemplo.empleados.util;

import android.view.View;

import androidx.core.content.ContextCompat;

import com.ejemplo.empleados.R;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.database.DatabaseError;

/** Mensajes de éxito y error claros para el usuario. */
public final class Mensajes {

    public static final String SIN_CONEXION =
            "Sin conexión a Internet. Revise su red e inténtelo de nuevo.";

    public static final String PERMISO_DENEGADO =
            "Permiso denegado por las reglas de seguridad: solo quien creó el registro puede modificarlo o eliminarlo.";

    private Mensajes() { }

    /** Traduce un error de Firebase Authentication. */
    public static String deAuth(Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Ya existe una cuenta con ese correo. Inicie sesión.";
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "La contraseña es muy débil: use al menos 6 caracteres.";
        }
        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Correo o contraseña incorrectos.";
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return "Demasiados intentos. Espere unos minutos e inténtelo de nuevo.";
        }
        if (e instanceof FirebaseNetworkException) {
            return SIN_CONEXION;
        }
        return de(e);
    }

    /** Traduce un error de una operación (Task) a un mensaje entendible. */
    public static String de(Exception e) {
        String msg = e == null || e.getMessage() == null ? "" : e.getMessage();
        String m = msg.toLowerCase();
        if (m.contains("permission")) {
            return PERMISO_DENEGADO;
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
                return "Permiso denegado: inicie sesión para ver los empleados.";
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
