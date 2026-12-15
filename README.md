# Escuela de Carabineros 📋

Aplicación móvil Android para que **docentes e instructores** de la Escuela de Formación de Carabineros (ESFOCAR) creen rúbricas de evaluación y las apliquen **en terreno** desde el celular o la tablet, reemplazando las rúbricas impresas que hoy se envían por correo.

> Proyecto de *DSY1105 – Desarrollo de Aplicaciones Móviles* (Duoc UC): **Evaluación Parcial 2** (app local) ampliada en la **Evaluación Parcial 4** con microservicios Spring Boot + MySQL, API externa, pruebas unitarias y APK firmado.
>
> 🔗 Repositorio del backend (microservicios): https://github.com/Dangelo-Rojas/escuela-carabineros-backend
> Prototipo con **datos ficticios**, según lo acordado con el socio formador.

## 👥 Integrantes

| Nombre | GitHub |
|---|---|
| Dangelo Rojas Pinto | @Dangelo-Rojas |
| Benjamin Bastias Perez | @BasZG |

### Roles del equipo

- **Dangelo Rojas:** integración de Retrofit con los microservicios, consulta de Open-Meteo, pruebas de repositorios y ViewModels, y configuración del APK firmado.
- **Benjamín Bastías:** filtro por correo del docente en la pestaña Servidor, con estado en `NubeViewModel`, consulta remota y prueba unitaria.

## 🎯 Problemática

Hoy las rúbricas de la Escuela son plantillas impresas. En asignaturas prácticas (por ejemplo, Técnicas y Tácticas Policiales) el instructor evalúa en el patio o en una simulación, con papel y carpeta. La app permite:

- Crear y **editar** rúbricas **parametrizables** (criterios con ponderación y descripción de cada nivel de logro).
- Evaluar a un alumno o a un grupo **en el lugar** y en cualquiera de las **sedes** de la Escuela, adjuntando foto de evidencia y ubicación.
- **Compartir el resultado en PDF** para que el docente se lo envíe al alumno.
- Calcular la nota con la regla de la Escuela: **escala 1,00 a 7,00 con dos decimales y sin aproximar** (4,36 no es 4,4).

## ✅ Funcionalidades implementadas

| Requisito de la pauta | Implementación |
|---|---|
| Diseño visual con Material 3 | Tema propio con verdes y amarillo institucionales, modo claro y oscuro, tipografía grande para docentes de todas las edades |
| Navegación funcional | Navigation Compose: Login → Mis rúbricas → Nueva/Editar rúbrica → Evaluar → Historial · Administrar cuentas → Nueva/Editar cuenta (solo Administrador) |
| Formularios validados | Login, Nueva/Editar cuenta (Administrador), Nueva/Editar rúbrica (criterios dinámicos y descripción por nivel) y Evaluación (con selector de sede). Cada campo muestra borde rojo, ícono de advertencia y mensaje; ícono de check cuando es válido |
| Validaciones en la lógica | Reglas centralizadas en `utils/Validadores.kt` y aplicadas en los ViewModels; las pantallas solo muestran el estado (`UiState`) |
| Gestión de estado | `StateFlow` + `data class UiState` por pantalla, observados con `collectAsState()` |
| Almacenamiento local | **Room** (docentes, rúbricas, criterios, evaluaciones) + **SharedPreferences** para la sesión |
| Recursos nativos | 📷 **Cámara** (foto de evidencia) · 📍 **GPS** (ubicación de la evaluación) · 📳 **Vibración** al guardar · 📄 **PDF + compartir** (PdfDocument, FileProvider e Intent de Android). Permisos en tiempo de ejecución con mensaje si el usuario los rechaza |
| Animaciones | Transiciones entre pantallas, entrada animada del login, mensajes de error que aparecen y desaparecen, nota que "cuenta" y cambia de color, barra de ponderaciones animada, tarjetas del historial que se expanden, animación de items en listas |

## Evaluaciones sin conexión

Al guardar, Room conserva la evaluación y la app intenta enviarla al servidor. El historial distingue los envíos pendientes, confirmados y rechazados. Si falta conexión, WorkManager reintenta cuando vuelve la red, incluso en segundo plano. El servidor debe estar disponible. Un rechazo definitivo requiere revisar los datos.

La app evita el doble guardado del mismo formulario y conserva una clave de envío para que el backend reconozca los reintentos. En el emulador, el servidor de evaluaciones se consulta en `10.0.2.2:8082`.

