package com.ejemplo.empleados.data;

import com.google.firebase.database.FirebaseDatabase;

/** Punto único de acceso a la instancia de Realtime Database. */
public final class FirebaseConfig {

    /**
     * Déjelo vacío si su google-services.json ya incluye "firebase_url"
     * (ocurre si lo descargó DESPUÉS de crear la Realtime Database).
     * Si la app falla con "Can't determine Firebase Database URL", pegue aquí
     * la URL que aparece arriba en la pestaña Datos de la consola, por ejemplo:
     * "https://empleados-su-nombre-default-rtdb.firebaseio.com"
     */
    public static final String DATABASE_URL = "";

    /** Nodo raíz donde se guardan los empleados. */
    public static final String NODO_EMPLEADOS = "empleados";

    private FirebaseConfig() { }

    public static FirebaseDatabase db() {
        if (DATABASE_URL.isEmpty()) {
            return FirebaseDatabase.getInstance();
        }
        return FirebaseDatabase.getInstance(DATABASE_URL);
    }
}
