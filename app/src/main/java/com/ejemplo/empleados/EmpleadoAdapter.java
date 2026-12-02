package com.ejemplo.empleados;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ejemplo.empleados.databinding.ItemEmpleadoBinding;
import com.ejemplo.empleados.model.Empleado;
import com.ejemplo.empleados.util.Ui;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

/** Adaptador del RecyclerView con filtro por nombre o departamento. */
public class EmpleadoAdapter extends RecyclerView.Adapter<EmpleadoAdapter.VH> {

    public interface Listener {
        void onEditar(Empleado empleado);
        void onEliminar(Empleado empleado);
    }

    private final Listener listener;
    private final List<Empleado> todos = new ArrayList<>();
    private final List<Empleado> visibles = new ArrayList<>();
    private String texto = "";
    private boolean porDepartamento = false;
    private final String uidActual;

    public EmpleadoAdapter(Listener listener, String uidActual) {
        this.uidActual = uidActual;
        this.listener = listener;
    }

    /** Llamado cada vez que Firebase notifica un cambio. */
    public void setDatos(List<Empleado> lista) {
        todos.clear();
        todos.addAll(lista);
        aplicarFiltro();
    }

    public void setFiltro(String texto, boolean porDepartamento) {
        this.texto = Ui.normalizar(texto);
        this.porDepartamento = porDepartamento;
        aplicarFiltro();
    }

    public int totalVisibles() { return visibles.size(); }
    public int total() { return todos.size(); }

    @SuppressLint("NotifyDataSetChanged")
    private void aplicarFiltro() {
        visibles.clear();
        for (Empleado e : todos) {
            if (texto.isEmpty()) {
                visibles.add(e);
            } else if (porDepartamento) {
                if (Ui.normalizar(e.getDepartamento()).contains(texto)) visibles.add(e);
            } else if (Ui.normalizar(e.getNombreCompleto()).contains(texto)) {
                visibles.add(e);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEmpleadoBinding b = ItemEmpleadoBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Empleado e = visibles.get(position);
        h.b.txtIniciales.setText(iniciales(e));
        h.b.txtNombre.setText(e.getNombreCompleto().trim());
        boolean propio = e.esDe(uidActual);
        h.b.txtPropietario.setText(propio ? R.string.propio : R.string.ajeno);
        h.b.txtPropietario.setTextColor(propio
                ? ContextCompat.getColor(h.b.getRoot().getContext(), R.color.primario)
                : MaterialColors.getColor(h.b.txtPropietario,
                        com.google.android.material.R.attr.colorOnSurfaceVariant));
        h.b.txtPuesto.setText(e.getPuesto() + " · " + e.getDepartamento());
        h.b.txtCorreo.setText(e.getCorreo() + "  ·  " + e.getTelefono());
        h.b.txtSalario.setText(Ui.moneda(e.getSalario()));
        h.b.txtFecha.setText("Ingreso: " + e.getFechaIngreso());
        h.b.getRoot().setOnClickListener(v -> listener.onEditar(e));
        h.b.btnEliminar.setOnClickListener(v -> listener.onEliminar(e));
    }

    @Override
    public int getItemCount() {
        return visibles.size();
    }

    private static String iniciales(Empleado e) {
        String n = e.getNombre() == null || e.getNombre().isEmpty() ? "" : e.getNombre().substring(0, 1);
        String a = e.getApellido() == null || e.getApellido().isEmpty() ? "" : e.getApellido().substring(0, 1);
        return (n + a).toUpperCase();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemEmpleadoBinding b;
        VH(ItemEmpleadoBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
