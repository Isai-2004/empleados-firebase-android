package com.ejemplo.empleados;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;

import com.ejemplo.empleados.data.EmpleadoRepository;
import com.ejemplo.empleados.databinding.ActivityFormEmpleadoBinding;
import com.ejemplo.empleados.model.Empleado;
import com.ejemplo.empleados.data.Sesion;
import com.ejemplo.empleados.util.Mensajes;
import com.ejemplo.empleados.util.Monitoreo;
import com.ejemplo.empleados.util.Ui;
import com.google.android.gms.tasks.Task;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Formulario para CREAR y ACTUALIZAR (y eliminar desde la ficha). */
public class FormEmpleadoActivity extends AppCompatActivity {

    public static final String EXTRA_EMPLEADO = "empleado";

    private ActivityFormEmpleadoBinding b;
    private final EmpleadoRepository repo = new EmpleadoRepository();
    private Empleado original; // null = modo crear
    private final SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Solo con sesión iniciada
        if (!Sesion.activa()) {
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        b = ActivityFormEmpleadoBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Ui.aplicarMargenesSistema(b.getRoot());
        formatoFecha.setTimeZone(TimeZone.getTimeZone("UTC"));

        setSupportActionBar(b.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        // Sugerencias de departamento (se puede escribir otro)
        b.edtDepartamento.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                getResources().getStringArray(R.array.departamentos)));

        b.edtFecha.setOnClickListener(v -> abrirCalendario());
        b.tilFecha.setEndIconOnClickListener(v -> abrirCalendario());

        original = IntentCompat.getSerializableExtra(getIntent(), EXTRA_EMPLEADO, Empleado.class);
        if (original != null) {
            setTitle(R.string.titulo_editar);
            b.btnGuardar.setText(R.string.actualizar);
            b.btnEliminar.setVisibility(View.VISIBLE);
            // Se deja intentar el cambio: las reglas de la base lo rechazarán
            b.avisoAjeno.setVisibility(original.esDe(Sesion.uid()) ? View.GONE : View.VISIBLE);
            cargar(original);
        } else {
            setTitle(R.string.titulo_nuevo);
        }

        b.btnGuardar.setOnClickListener(v -> guardar());
        b.btnEliminar.setOnClickListener(v -> confirmarEliminar());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void cargar(Empleado e) {
        b.edtNombre.setText(e.getNombre());
        b.edtApellido.setText(e.getApellido());
        b.edtPuesto.setText(e.getPuesto());
        b.edtDepartamento.setText(e.getDepartamento(), false);
        b.edtCorreo.setText(e.getCorreo());
        b.edtTelefono.setText(e.getTelefono());
        b.edtSalario.setText(String.format(Locale.US, "%.2f", e.getSalario()));
        b.edtFecha.setText(e.getFechaIngreso());
    }