## 🌐 Parcial 4: integración con microservicios y API externa

| Requisito | Implementación |
|---|---|
| Microservicios propios | `ms-usuarios` (puerto 8081) y `ms-evaluaciones` (puerto 8082), Spring Boot 4 + JPA + **MySQL** (repo backend) |
| CRUD app ↔ microservicios (Retrofit) | Pestaña **Servidor** (☁️): listar (GET), editar (PUT) y eliminar (DELETE) evaluaciones; crear (POST), editar (PUT) y eliminar (DELETE) usuarios. Al **guardar una evaluación** se envía automáticamente al servidor (POST) |
| API externa (Retrofit) | **Open-Meteo**: al registrar la ubicación GPS en una evaluación se muestra el **clima actual del lugar** (temperatura, estado, humedad y viento) |
| Pruebas unitarias | JUnit 4 + **MockK** + kotlinx-coroutines-test sobre Repositories y ViewModels (`app/src/test`) |
| APK firmado | `keystore/esfocar-release.jks` + `signingConfigs` en `app/build.gradle.kts` |

### Endpoints del microservicio (desde el emulador: `http://10.0.2.2`)

| Microservicio | Método | Endpoint | Uso en la app |
|---|---|---|---|
| ms-usuarios | GET | `:8081/api/v1/usuarios` | Lista de usuarios (pestaña Servidor) |
| ms-usuarios | GET | `:8081/api/v1/usuarios/{id}` | Buscar un usuario |
| ms-usuarios | POST | `:8081/api/v1/usuarios` | Crear usuario |
| ms-usuarios | PUT | `:8081/api/v1/usuarios/{id}` | Editar usuario (rol, activo, contraseña) |
| ms-usuarios | DELETE | `:8081/api/v1/usuarios/{id}` | Eliminar usuario |
| ms-usuarios | POST | `:8081/api/v1/usuarios/login` | Validar credenciales |
| ms-evaluaciones | GET | `:8082/api/v1/evaluaciones?docente=correo` | Lista de evaluaciones |
| ms-evaluaciones | GET | `:8082/api/v1/evaluaciones/{id}` | Buscar una evaluación |
| ms-evaluaciones | POST | `:8082/api/v1/evaluaciones` | Se llama al guardar una evaluación |
| ms-evaluaciones | PUT | `:8082/api/v1/evaluaciones/{id}` | Editar evaluado/comentario |
| ms-evaluaciones | DELETE | `:8082/api/v1/evaluaciones/{id}` | Eliminar evaluación |

Documentación Swagger: `http://localhost:8081/swagger-ui.html` y `http://localhost:8082/swagger-ui.html`.

### Endpoint de la API externa

| API | Método | Endpoint |
|---|---|---|
| Open-Meteo (gratis, sin API key) | GET | `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&timezone=auto` |

**Diferencia:** los microservicios son **nuestros** (los programamos, guardan datos en nuestra base MySQL y la app los consume con CRUD completo); la API externa es de **un tercero**, solo se consulta (GET) y no controlamos sus datos.

### Capa de red (paquete `data/remote`)

- `RetrofitClient.kt`: crea un Retrofit por servidor (Gson + OkHttp con logs en Logcat).
- `ApiServices.kt`: interfaces `UsuarioApiService`, `EvaluacionApiService`, `ClimaApiService`.
- `RemoteDtos.kt`: DTO que viajan como JSON.
- `ManejoErrores.kt`: convierte errores (sin conexión, 404, 409, 400) en mensajes para el usuario.
- Repositorios: `EvaluacionRemotaRepository`, `UsuarioRemotoRepository`, `ClimaRepository`.
- `res/xml/network_security_config.xml`: permite HTTP solo hacia `10.0.2.2` (el PC visto desde el emulador).

### 🧪 Pruebas unitarias

