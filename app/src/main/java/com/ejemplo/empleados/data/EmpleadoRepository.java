package com.ejemplo.empleados.data;

import com.ejemplo.empleados.model.Empleado;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DatabaseReference;

/** Las cuatro operaciones CRUD sobre el nodo /empleados. */
public class EmpleadoRepository {

    private final DatabaseReference ref;

    public EmpleadoRepository() {
        ref = FirebaseConfig.db().getReference(FirebaseConfig.NODO_EMPLEADOS);
    }

    /** Referencia al nodo raíz, para escuchar cambios (Leer). */
    public DatabaseReference referencia() {
        return ref;
    }

    /**
     * CREAR: push() genera una clave única y setValue() guarda el objeto.
     * Se guarda el uid del usuario con sesión: las reglas solo permiten
     * crear si ese uid coincide con auth.uid.
     */
    public Task<Void> crear(Empleado empleado) {
        DatabaseReference nuevo = ref.push();
        empleado.setId(nuevo.getKey());
        empleado.setUid(Sesion.uid());
        return nuevo.setValue(empleado);
    }

    /** ACTUALIZAR: updateChildren() modifica solo los campos enviados. */
    public Task<Void> actualizar(Empleado empleado) {
        return ref.child(empleado.getId()).updateChildren(empleado.toMap());
    }

    /** ELIMINAR: removeValue() borra el nodo del empleado. */
    public Task<Void> eliminar(String id) {
        return ref.child(id).removeValue();
    }
}
