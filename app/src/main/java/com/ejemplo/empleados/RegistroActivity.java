package com.ejemplo.empleados;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.ejemplo.empleados.databinding.ActivityRegistroBinding;
import com.ejemplo.empleados.util.Mensajes;
import com.ejemplo.empleados.util.Monitoreo;
import com.ejemplo.empleados.util.Ui;
import com.google.firebase.auth.FirebaseAuth;

/** REGISTRO de usuario nuevo con correo y contraseña. */
public class RegistroActivity extends AppCompatActivity {

    private static final int CLAVE_MINIMA = 6; // mínimo que exige Firebase Auth

    private ActivityRegistroBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        b = ActivityRegistroBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Ui.aplicarMargenesSistema(b.getRoot());

        setSupportActionBar(b.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        b.btnRegistrar.setOnClickListener(v -> registrar());
        b.edtConfirmar.setOnEditorActionListener((v, accion, ev) -> {
            if (accion == EditorInfo.IME_ACTION_DONE) {
                registrar();
                return true;
            }
            return false;
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void registrar() {
        // Evita doble envío (botón + tecla Enter del teclado físico)
        if (b.progreso.getVisibility() == View.VISIBLE) return;
        String correo = b.edtCorreo.getText() == null ? "" : b.edtCorreo.getText().toString().trim();
        String clave = b.edtClave.getText() == null ? "" : b.edtClave.getText().toString();
        String confirmar = b.edtConfirmar.getText() == null ? "" : b.edtConfirmar.getText().toString();

        boolean ok = true;
        if (TextUtils.isEmpty(correo)) {
            b.tilCorreo.setError(getString(R.string.error_requerido));
            ok = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            b.tilCorreo.setError(getString(R.string.error_correo));
            ok = false;
        } else {
            b.tilCorreo.setError(null);
        }
        if (clave.length() < CLAVE_MINIMA) {
            b.tilClave.setError(getString(R.string.error_clave_corta));
            ok = false;
        } else {
            b.tilClave.setError(null);
        }
        if (!confirmar.equals(clave)) {
            b.tilConfirmar.setError(getString(R.string.error_claves_distintas));
            ok = false;
        } else {
            b.tilConfirmar.setError(null);
        }
        if (!ok) return;
        if (!EmpleadosApp.estaConectado()) {
            Mensajes.error(b.getRoot(), Mensajes.SIN_CONEXION);
            return;
        }

        setCargando(true);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(correo, clave)
                .addOnSuccessListener(this, r -> {
                    Intent i = new Intent(this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    finish();
                })
                .addOnFailureListener(this, e -> {
                    setCargando(false);
                    Monitoreo.log("Registro fallido: " + e.getClass().getSimpleName());
                    Mensajes.error(b.getRoot(), Mensajes.deAuth(e));
                });
    }

    private void setCargando(boolean cargando) {
        b.progreso.setVisibility(cargando ? View.VISIBLE : View.INVISIBLE);
        b.btnRegistrar.setEnabled(!cargando);
    }
}