| Archivo | Qué prueba |
|---|---|
| `repository/ClimaRepositoryTest` | Conversión de la respuesta de Open-Meteo, códigos de clima, errores de red/HTTP |
| `repository/EvaluacionRemotaRepositoryTest` | GET/POST/PUT/DELETE, mensaje 404/400 del servidor, conversión Room → DTO |
| `repository/UsuarioRemotoRepositoryTest` | Normalización de datos, contraseña vacía, 409 correo repetido, servidor apagado, login |
| `viewmodel/NubeViewModelTest` | Carga inicial, errores, CRUD de usuarios y evaluaciones, validaciones |
| `viewmodel/EvaluarViewModelTest` | Guardado local + POST al servidor, falla del servidor, clima por GPS |
| `CalculadoraNotaTest`, `ValidadoresTest` | Reglas de negocio (nota y validaciones) |
| `RolesTest`, `viewmodel/RegistroViewModelTest`, `RecuperarViewModelTest`, `PerfilViewModelTest` | 4 roles (herencia y polimorfismo), registro, recuperación de contraseña y perfil |
| `repository/AuthRepositoryTest`, `RubricaRepositoryTest`, `EvaluacionRepositoryTest` | Login, cuentas (último administrador, contraseña hash), rúbricas y evaluaciones locales (Room simulado) |
| `viewmodel/LoginViewModelTest`, `HomeViewModelTest`, `CuentasViewModelTest`, `CuentaFormViewModelTest`, `CrearRubricaViewModelTest`, `HistorialViewModelTest` | Formularios, validaciones, búsquedas, PDF y mensajes de cada pantalla |

**Resultado:** 165 pruebas, 0 fallas. **Cobertura de líneas (JaCoCo): 95,7 % en los paquetes `viewmodel` + `repository`** (repository 100 %, viewmodel 94,5 %).

Ejecutar: en Android Studio, clic derecho sobre `app/src/test` → **Run 'Tests in ...'** (o **Run with Coverage** para ver el porcentaje). Por consola: `gradlew testDebugUnitTest`; reporte de cobertura con `gradlew createDebugUnitTestCoverageReport` → `app/build/reports/coverage/test/debug/index.html`.

Los **mocks** (MockK) reemplazan a Retrofit y a los repositorios: así las pruebas no necesitan internet ni los microservicios encendidos, y se puede simular un error 409 o una caída del servidor.

### 🔏 APK firmado

- Llave: `keystore/esfocar-release.jks` (alias `esfocar`, contraseña `esfocar2026` — solo para fines académicos).
- Configuración en `app/build.gradle.kts` → `signingConfigs { create("release") { ... } }` y `buildTypes.release.signingConfig`.
- Generar: `gradlew assembleRelease` o **Build → Generate Signed App Bundle / APK → APK** seleccionando el `.jks`.
- Resultado: `app/build/outputs/apk/release/app-release.apk`.
- **APK firmado incluido en el repositorio:** [`apk/escuela-carabineros-release.apk`](apk/escuela-carabineros-release.apk) (listo para instalar).

![APK firmado](docs/apk-firmado.png)

## 🛡️ Roles y administración de cuentas

La app tiene **4 roles con privilegios diferenciados**. Están modelados con POO en `model/Roles.kt`: una clase base abstracta `RolDocente` (sealed) de la que **heredan** los 4 roles, y cada uno **sobrescribe** sus permisos (**polimorfismo**). Las pantallas solo preguntan `rol.puedeEvaluar`, `rol.puedeCrearRubricas`, etc., sin saber qué rol concreto es.

| Permiso | Administrador | Coordinador | Docente | Instructor |
|---|:-:|:-:|:-:|:-:|
| Gestionar cuentas (crear, roles, activar, eliminar) | ✅ | ❌ | ❌ | ❌ |
| Crear y editar rúbricas | ✅ | ✅ | ✅ | ❌ |
| Eliminar rúbricas | ✅ | ✅ | ❌ | ❌ |
| Evaluar en terreno | ✅ | ❌ | ✅ | ✅ |
| Ver evaluaciones de todos (si no, solo las propias) | ✅ | ✅ | ❌ | ❌ |
| Pestaña Servidor (microservicios) | ✅ | ✅ | ✅ | ❌ |
| Puede pedirse en el registro público | ❌ | ❌ | ✅ | ✅ |

### Cuenta y acceso

- **Inicio de sesión** con correo y contraseña (hash SHA-256).
- **Registro de usuarios** ("Crear cuenta" en el login): el usuario elige Docente o Instructor, y la cuenta queda **pendiente** hasta que el Administrador la active en *Cuentas*.
- **Recuperación de contraseña** ("¿Olvidaste tu contraseña?"): en dos pasos, con la **pregunta de seguridad** elegida al registrarse. La respuesta se guarda como hash.
- **Mi perfil** (menú ⋮): cada usuario ve su rol y permisos, y edita su nombre, su correo, su contraseña (pide la actual) y su pregunta de seguridad.

