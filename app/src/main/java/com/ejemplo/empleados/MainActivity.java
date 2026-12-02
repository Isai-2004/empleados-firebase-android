package com.ejemplo.empleados;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ejemplo.empleados.data.EmpleadoRepository;
import com.ejemplo.empleados.data.Sesion;
import com.ejemplo.empleados.databinding.ActivityMainBinding;
import com.ejemplo.empleados.model.Empleado;
import com.ejemplo.empleados.util.Mensajes;
import com.ejemplo.empleados.util.Monitoreo;
import com.ejemplo.empleados.util.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.List;

/** Pantalla principal: LEER (lista en tiempo real), buscar y ELIMINAR. Requiere sesión. */
public class MainActivity extends AppCompatActivity implements EmpleadoAdapter.Listener {

    private ActivityMainBinding b;
    private EmpleadoAdapter adapter;
    private final EmpleadoRepository repo = new EmpleadoRepository();
    private ValueEventListener escucha;

    /** Android 13+: permiso para mostrar notificaciones (POST_NOTIFICATIONS). */
    private final ActivityResultLauncher<String> pedirPermisoNotif =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                if (!concedido) Mensajes.error(b.getRoot(), getString(R.string.notif_permiso_negado));
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Solo un usuario con sesión puede entrar al CRUD
        FirebaseUser usuario = Sesion.usuario();
        if (usuario == null) {
            irALogin();
            return;
        }

        EdgeToEdge.enable(this);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Ui.aplicarMargenesSistema(b.getRoot());
        setSupportActionBar(b.toolbar);
        b.toolbar.setSubtitle(usuario.getEmail());

        // Crashlytics (uid) + token FCM en usuarios/{uid}
        Sesion.alIniciar();
        pedirPermisoNotificaciones();

        adapter = new EmpleadoAdapter(this, usuario.getUid());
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

    private void pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            pedirPermisoNotif.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void irALogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    // ---- Menú: cerrar sesión y pruebas de FCM / Crashlytics ----

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.accion_salir) {
            confirmarSalir();
            return true;
        } else if (id == R.id.accion_token) {
            copiarToken();
            return true;
        } else if (id == R.id.accion_error_no_fatal) {
            Monitoreo.errorDePrueba();
            Mensajes.exito(b.getRoot(), getString(R.string.error_no_fatal_ok));
            return true;
        } else if (id == R.id.accion_fallo) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.fallo_titulo)
                    .setMessage(R.string.fallo_mensaje)
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.fallo_boton, (d, w) -> Monitoreo.falloDePrueba())
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmarSalir() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.salir_titulo)
                .setMessage(R.string.salir_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.menu_salir, (d, w) -> {
                    // Quitar el listener ANTES de cerrar sesión; si no, las reglas
                    // (auth != null) cancelan la lectura y se registra un falso error.
                    if (escucha != null) {
                        repo.referencia().removeEventListener(escucha);
                        escucha = null;
                    }
                    Sesion.cerrar();
                    irALogin();
                })
                .show();
    }

    /** Copia el token para pegarlo en "Enviar mensaje de prueba" de la consola. */
    private void copiarToken() {
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(this, token -> {
                    ClipboardManager cb = getSystemService(ClipboardManager.class);
                    if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("Token FCM", token));
                    Mensajes.exito(b.getRoot(), getString(R.string.token_copiado));
                })
                .addOnFailureListener(this, e -> {
                    Monitoreo.error("No se pudo obtener el token FCM", e);
                    Mensajes.error(b.getRoot(), getString(R.string.token_error));
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (b == null) return; // se redirigió al login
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
                Monitoreo.error("Lectura de /empleados cancelada", error.toException());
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
                .addOnFailureListener(this, e -> {
                    Monitoreo.error("Eliminar empleado rechazado", e);
                    Mensajes.error(b.getRoot(), Mensajes.de(e));
                });
    }
}
