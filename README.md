# CRUD de Empleados con Firebase Realtime Database (Android · Java)

**Universidad Tecnológica de Honduras (UTH)**
**Alumno:** Isai Castillo · **Cuenta:** 202210010892

App Android que registra, lista, edita, elimina y busca empleados en **Firebase Realtime Database**, con actualización en tiempo real.

## Funcionalidades

| Operación | Implementación |
| --- | --- |
| Crear | Formulario con validación de campos obligatorios; `push()` genera la clave y `setValue()` guarda |
| Leer | `RecyclerView` alimentado por `addValueEventListener` (se actualiza solo) |
| Actualizar | Al tocar un empleado se abre su ficha; se guarda con `updateChildren()` |
| Eliminar | Diálogo de confirmación y `removeValue()` |
| Búsqueda | Filtro por nombre o por departamento (sin distinguir tildes ni mayúsculas) |
| Mensajes | Éxito / error, aviso de "Sin conexión" y errores de permisos |

Cada empleado tiene: `id`, `nombre`, `apellido`, `puesto`, `departamento`, `correo`, `telefono`, `salario` y `fechaIngreso`, bajo el nodo raíz `empleados`.

## Estructura

```
app/src/main/java/com/ejemplo/empleados/
├── EmpleadosApp.java            monitor de conexión a Internet
├── MainActivity.java            lista en tiempo real, búsqueda, eliminar
├── FormEmpleadoActivity.java    crear / editar / eliminar con validación
├── EmpleadoAdapter.java         RecyclerView + filtro
├── model/Empleado.java          modelo (POJO)
├── data/FirebaseConfig.java     instancia de la base y nodo raíz
├── data/EmpleadoRepository.java push/setValue, updateChildren, removeValue
└── util/Mensajes.java, Ui.java  mensajes y utilidades
```

## Cómo ejecutarlo

1. Cree un proyecto en la [consola de Firebase](https://console.firebase.google.com) y una **Realtime Database**.
2. Registre una app Android con el paquete `com.ejemplo.empleados` y descargue `google-services.json`.
3. Copie `google-services.json` en la carpeta `app/` (**no se incluye en este repositorio** porque contiene claves del proyecto).
4. Abra el proyecto en Android Studio, sincronice Gradle y ejecute en un emulador con Google Play Services.

Gradle usa el plugin de Google Services y la **Firebase BoM** con `firebase-database`. Más detalles en [GUIA.md](GUIA.md).