Reglas de negocio: el administrador no puede desactivarse ni eliminarse a sí mismo, y siempre debe quedar al menos un administrador activo. Una cuenta desactivada no puede iniciar sesión, pero sus evaluaciones se conservan.

## 🏗️ Arquitectura (MVVM)

```
app/src/main/java/cl/duoc/escuelacarabineros/
├── data/
│   ├── local/          # Room: AppDatabase, entity/, dao/
│   ├── remote/         # Retrofit: RetrofitClient, ApiServices, DTOs, ManejoErrores
│   ├── repository/     # Auth, Rubrica, Evaluacion (Room) + EvaluacionRemota, UsuarioRemoto, Clima (red)
│   ├── session/        # SessionManager (SharedPreferences)
│   └── AppContainer.kt # Inyección de dependencias manual
├── model/              # Reglas de negocio: NivelLogro, CalculadoraNota
├── utils/              # Validadores, FotoStorage, UbicacionHelper, Vibracion, Seguridad
├── viewmodel/          # Un ViewModel por pantalla + AppViewModelProvider
├── navigation/         # Rutas y NavHost
└── ui/
    ├── theme/          # Colores, tipografía y tema Material 3
    ├── components/     # CampoValidado, BotonPrincipal, MensajeError, EstadoVacio
    └── screens/        # Login, Home, CrearRubrica, Evaluar, Historial, Nube (Servidor), Cuentas, CuentaForm
```

**Flujo:** `Screen (Compose)` → eventos → `ViewModel` (valida y actualiza `UiState`) → `Repository` → `DAO (Room)` o `ApiService (Retrofit)`.

## 🧮 Cálculo de la nota

- Cada criterio tiene una ponderación (la suma debe ser 100 %).
- Niveles de logro: Logrado 100 %, Aceptable 60 %, Incipiente 30 %, No logrado 0 %. Cada criterio puede describir qué significa cada nivel, y esa descripción se muestra al evaluar (retroalimentación, no solo "sí/no").
- Escala 1–7 con 60 % de exigencia. La nota se **trunca** a dos decimales y se guarda en centésimas (`436` = 4,36) para no perder precisión.

## ▶️ Cómo ejecutar

0. **Levantar el backend** (ver README del repo backend): iniciar **MySQL** (Laragon/XAMPP) y ejecutar `iniciar-microservicios.bat` (ms-usuarios en 8081 y ms-evaluaciones en 8082). Sin backend la app funciona igual en modo local, y la pestaña Servidor muestra el aviso de conexión.
1. Clonar el repositorio:
   ```bash
   git clone https://github.com/Dangelo-Rojas/escuela-carabineros.git
   ```
2. Abrir la carpeta en **Android Studio** y esperar a que termine *Gradle Sync*.
3. Ejecutar en un emulador o dispositivo con **Android 8.0 (API 26)** o superior (botón ▶ *Run 'app'*).
4. Ingresar con una de las cuentas de prueba (una por rol; los botones **"Demo docente"** y **"Demo admin"** rellenan las dos primeras):

   | Rol | Correo | Contraseña |
   |---|---|---|
   | Docente | `docente@esfocar.cl` | `demo123` |
   | Administrador | `admin@esfocar.cl` | `admin123` |
   | Coordinador | `coordinador@esfocar.cl` | `coord123` |
   | Instructor | `instructor@esfocar.cl` | `instr123` |

   Respuesta de la pregunta de seguridad de las cuentas demo: `esfocar`. Las cuentas creadas con "Crear cuenta" quedan pendientes hasta que el Administrador las active.

5. Si el emulador es **Android 17 (API 37)**, al abrir la app acepta el permiso **"dispositivos cercanos"**: Android 17 lo exige para conectarse a la red local (`10.0.2.2`, el PC con los microservicios).

> En el emulador, la ubicación se puede simular desde **Extended controls (⋯) → Location**.

## 🛠️ Tecnologías

Kotlin · Jetpack Compose · Material 3 · Navigation Compose · ViewModel + StateFlow · Room · Retrofit + Gson + OkHttp · Activity Result API (permisos y cámara) · LocationManager · JUnit + MockK · Spring Boot + MySQL (backend)

## 📌 Planificación

Tablero Trello: https://trello.com/b/I0o4mpcF/esfocar-desarrollo-de-aplicaci%C3%B3n-m%C3%B3vil
