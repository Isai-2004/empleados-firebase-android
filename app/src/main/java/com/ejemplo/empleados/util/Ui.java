package com.ejemplo.empleados.util;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.Normalizer;
import java.util.Locale;

public final class Ui {

    private Ui() { }

    /** Evita que la barra de estado / navegación tapen el contenido (Android 15+). */
    public static void aplicarMargenesSistema(View raiz) {
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Minúsculas y sin tildes, para que "Jose" encuentre "José". */
    public static String normalizar(String s) {
        if (s == null) return "";
        String sinTildes = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim();
    }

    public static String moneda(double valor) {
        return String.format(Locale.US, "L %,.2f", valor);
    }
}