    private void abrirCalendario() {
        long seleccion = MaterialDatePicker.todayInUtcMilliseconds();
        String actual = texto(b.edtFecha.getText());
        if (!actual.isEmpty()) {
            try {
                Date d = formatoFecha.parse(actual);
                if (d != null) seleccion = d.getTime();
            } catch (ParseException ignored) { }
        }
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.fecha_ingreso)
                .setSelection(seleccion)
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointBackward.now()).build())
                .build();
        picker.addOnPositiveButtonClickListener(ms -> {
            b.edtFecha.setText(formatoFecha.format(new Date(ms)));
            b.tilFecha.setError(null);
        });
        picker.show(getSupportFragmentManager(), "fecha");
    }

    // ---------- Validación ----------

    private boolean validar() {
        boolean ok = true;
        String nombre = texto(b.edtNombre.getText());
        if (requerido(b.tilNombre, nombre) && nombre.length() > 60) {
            b.tilNombre.setError(getString(R.string.error_nombre_largo));
            ok = false;
        } else if (nombre.isEmpty()) ok = false;
        ok &= requerido(b.tilApellido, texto(b.edtApellido.getText()));
        ok &= requerido(b.tilPuesto, texto(b.edtPuesto.getText()));
        ok &= requerido(b.tilDepartamento, texto(b.edtDepartamento.getText()));

        String correo = texto(b.edtCorreo.getText());
        if (requerido(b.tilCorreo, correo)) {
            if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
                b.tilCorreo.setError(getString(R.string.error_correo));
                ok = false;
            }
        } else ok = false;

        String tel = texto(b.edtTelefono.getText());
        if (requerido(b.tilTelefono, tel)) {
            String digitos = tel.replaceAll("\\D", "");
            if (digitos.length() < 8 || !tel.matches("[0-9+\\-() ]+")) {
                b.tilTelefono.setError(getString(R.string.error_telefono));
                ok = false;
            }
        } else ok = false;

        String sal = texto(b.edtSalario.getText());
        if (requerido(b.tilSalario, sal)) {
            try {
                if (Double.parseDouble(sal) <= 0) {
                    b.tilSalario.setError(getString(R.string.error_salario));
                    ok = false;
                }
            } catch (NumberFormatException ex) {
                b.tilSalario.setError(getString(R.string.error_salario));
                ok = false;
            }
        } else ok = false;

        ok &= requerido(b.tilFecha, texto(b.edtFecha.getText()));

        if (!ok) Mensajes.error(b.getRoot(), getString(R.string.error_formulario));
        return ok;
    }

    private boolean requerido(TextInputLayout til, String valor) {
        if (TextUtils.isEmpty(valor)) {
            til.setError(getString(R.string.error_requerido));
            return false;
        }
        til.setError(null);
        return true;
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    // ---------- Guardar (crear / actualizar) ----------

    private Empleado leerFormulario() {
        Empleado e = new Empleado();
        if (original != null) {
            e.setId(original.getId());
            e.setUid(original.getUid()); // el dueño NO cambia al editar
        }
        e.setNombre(texto(b.edtNombre.getText()));
        e.setApellido(texto(b.edtApellido.getText()));
        e.setPuesto(texto(b.edtPuesto.getText()));
        e.setDepartamento(texto(b.edtDepartamento.getText()));
        e.setCorreo(texto(b.edtCorreo.getText()).toLowerCase(Locale.ROOT));
        e.setTelefono(texto(b.edtTelefono.getText()));
        e.setSalario(Double.parseDouble(texto(b.edtSalario.getText())));
        e.setFechaIngreso(texto(b.edtFecha.getText()));
        return e;
    }

    private void guardar() {
        if (!validar()) return;
        if (!EmpleadosApp.estaConectado()) {
            Mensajes.error(b.getRoot(), Mensajes.SIN_CONEXION);
            return;
        }
        Empleado e = leerFormulario();
        boolean editar = original != null;
        setCargando(true);

        // CREAR -> push() + setValue()   |   ACTUALIZAR -> updateChildren()
        Task<Void> tarea = editar ? repo.actualizar(e) : repo.crear(e);
        tarea.addOnSuccessListener(this, v -> {
            Toast.makeText(this, editar ? R.string.actualizado_ok : R.string.creado_ok,
                    Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(this, ex -> {
            Monitoreo.error(editar ? "Actualizar empleado rechazado" : "Crear empleado rechazado", ex);
            setCargando(false);
            Mensajes.error(b.getRoot(), Mensajes.de(ex));
        });
    }

    // ---------- Eliminar ----------

    private void confirmarEliminar() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.eliminar_titulo)
                .setMessage(getString(R.string.eliminar_mensaje, original.getNombreCompleto().trim()))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.eliminar, (d, w) -> eliminar())
                .show();
    }

    private void eliminar() {
        if (!EmpleadosApp.estaConectado()) {
            Mensajes.error(b.getRoot(), Mensajes.SIN_CONEXION);
            return;
        }
        setCargando(true);
        repo.eliminar(original.getId())
                .addOnSuccessListener(this, v -> {
                    Toast.makeText(this, R.string.eliminado_ok, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(this, ex -> {
                    Monitoreo.error("Eliminar empleado rechazado", ex);
                    setCargando(false);
                    Mensajes.error(b.getRoot(), Mensajes.de(ex));
                });
    }

    private void setCargando(boolean cargando) {
        b.progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        b.btnGuardar.setEnabled(!cargando);
        b.btnEliminar.setEnabled(!cargando);
    }
}
