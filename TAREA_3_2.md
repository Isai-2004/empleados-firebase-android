# Tarea 3.2 · App de empleados segura

Autenticación, reglas de seguridad, notificaciones (FCM) y registro de fallos (Crashlytics), siguiendo el Módulo 012.

**Proyecto Firebase:** `empleados-isai-castillo` · **Paquete:** `com.ejemplo.empleados` · **Reglas:** [`database.rules.json`](database.rules.json)

| Criterio | Puntos | Evidencia |
| --- | --- | --- |
| Authentication: registro, inicio y cierre de sesión | 0.5 | [Login](#1-authentication) |
| Reglas: sesión, dueño y validación, probadas en el Playground | 1.0 | [13 pruebas del Playground](#3-pruebas-en-el-rules-playground) |
| Notificación FCM recibida en el dispositivo | 0.75 | [Notificación](#4-notificación-fcm) |
| Crashlytics con log, error no fatal y fallo de prueba | 0.5 | [Reportes](#5-crashlytics) |
| Repositorio y video | — | Este repositorio + [guion del video](#6-guion-del-video-máx-4-min) |

---

## 1. Authentication

| Requisito | Dónde está |
| --- | --- |
| Inicio de sesión con correo y contraseña | `LoginActivity.java` (pantalla inicial de la app) |
| Registro de usuario | `RegistroActivity.java` |
| Cierre de sesión | Icono de salida en la barra de `MainActivity` → `Sesion.cerrar()` |
| Solo con sesión se entra al CRUD | `MainActivity` y `FormEmpleadoActivity` mandan al login si no hay usuario |
| `uid` del creador en cada empleado | `Empleado.uid`; se asigna en `EmpleadoRepository.crear()` y no cambia al editar |

En la lista, cada empleado indica **"Creado por usted"** o **"De otro usuario"**. Al abrir uno ajeno aparece un aviso amarillo, pero los botones siguen activos **a propósito**: así se demuestra que es la **regla de la base de datos** la que rechaza el cambio, no la app.

<img src="capturas/app_01_login.png" width="260" alt="Pantalla de inicio de sesión">

## 2. Reglas de seguridad

```
empleados
  .read           auth != null                       → leer solo con sesión
  $empleadoId
    .write        crear: el uid nuevo debe ser auth.uid
                  modificar/eliminar: el uid guardado debe ser auth.uid
    .validate     exige uid, nombre, correo y salario
    nombre        texto, no vacío, máx. 60 caracteres
    correo        texto con formato usuario@dominio.ext
    salario       número > 0
    uid           debe ser el del usuario (no se puede "regalar" un registro)
    $otro         cualquier campo desconocido se rechaza
usuarios/$uid     cada usuario lee y escribe solo su nodo (token FCM)
```

No hay `".read": true` ni `".write": true` en la raíz: todo lo que no está permitido explícitamente queda **denegado**.

## 3. Pruebas en el Rules Playground

Usuarios reales de la prueba (Authentication → Usuarios):

- **usuario123** · UID `funy5YmPgMVMvExo6E6HHRC9ksj2`, dueño del empleado `-P7opEM_xDhErWwqNjMz` ("pogba labile")
- **usuario2026** · UID `AhuNUfEs1YQ0MkCBdFNNBxjnom82`

| # | Regla | API | Ubicación | Usuario | Datos | Resultado | Captura |
|---|---|---|---|---|---|---|---|
| 1 | Leer solo con sesión | get | `/empleados` | sin autenticar | — | ❌ Denegado | [ver](capturas/playground_01_leer_sin_sesion_denegado.jpg) |
| 2 | Leer solo con sesión | get | `/empleados` | usuario2026 | — | ✅ Permitido | [ver](capturas/playground_02_leer_con_sesion_permitido.jpg) |
| 3 | Solo el dueño modifica | update | `/empleados/-P7opEM…` | usuario123 (dueño) | `{"puesto": "Gerente de Ciberseguridad"}` | ✅ Permitido | [ver](capturas/playground_03_dueno_modifica_permitido.jpg) |
| 4 | Solo el dueño modifica | update | `/empleados/-P7opEM…` | usuario2026 | `{"puesto": "Gerente de Ciberseguridad"}` | ❌ Denegado | [ver](capturas/playground_04_ajeno_modifica_denegado.jpg) |
| 5 | Solo el dueño elimina | delete | `/empleados/-P7opEM…` | usuario2026 | — | ❌ Denegado | [ver](capturas/playground_05_ajeno_elimina_denegado.jpg) |
| 6 | Solo el dueño elimina | delete | `/empleados/-P7opEM…` | usuario123 (dueño) | — | ✅ Permitido | [ver](capturas/playground_06_dueno_elimina_permitido.jpg) |
| 7 | Validación: datos válidos | set | `/empleados/prueba1` | usuario123 | JSON válido (abajo) | ✅ Permitido | [ver](capturas/playground_07_datos_validos_permitido.jpg) |
| 8 | Nombre no vacío | set | `/empleados/prueba1` | usuario123 | `"nombre": ""` | ❌ Denegado | [ver](capturas/playground_08_nombre_vacio_denegado.jpg) |
| 9 | Nombre máx. 60 | set | `/empleados/prueba1` | usuario123 | `"nombre"` de 61 letras | ❌ Denegado | [ver](capturas/playground_09_nombre_61_caracteres_denegado.jpg) |
| 10 | Correo válido | set | `/empleados/prueba1` | usuario123 | `"correo": "ana@"` | ❌ Denegado | [ver](capturas/playground_10_correo_invalido_denegado.jpg) |
| 11 | Salario > 0 | set | `/empleados/prueba1` | usuario123 | `"salario": 0` | ❌ Denegado | [ver](capturas/playground_11_salario_cero_denegado.jpg) |
| 12 | Token solo en su nodo | set | `/usuarios/funy5Y…` | usuario123 | `{"fcmToken": "token-de-prueba"}` | ✅ Permitido | [ver](capturas/playground_12_token_propio_permitido.jpg) |
| 13 | Token solo en su nodo | set | `/usuarios/funy5Y…` | usuario2026 | `{"fcmToken": "token-de-prueba"}` | ❌ Denegado | [ruta](capturas/playground_13a_token_ajeno_denegado_ruta.jpg) · [UID](capturas/playground_13b_token_ajeno_denegado_uid.jpg) |

JSON válido de la prueba 7 (en 8–11 se cambia un solo campo):

```json
{"id": "prueba1", "uid": "funy5YmPgMVMvExo6E6HHRC9ksj2", "nombre": "Ana", "correo": "ana@empresa.com", "salario": 15000}
```

En las capturas, el editor resalta en **verde** cada regla que se cumplió; en las denegadas por validación se ve qué línea quedó sin resaltar.

<img src="capturas/playground_04_ajeno_modifica_denegado.jpg" width="600" alt="Playground: usuario ajeno intenta modificar, denegado">

### Prueba real en la app

Con **usuario2026** se intentó modificar el empleado de **usuario123**. La base lo rechazó (`updateChildren … failed: DatabaseError: Permission denied`), la app mostró *"Permiso denegado por las reglas de seguridad…"* y el rechazo quedó en Crashlytics como error no fatal (`Actualizar empleado rechazado`).

## 4. Notificación FCM

- `Sesion.guardarToken()` guarda el token en `usuarios/{uid}/fcmToken` al entrar y en `onNewToken()`.
- `MensajeriaService extends FirebaseMessagingService` muestra la notificación con la app abierta. Con la app en segundo plano, la muestra el sistema en el canal `avisos_empleados`.
- Permiso `POST_NOTIFICATIONS` declarado y pedido en tiempo de ejecución (Android 13+).
- Prueba: Consola → Messaging → *Enviar mensaje de prueba* al token del emulador (menú ⋮ → **Copiar token FCM**).

<img src="capturas/fcm_01_notificacion_recibida.png" width="260" alt="Notificación recibida en el emulador">

## 5. Crashlytics

`util/Monitoreo.java`:

- `setUserId(uid)`: **solo el uid**, nunca el correo ni la contraseña.
- `log(...)`: aparece en *Registros y rutas de navegación*.
- `recordException(...)`: error no fatal. Menú ⋮ → **Registrar error no fatal (prueba)**, y además cada rechazo de las reglas.
- Fallo de prueba: menú ⋮ → **Provocar fallo (prueba)**. El reporte se envía al volver a abrir la app.

| Evidencia | Captura |
| --- | --- |
| Lista de problemas: no fatales + fallo | [ver](capturas/crashlytics_05_no_fatales_y_fallo.jpg) |
| Fallo `RuntimeException: Fallo de prueba para Crashlytics (Tarea 3.2)` | [ver](capturas/crashlytics_01_fallo_en_lista.jpg) |
| Seguimiento de pila (`Monitoreo.falloDePrueba`, `Monitoreo.java:53`) | [ver](capturas/crashlytics_02_fallo_seguimiento_pila.jpg) |
| Registros (logs): sesión, rechazos, notificación, prueba no fatal, fallo | [ver](capturas/crashlytics_03_registros_log.jpg) |
| Usuario identificado **solo por uid** | [ver](capturas/crashlytics_04_usuario_uid.jpg) |

<img src="capturas/crashlytics_05_no_fatales_y_fallo.jpg" width="600" alt="Crashlytics: errores no fatales y fallo de prueba">

## 6. Guion del video (máx. 4 min)

Grábelo con el botón **Record** de la ventana *Running Devices* de Android Studio, o con **Win + Alt + R** (Xbox Game Bar) para incluir la consola.

| Tiempo | Qué mostrar | Qué decir |
| --- | --- | --- |
| 0:00–0:25 | Consola → Realtime Database → **Reglas** publicadas | "Quité el modo de prueba: leer exige sesión y solo el dueño modifica o elimina." |
| 0:25–0:55 | App: intento con contraseña incorrecta → error. Luego **iniciar sesión** como `usuario2026` | "Firebase Authentication con correo y contraseña." |
| 0:55–1:45 | En la lista, etiquetas *Creado por usted* / *De otro usuario*. Abrir **pogba labile** (de usuario123), cambiar el puesto, **Actualizar** → *Permiso denegado*. Intentar **eliminar** → denegado | "El registro es de otro usuario: la regla compara auth.uid con el uid guardado." |
| 1:45–2:00 | Crear un empleado propio → éxito, etiqueta *Creado por usted* | "Se guarda con mi uid." |
| 2:00–2:45 | Menú ⋮ → *Copiar token FCM*. Botón Home. Consola → Messaging → Enviar mensaje de prueba → **la notificación llega** | "Token guardado en usuarios/{uid}; servicio FirebaseMessagingService." |
| 2:45–3:40 | Menú ⋮ → *Registrar error no fatal* y *Provocar fallo* → la app se cierra → reabrirla. Consola → **Crashlytics**: fallo, no fatales, pestaña *Registros* y *Datos → Usuario (uid)* | "Crashlytics registra uid, logs, errores no fatales y el fallo." |
| 3:40–4:00 | **Cerrar sesión** → vuelve al login | "Sin sesión no se puede entrar al CRUD." |

## 7. Configuración (para reproducir)

1. **Authentication** → Método de acceso → **Correo electrónico/contraseña** habilitado.
2. **Realtime Database → Reglas** → contenido de `database.rules.json` publicado (o `firebase deploy --only database` con `firebase.json`).
3. **Crashlytics** se activa solo cuando la app con el SDK envía su primer reporte.
4. Copiar `google-services.json` del proyecto en `app/` (no se sube al repositorio).
5. Ejecutar en un emulador **con Google Play** (necesario para FCM).

> Los empleados creados en la Tarea 3.1 (Ana Martinez, Ricardo Lagos, Gladys Gaitan) **no tienen `uid`**, así que nadie puede modificarlos ni eliminarlos con las reglas nuevas. Sirven como ejemplo de registro ajeno.
