package com.ejemplo.empleados;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ejemplo.empleados.data.EmpleadoRepository;
import com.ejemplo.empleados.databinding.ActivityMainBinding;
import com.ejemplo.empleados.model.Empleado;
import com.ejemplo.empleados.util.Mensajes;
import com.ejemplo.empleados.util.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/** Pantalla principal: LEER (lista en tiempo real), buscar y ELIMINAR. */
public class MainActivity extends AppCompatActivity implements EmpleadoAdapter.Listener {

    private ActivityMainBinding b;
    private EmpleadoAdapter adapter;
    private final EmpleadoRepository repo = new EmpleadoRepository();
    private ValueEventListener escucha;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Ui.aplicarMargenesSistema(b.getRoot());
        setSupportActionBar(b.toolbar);

        adapter = new EmpleadoAdapter(this);
        b.recycler.setLayoutManager(new LinearLayoutManager(this));
        b.recycler.setAdapter(adapter);

        b.fabAgregar.setOnClickListener(v ->
                startActivity(new Intent(this, FormEmpleadoActivity.class)));

        // Búsqueda / filtro
        b.edtBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int bf, int c) { }
            @Override public void afterTextChanged(Editable s) { aplicarFiltro(); }
        });
        b.grupoFiltro.check(R.id.btnFiltroNombre);
        b.grupoFiltro.addOnButtonCheckedListener((g, id, checked) -> {
            if (checked) {
                b.tilBuscar.setHint(id == R.id.btnFiltroDepto
                        ? R.string.buscar_departamento : R.string.buscar_nombre);
                aplicarFiltro();
            }
        });

        // Aviso de conexión
        EmpleadosApp.estadoConexion().observe(this, conectado ->
                b.bannerSinConexion.setVisibility(
                        conectado != null && !conectado ? View.VISIBLE : View.GONE));
    }

    @Override
    protected void onStart() {
        super.onStart();
        b.progreso.setVisibility(View.VISIBLE);
        // LEER: addValueEventListener se dispara al inicio y luego
        // cada vez que cualquier dato bajo /empleados cambia.
        escucha = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Empleado> lista = new ArrayList<>();
                for (DataSnapshot hijo : snapshot.getChildren()) {
                    Empleado e;
                    try {
                        e = hijo.getValue(Empleado.class);
                    } catch (DatabaseException ex) {
                        continue; // nodo con formato distinto (p. ej. creado a mano): se ignora
                    }
                    if (e != null) {
                        if (e.getId() == null) e.setId(hijo.getKey());
                        lista.add(e);
                    }
                }
                lista.sort((x, y) -> Ui.normalizar(x.getNombreCompleto())
                        .compareTo(Ui.normalizar(y.getNombreCompleto())));
                adapter.setDatos(lista);
                b.progreso.setVisibility(View.GONE);
                actualizarEstadoLista();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                b.progreso.setVisibility(View.GONE);
                Mensajes.error(b.getRoot(), Mensajes.de(error));
            }
        };
        repo.referencia().addValueEventListener(escucha);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (escucha != null) repo.referencia().removeEventListener(escucha);
    }

    private void aplicarFiltro() {
        boolean porDepto = b.grupoFiltro.getCheckedButtonId() == R.id.btnFiltroDepto;
        adapter.setFiltro(b.edtBuscar.getText() == null ? "" : b.edtBuscar.getText().toString(), porDepto);
        actualizarEstadoLista();
    }

    private void actualizarEstadoLista() {
        int visibles = adapter.totalVisibles();
        int total = adapter.total();
        b.txtContador.setText(visibles == total
                ? getString(R.string.contador_total, total)
                : getString(R.string.contador_filtro, visibles, total));
        if (total == 0) {
            b.txtVacio.setText(R.string.lista_vacia);
            b.txtVacio.setVisibility(View.VISIBLE);
        } else if (visibles == 0) {
            b.txtVacio.setText(R.string.sin_resultados);
            b.txtVacio.setVisibility(View.VISIBLE);
        } else {
            b.txtVacio.setVisibility(View.GONE);
        }
    }

    // ---- Acciones de la lista ----

    @Override
    public void onEditar(Empleado empleado) {
        Intent i = new Intent(this, FormEmpleadoActivity.class);
        i.putExtra(FormEmpleadoActivity.EXTRA_EMPLEADO, empleado);
        startActivity(i);
    }

    @Override
    public void onEliminar(Empleado empleado) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.eliminar_titulo)
                .setMessage(getString(R.string.eliminar_mensaje, empleado.getNombreCompleto().trim()))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.eliminar, (d, w) -> eliminar(empleado))
                .show();
    }

    private void eliminar(Empleado empleado) {
        if (!EmpleadosApp.estaConectado()) {
            Mensajes.error(b.getRoot(), Mensajes.SIN_CONEXION);
            return;
        }
        // ELIMINAR
        repo.eliminar(empleado.getId())
                .addOnSuccessListener(this, v ->
                        Mensajes.exito(b.getRoot(), getString(R.string.eliminado_ok)))
                .addOnFailureListener(this, e ->
                        Mensajes.error(b.getRoot(), Mensajes.de(e)));
    }
}
