<div align="center">

# 🎬 DAMFlix · Parte 8

**Aplicación Android para almacenar y consultar películas en la nube**

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-757575?style=for-the-badge&logo=materialdesign&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase%20Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)
![Retrofit](https://img.shields.io/badge/Retrofit-48B983?style=for-the-badge&logo=square&logoColor=white)
![Android Studio](https://img.shields.io/badge/Android%20Studio-3DDC84?style=for-the-badge&logo=androidstudio&logoColor=white)

**Módulo:** Programación Multimedia y Dispositivos Móviles  
**Unidad de Trabajo Nº2:** Desarrollo de aplicaciones Android  
**Parte 8 · Actividad 8:** Persistencia en la Nube con Firestore, MVVM y Consumo de API REST

2º DAM · CIFP Villa de Agüimes

</div>

---

## 🎯 Objetivo

Evolucionar la capa de datos de **DAMFlix** incorporando sincronización reactiva en la nube con **Firebase Cloud Firestore** (operaciones CRUD completas en tiempo real) e integrar el consumo de servicios web externos con **Retrofit**, conectado a la API REST pública de **TVMaze**. Se mantiene la arquitectura **MVVM** y la navegación con `ModalNavigationDrawer`.

## ✅ Requisitos funcionales

| Requisito | Cómo se cumple |
|---|---|
| **1. Creación y vinculación de Firebase** | Proyecto `DAMFlix-Cloud` en Firebase Console con Cloud Firestore en modo de prueba. `google-services.json` dentro de `app/`, plugin `com.google.gms.google-services` en los dos `build.gradle.kts`, dependencias de Firebase y Retrofit, y permiso `INTERNET` en el `AndroidManifest.xml` |
| **2. Modelo de documento en la nube** | `PeliculaCloud` con `@DocumentId val id: String` y valores por defecto en todos sus atributos, incluido `posterUrl`, para que Firestore pueda deserializarla |
| **3. Repositorio reactivo CRUD** | `FirestorePeliculaRepository` sobre la colección `peliculas`: `observarPeliculas()` con `addSnapshotListener` envuelto en `callbackFlow`, y las funciones `suspend` `obtenerPorId`, `guardarPelicula`, `conmutarFavorito`, `actualizarPelicula` y `eliminarPelicula` |
| **4. ViewModel y pantallas CRUD** | `FirestorePeliculaViewModel` (con su Factory) que expone la lista con `Flow.stateIn()`. Pantallas de Catálogo Nube (favorito, editar y borrar), Formulario unificado de Alta/Edición y Detalle |
| **5. Capa de red y Mappers** | `ApiClient` Singleton con Retrofit y Gson hacia `https://api.tvmaze.com/`. DTOs (`PeliculaDto`, `NetworkDto`, `ImageDto`, `SearchResultDto`) y mapper `toDomain()` hacia `PeliculaCloud` |
| **6. Endpoints y resiliencia** | `PeliculaApiService` con `GET shows` y `GET search/shows?q=`. `ExplorarViewModel` con los estados `Cargando`, `Exito` y `Error`, capturando por separado `IOException` y `HttpException` |
| **7. Pantalla Explorar Online** | Nuevo destino en el Drawer con barra de búsqueda, indicador de carga, botón de reintento ante fallo de red y acción para importar una producción a Firestore |
| **Prohibición de cadenas hardcoded** | Todos los textos de las pantallas, el Drawer y los botones salen de `strings.xml` con `stringResource()` |

## 🏗️ Arquitectura

```
┌───────────────────────────────────────────────────────────────┐
│  UI / Jetpack Compose                                         │
│  (Catálogo, Alta/Edición, Detalle, Explorar, Drawer)          │
└───────────────┬───────────────────────────┬───────────────────┘
                │ Observa StateFlow         │ Observa StateFlow
                ▼                           ▼
┌───────────────────────────────┐ ┌─────────────────────────────┐
│ FirestorePeliculaViewModel    │ │ ExplorarViewModel           │
│ (lista en tiempo real, CRUD)  │ │ (estado: ExplorarUiState)   │
└───────────────┬───────────────┘ └───────┬─────────────┬───────┘
                │ Flow + suspend          │ Retrofit    │ Importar
                ▼                         ▼             │
┌───────────────────────────────┐ ┌───────────────────┐ │
│ FirestorePeliculaRepository   │ │ ApiClient         │ │
│ callbackFlow + await()        │ │ PeliculaApiService│ │
└───────────────┬───────────────┘ │ PeliculaDto       │ │
                │                 │  └─ toDomain()    │ │
                ▼                 └─────────┬─────────┘ │
     Cloud Firestore                        ▼           │
     colección "peliculas"        API REST TVMaze       │
                ▲───────────────────────────────────────┘
```

## ⚙️ Funcionamiento

### Firebase: proyecto y vinculación

1. En [Firebase Console](https://console.firebase.google.com/) se crea el proyecto `DAMFlix-Cloud`.
2. En **Compilación > Firestore Database** se crea la base de datos en **modo de prueba**.
3. Se registra la app Android con el paquete `com.example.damflix` y se coloca `google-services.json` en la carpeta `app/` (o se vincula con el asistente **Tools > Firebase**).
4. La colección `peliculas` no se crea a mano: aparece al guardar la primera película.

### Modelo de documento: PeliculaCloud

Firestore necesita un constructor vacío para convertir cada documento en un objeto Kotlin, por eso todos los atributos tienen valor por defecto:

```kotlin
data class PeliculaCloud(
    @DocumentId val id: String = "", // Firestore inyecta aquí el ID único del documento
    val titulo: String = "",
    val director: String = "",
    val anio: Int = 0,
    val esVista: Boolean = false,
    val esFavorita: Boolean = false,
    val posterUrl: String = ""
)
```

A diferencia de Room (clave `Int` autogenerada), el identificador de Firestore es un `String`.

### Repositorio: CRUD con corrutinas

| Operación | Método |
|---|---|
| **C**reate | `collection("peliculas").add(pelicula).await()` |
| **R**ead (lista) | `addSnapshotListener` envuelto en `callbackFlow` |
| **R**ead (por ID) | `document(id).get().await().toObject(...)` |
| **U**pdate parcial | `document(id).update("esFavorita", ...).await()` |
| **U**pdate completo | `document(id).set(pelicula).await()` |
| **D**elete | `document(id).delete().await()` |

El listado reactivo avisa a la app cada vez que cambia algo en la nube, y `awaitClose` quita el listener cuando el `Flow` deja de recogerse:

```kotlin
fun observarPeliculas(): Flow<List<PeliculaCloud>> = callbackFlow {
    val listener = coleccionPeliculas.addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        val lista = snapshot?.toObjects(PeliculaCloud::class.java).orEmpty()
        trySend(lista)
    }
    awaitClose { listener.remove() }
}
```

### ViewModel: FirestorePeliculaViewModel

Convierte el `Flow` del repositorio en `StateFlow` con `stateIn()` y ofrece las acciones de crear, cargar por ID, editar, conmutar favorito y borrar. Guarda además la película seleccionada (`peliculaSeleccionada`) para las pantallas de Detalle y Edición:

```kotlin
val listaPeliculas: StateFlow<List<PeliculaCloud>> = repository.observarPeliculas()
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
```

El `FirestorePeliculaViewModelFactory` lo construye con el repositorio, igual que en las partes anteriores.

### Pantallas CRUD

| Pantalla | Qué hace |
|---|---|
| `ListaPeliculasCloudScreen` | Catálogo en tiempo real. Cada tarjeta lleva botones de favorito, editar y eliminar. Si no hay películas muestra un mensaje |
| `FormularioPeliculaCloudScreen` | Formulario unificado: con `peliculaId` vacío funciona en **modo Creación** y con un ID carga el documento y funciona en **modo Edición** |
| `DetallePeliculaCloudScreen` | Consulta el documento por ID con `LaunchedEffect(peliculaId)` y muestra un indicador de carga hasta recibirlo |

Ninguna pantalla recibe el `navController`: se comunican con la navegación mediante lambdas (*Event Hoisting*).

### Capa de red: Retrofit + TVMaze

```kotlin
interface PeliculaApiService {
    @GET("shows")
    suspend fun obtenerCatalogoRemoto(): List<PeliculaDto>

    @GET("search/shows")
    suspend fun buscarProducciones(@Query("q") consulta: String): List<SearchResultDto>
}
```

`ApiClient` es un Singleton con `by lazy`. El mapper `toDomain()` convierte el JSON anidado de TVMaze (`network.name`, `image.medium`...) en un `PeliculaCloud`, de modo que la interfaz nunca depende de la estructura de la API externa.

### Resiliencia: ExplorarUiState

```kotlin
sealed interface ExplorarUiState {
    object Cargando : ExplorarUiState
    data class Exito(val peliculas: List<PeliculaCloud>) : ExplorarUiState
    data class Error(val mensajeResId: Int) : ExplorarUiState
}
```

| Estado | Cuándo ocurre | Qué muestra la pantalla |
|---|---|---|
| `Cargando` | Al iniciar y durante cada consulta | `CircularProgressIndicator` |
| `Exito` | La API devolvió resultados | Lista de producciones con botón para importar |
| `Error` | Falló la consulta | Mensaje de error y botón **Reintentar** |

Los fallos se capturan de forma diferenciada: `IOException` (fallo físico de red: modo avión, sin cobertura) y `HttpException` (el servidor respondió con un error HTTP). El error guarda el **id del string** y no el texto, porque el ViewModel no puede usar `stringResource()`.

### Navegación

`Ruta` incorpora los destinos nuevos. Detalle y Editar reciben ahora el ID `String` del documento:

```kotlin
object Explorar : Ruta("explorar", R.string.menu_explorar, Icons.Filled.Public)

object Detalle : Ruta("detalle/{peliculaId}", R.string.menu_catalogo, Icons.Filled.Info) {
    fun crearRuta(peliculaId: String) = "detalle/$peliculaId"
}

object Editar : Ruta("editar/{peliculaId}", R.string.titulo_editar_pelicula, Icons.Filled.Edit) {
    fun crearRuta(peliculaId: String) = "editar/$peliculaId"
}
```

En el `NavHost` los argumentos se declaran con `NavType.StringType`. El Drawer muestra **Inicio, Catálogo, Añadir Película y Explorar Online**; Detalle y Editar no aparecen en el menú: solo se llega a ellos desde el catálogo. La app arranca en el **Catálogo**.

### Textos en strings.xml

Los textos nuevos están en la sección `Actividad 8`: `menu_alta`, `menu_explorar`, `titulo_nueva_pelicula`, `titulo_editar_pelicula`, `label_titulo`, `label_director`, `label_anio`, `label_ya_vista`, `label_buscar_api`, `btn_guardar`, `btn_actualizar`, `btn_volver`, `btn_importar_nube`, `btn_reintentar`, `msg_catalogo_vacio`, `estado_vista`, `estado_pendiente`, `desc_favorito`, `desc_editar`, `desc_eliminar`, `error_sin_conexion` y `error_servidor_http`. Los datos de cada película (título, director...) vienen de Firestore o de TVMaze, no son textos fijos de la interfaz.

## 🗂️ Estructura

```
app/
├── google-services.json                         # Configuración de Firebase
└── src/main
    ├── AndroidManifest.xml                      # Permiso INTERNET
    ├── java/com/example/damflix
    │   ├── MainActivity.kt                      # Crea los dos ViewModel con sus Factory
    │   ├── DAMFlixApplication.kt                # Repositorios (by lazy)
    │   ├── Pantallas.kt                         # PantallaInicio y perfil
    │   ├── model
    │   │   ├── PeliculaCloud.kt                 # Documento de Firestore
    │   │   ├── FirestorePeliculaRepository.kt   # CRUD + callbackFlow
    │   │   ├── remote
    │   │   │   ├── PeliculaDto.kt               # DTOs de TVMaze + toDomain()
    │   │   │   ├── PeliculaApiService.kt        # Endpoints Retrofit
    │   │   │   └── ApiClient.kt                 # Singleton Retrofit
    │   │   └── (clases de Room de la Parte 7)
    │   ├── viewmodel
    │   │   ├── FirestorePeliculaViewModel.kt
    │   │   ├── FirestorePeliculaViewModelFactory.kt
    │   │   ├── ExplorarUiState.kt               # Estado sellado de Explorar
    │   │   ├── ExplorarViewModel.kt             # Retrofit + IOException/HttpException
    │   │   ├── ExplorarViewModelFactory.kt
    │   │   └── (ViewModels de Room de la Parte 7)
    │   ├── view
    │   │   └── Ruta.kt                          # Rutas (+ Explorar y Editar)
    │   └── ui
    │       ├── screens
    │       │   ├── AppDAMFlixMainScreen.kt      # Drawer, Scaffold y NavHost
    │       │   ├── ListaPeliculasCloudScreen.kt
    │       │   ├── FormularioPeliculaCloudScreen.kt
    │       │   ├── DetallePeliculaCloudScreen.kt
    │       │   └── PantallaExplorarScreen.kt
    │       └── theme
    └── res
        └── values
            └── strings.xml                      # Todos los textos de la interfaz
```

Las clases de Firestore y del repositorio están en el paquete `model` (capa de datos), la capa de red en `model/remote`, los ViewModel en `viewmodel` y las rutas de navegación en `view`. Las clases de Room de la Parte 7 se conservan en el proyecto, pero la app ya no las usa.

## 🧪 Cómo probar el CRUD en la nube y Explorar Online

1. Abre la app: el **Catálogo** aparece vacío con el mensaje «No hay películas en tu nube todavía».
2. Abre el menú lateral, entra en **Añadir Película**, rellena el formulario y guarda. Vuelves al catálogo y la película aparece; en Firebase Console, dentro de Firestore, verás la colección `peliculas` con el documento.
3. Cambia un campo del documento desde la consola web: la app se actualiza sola, sin recargar.
4. Pulsa el **corazón**: cambia `esFavorita` en Firestore.
5. Pulsa el **lápiz**: se abre el formulario en modo edición con los datos cargados. Cambia el título y pulsa **Actualizar Película**.
6. Pulsa sobre una **tarjeta**: se abre el detalle y, al terminar de cargar, se muestran director, año y estado. Pulsa **← Volver al Catálogo**.
7. Pulsa la **papelera**: el documento desaparece de la lista y de Firestore.
8. Abre **Explorar Online**: aparece el indicador de carga y después la lista de producciones de TVMaze. Escribe «batman» en el buscador para filtrar.
9. Pulsa **Guardar en mi nube** en una producción: se importa a Firestore y aparece en el catálogo.
10. Activa el **modo avión** y abre Explorar Online: se muestra el mensaje de error con el botón **Reintentar**. Desactívalo y reintenta.

## 🚀 Cómo ejecutarlo

1. Clona el repositorio:
```bash
git clone https://github.com/ivanhernandezbetancor/DAMFlix-PARTE-8.git
```
2. Ábrelo con **Android Studio**.
3. Comprueba que `app/google-services.json` está en su sitio (es el de tu proyecto de Firebase) y que Firestore está creado en modo de prueba.
4. Espera a que termine la sincronización de Gradle.
5. Ejecuta la app en un emulador o en un dispositivo físico **con conexión a Internet**.

## 🛠️ Tecnologías

- Kotlin
- Jetpack Compose
- Material 3 (`ModalNavigationDrawer`, `Card`)
- Navigation Compose (argumentos con `navArgument` y `NavType.StringType`)
- Firebase Cloud Firestore
- Retrofit + Gson (API REST TVMaze)
- Corrutinas (`viewModelScope`, `callbackFlow`, `await`) y `Flow`
- ViewModel y `StateFlow`

### Dependencias necesarias

En el `build.gradle.kts` de la raíz:

```kotlin
id("com.google.gms.google-services") version "4.6.0" apply false
```

En `app/build.gradle.kts`, plugin y `dependencies`:

```kotlin
id("com.google.gms.google-services")

// Firebase (el BOM gestiona las versiones compatibles)
implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
implementation("com.google.firebase:firebase-firestore")

// Retrofit y convertidor JSON (Gson)
implementation("com.squareup.retrofit2:retrofit:3.0.0")
implementation("com.squareup.retrofit2:converter-gson:3.0.0")
```

En `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```