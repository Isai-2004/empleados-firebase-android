package com.ejemplo.empleados.model;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.IgnoreExtraProperties;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Modelo de un empleado. Firebase necesita un constructor vacío y
 * getters/setters públicos para convertir el nodo JSON en este objeto.
 */
@IgnoreExtraProperties
public class Empleado implements Serializable {

    private String id;
    private String uid;          // uid del usuario que lo creó (dueño del registro)
    private String nombre;
    private String apellido;
    private String puesto;
    private String departamento;
    private String correo;
    private String telefono;
    private double salario;
    private String fechaIngreso; // formato yyyy-MM-dd

    public Empleado() {
        // Requerido por Firebase
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getPuesto() { return puesto; }
    public void setPuesto(String puesto) { this.puesto = puesto; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public double getSalario() { return salario; }
    public void setSalario(double salario) { this.salario = salario; }

    public String getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(String fechaIngreso) { this.fechaIngreso = fechaIngreso; }

    /** true si el registro pertenece al usuario indicado. */
    @Exclude
    public boolean esDe(String otroUid) {
        return uid != null && uid.equals(otroUid);
    }

    /** No se guarda en Firebase (@Exclude), solo se usa en la interfaz. */
    @Exclude
    public String getNombreCompleto() {
        return (nombre == null ? "" : nombre) + " " + (apellido == null ? "" : apellido);
    }

    /** Mapa de campos para updateChildren(). */
    @Exclude
    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("uid", uid);
        m.put("nombre", nombre);
        m.put("apellido", apellido);
        m.put("puesto", puesto);
        m.put("departamento", departamento);
        m.put("correo", correo);
        m.put("telefono", telefono);
        m.put("salario", salario);
        m.put("fechaIngreso", fechaIngreso);
        return m;
    }
}
