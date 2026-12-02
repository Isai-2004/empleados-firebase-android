package com.ejemplo.empleados;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.ejemplo.empleados.data.Sesion;
import com.ejemplo.empleados.databinding.ActivityLoginBinding;
import com.ejemplo.empleados.util.Mensajes;
import com.ejemplo.empleados.util.Monitoreo;
import com.ejemplo.empleados.util.Ui;
import com.google.firebase.auth.FirebaseAuth;

/** INICIO DE SESIÓN con correo y contraseña (Firebase Authentication). */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Si ya hay sesión, se va directo a la lista
        if (Sesion.activa()) {
            irALista();
            return;
        }

        EdgeToEdge.enable(this);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Ui.aplicarMargenesSistema(b.getRoot());

        b.btnEntrar.setOnClickListener(v -> entrar());
        b.edtClave.setOnEditorActionListener((v, accion, ev) -> {
            if (accion == EditorInfo.IME_ACTION_DONE) {
                entrar();
                return true;
            }
            return false;
        });
        b.btnIrRegistro.setOnClickListener(v ->
                startActivity(new Intent(this, RegistroActivity.class)));
    }

    private void entrar() {
        // Evita doble envío (botón + tecla Enter del teclado físico)
        if (b.progreso.getVisibility() == View.VISIBLE) return;
        String correo = texto(b.edtCorreo.getText());
        String clave = b.edtClave.getText() == null ? "" : b.edtClave.getText().toString();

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
        if (TextUtils.isEmpty(clave)) {
            b.tilClave.setError(getString(R.string.error_requerido));
            ok = false;
        } else {
            b.tilClave.setError(null);
        }
        if (!ok) return;
        if (!EmpleadosApp.estaConectado()) {
            Mensajes.error(b.getRoot(), Mensajes.SIN_CONEXION);
            return;
        }

        setCargando(true);
        FirebaseAuth.getInstance().signInWithEmailAndPassword(correo, clave)
                .addOnSuccessListener(this, r -> irALista())
                .addOnFailureListener(this, e -> {
                    setCargando(false);
                    // Se registra el tipo de error, nunca el correo ni la contraseña
                    Monitoreo.log("Inicio de sesión fallido: " + e.getClass().getSimpleName());
                    Mensajes.error(b.getRoot(), Mensajes.deAuth(e));
                });
    }

    private void irALista() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private void setCargando(boolean cargando) {
        b.progreso.setVisibility(cargando ? View.VISIBLE : View.INVISIBLE);
        b.btnEntrar.setEnabled(!cargando);
        b.btnIrRegistro.setEnabled(!cargando);
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
