# Integración de TurcoEspañol Kids con Android

El proyecto `AppTurcoEspanol` ya usa Retrofit 3.0.0, Gson y `GET api/traduccion` desde `network/TraduccionApi.kt`. Esa consulta funciona con los mismos campos `palabra` y `traduccion`. Los ejemplos siguientes añaden un catálogo remoto opcional y una pantalla de administración para la variante local de desarrollo.

## Dependencias y conexión local

El `app/build.gradle.kts` del proyecto Android ya incluye estas dependencias. Comprueba que sigan presentes antes de sincronizar Gradle.

```kotlin
dependencies {
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
}
```

Mantén el permiso `INTERNET` como hijo de `<manifest>` en `app/src/main/AndroidManifest.xml`.

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Quita `android:usesCleartextTraffic="true"` de la etiqueta `<application>` del manifest principal. En `app/src/debug/AndroidManifest.xml` añade la política local. La declaración adicional de red local permite solicitar acceso en un emulador Android 17 cuando corresponda.

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.ACCESS_LOCAL_NETWORK" />
    <application android:networkSecurityConfig="@xml/network_security_config_debug" />
</manifest>
```

Crea `app/src/debug/res/xml/network_security_config_debug.xml` para habilitar HTTP hacia el alias del computador. Para la demostración puedes usar una imagen de emulador con API 36. En Android 17 o superior, para una app que apunta a SDK 37, comprueba y solicita `ACCESS_LOCAL_NETWORK` en ejecución cuando hagas conexiones a la red local. [Red del emulador](https://developer.android.com/studio/run/emulator-networking-address) · [Política de red](https://developer.android.com/privacy-and-security/security-config) · [Permiso de red local](https://developer.android.com/privacy-and-security/local-network-permission?hl=es)

```xml
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">10.0.2.2</domain>
    </domain-config>
</network-security-config>
```

## Modelos y servicio Retrofit

Coloca los cuatro archivos de lectura en `app/src/main/java/com/example/appturcoespanol/vocabularioremoto/`. Crea `RetrofitService.kt` con los modelos y las operaciones.

```kotlin
package com.example.appturcoespanol.vocabularioremoto

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class ConsultaTraduccion(val palabra: String, val traduccion: String)

data class VocabularioDto(
    val id: Long,
    val espanol: String,
    val turco: String,
    val categoria: String
)

data class VocabularioRequest(val espanol: String, val turco: String, val categoria: String)

interface RetrofitService {
    @GET("api/traduccion")
    suspend fun consultar(@Query("palabra") palabra: String): ConsultaTraduccion

    @GET("api/traducciones")
    suspend fun diccionario(): Map<String, String>

    @GET("api/vocabulario")
    suspend fun listar(): List<VocabularioDto>

    @GET("api/vocabulario/{id}")
    suspend fun buscar(@Path("id") id: Long): VocabularioDto

    @GET("api/vocabulario/categoria/{categoria}")
    suspend fun filtrar(@Path("categoria") categoria: String): List<VocabularioDto>

    @GET("api/categorias")
    suspend fun categorias(): List<String>

    @POST("api/vocabulario")
    suspend fun crear(@Body datos: VocabularioRequest): VocabularioDto

    @PUT("api/vocabulario/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body datos: VocabularioRequest): VocabularioDto

    @DELETE("api/vocabulario/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}

object RetrofitClient {
    fun crear(baseUrl: String): RetrofitService =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RetrofitService::class.java)
}
```

## Repositorio y estados

Crea `VocabularioRemotoRepository.kt`. Retrofit ejecuta las llamadas `suspend` de forma asíncrona. Ante un DELETE exitoso, el repositorio acepta `204` y termina sin leer JSON. Para errores HTTP, conserva el mensaje y los campos que envía la API.

```kotlin
package com.example.appturcoespanol.vocabularioremoto

import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

class VocabularioRemotoRepository(private val api: RetrofitService) {
    suspend fun consultar(palabra: String) = api.consultar(palabra)
    suspend fun diccionario() = api.diccionario()
    suspend fun listar() = api.listar()
    suspend fun buscar(id: Long) = api.buscar(id)
    suspend fun filtrar(categoria: String) = api.filtrar(categoria)
    suspend fun categorias() = api.categorias()
    suspend fun crear(datos: VocabularioRequest) = api.crear(datos)
    suspend fun actualizar(id: Long, datos: VocabularioRequest) = api.actualizar(id, datos)

    suspend fun eliminar(id: Long) {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }
}

sealed interface EstadoRemoto<out T> {
    data object Inicial : EstadoRemoto<Nothing>
    data object Cargando : EstadoRemoto<Nothing>
    data class Exito<T>(val datos: T) : EstadoRemoto<T>
    data class Error(val mensaje: String) : EstadoRemoto<Nothing>
}

private data class ErrorApi(val mensaje: String?, val campos: Map<String, String>?)

internal suspend fun <T> ejecutar(operacion: suspend () -> T): EstadoRemoto<T> =
    try {
        EstadoRemoto.Exito(operacion())
    } catch (error: CancellationException) {
        throw error
    } catch (error: HttpException) {
        val detalle = runCatching {
            error.response()?.errorBody()?.use { cuerpo ->
                Gson().fromJson(cuerpo.charStream(), ErrorApi::class.java)
            }
        }.getOrNull()
        val textos = listOfNotNull(detalle?.mensaje) + detalle?.campos.orEmpty().values
        EstadoRemoto.Error(textos.joinToString(" ").ifBlank { "La API respondió HTTP " + error.code() })
    } catch (error: IOException) {
        EstadoRemoto.Error("Revisa la conexión con Spring Boot y vuelve a intentar.")
    } catch (error: JsonParseException) {
        EstadoRemoto.Error("La respuesta de la API tiene un formato inesperado.")
    }
```

## Consulta y listado en MVVM

Crea `ConsultaVocabularioViewModel.kt`. Cada acción expone su propio `StateFlow`. La pantalla observa ambos con el ciclo de vida de Compose.

```kotlin
package com.example.appturcoespanol.vocabularioremoto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ConsultaVocabularioViewModel(private val repositorio: VocabularioRemotoRepository) : ViewModel() {
    private val _consulta = MutableStateFlow<EstadoRemoto<ConsultaTraduccion>>(EstadoRemoto.Inicial)
    val consulta = _consulta.asStateFlow()

    private val _lista = MutableStateFlow<EstadoRemoto<List<VocabularioDto>>>(EstadoRemoto.Inicial)
    val lista = _lista.asStateFlow()

    fun consultar(palabra: String) = cargar(_consulta) { repositorio.consultar(palabra) }

    fun listar() = cargar(_lista, repositorio::listar)

    private fun <T> cargar(estado: MutableStateFlow<EstadoRemoto<T>>, peticion: suspend () -> T) {
        if (estado.value == EstadoRemoto.Cargando) return
        estado.value = EstadoRemoto.Cargando
        viewModelScope.launch { estado.value = ejecutar(peticion) }
    }
}
```

Crea `PantallaVocabularioRemoto.kt` y usa `PantallaVocabularioRemoto(repositorio)` como destino de lectura. La consulta individual sigue devolviendo `No disponible` como resultado válido.

```kotlin
package com.example.appturcoespanol.vocabularioremoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

@Composable
fun PantallaVocabularioRemoto(repositorio: VocabularioRemotoRepository) {
    val factory = remember(repositorio) {
        viewModelFactory { initializer { ConsultaVocabularioViewModel(repositorio) } }
    }
    val modelo: ConsultaVocabularioViewModel = viewModel(factory = factory)
    val consulta by modelo.consulta.collectAsStateWithLifecycle()
    val lista by modelo.lista.collectAsStateWithLifecycle()
    var palabra by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = palabra,
            onValueChange = { palabra = it },
            label = { Text("Palabra en español") }
        )
        Button(
            enabled = palabra.isNotBlank() && consulta != EstadoRemoto.Cargando,
            onClick = { modelo.consultar(palabra) }
        ) { Text("Consultar traducción") }
        MostrarEstado(consulta) { Text(it.palabra + " → " + it.traduccion) }

        Button(
            enabled = lista != EstadoRemoto.Cargando,
            onClick = { modelo.listar() }
        ) { Text("Cargar vocabulario") }
        MostrarEstado(lista) { registros ->
            if (registros.isEmpty()) Text("El vocabulario está vacío.")
            registros.forEach { Text(it.espanol + " → " + it.turco + " · " + it.categoria) }
        }
    }
}

@Composable
internal fun <T> MostrarEstado(estado: EstadoRemoto<T>, exito: @Composable (T) -> Unit) {
    when (estado) {
        EstadoRemoto.Inicial -> Unit
        EstadoRemoto.Cargando -> CircularProgressIndicator()
        is EstadoRemoto.Error -> Text(estado.mensaje)
        is EstadoRemoto.Exito -> exito(estado.datos)
    }
}
```

## Administración local

Crea `PantallaAdministracionLocal.kt` en `app/src/debug/java/com/example/appturcoespanol/vocabularioremoto/` y llama a esta pantalla solo desde un punto de entrada de desarrollo. El catálogo y las lecciones para niños usan la pantalla de consulta. En un despliegue, valida el rol administrativo en el backend y utiliza HTTPS.

```kotlin
package com.example.appturcoespanol.vocabularioremoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdministrarVocabularioViewModel(private val repositorio: VocabularioRemotoRepository) : ViewModel() {
    private val _lista = MutableStateFlow<EstadoRemoto<List<VocabularioDto>>>(EstadoRemoto.Inicial)
    val lista = _lista.asStateFlow()

    private val _accion = MutableStateFlow<EstadoRemoto<String>>(EstadoRemoto.Inicial)
    val accion = _accion.asStateFlow()

    init { listar() }

    fun listar() {
        if (ocupado()) return
        _lista.value = EstadoRemoto.Cargando
        viewModelScope.launch { _lista.value = ejecutar(repositorio::listar) }
    }

    fun guardar(id: Long?, datos: VocabularioRequest) = modificar {
        if (id == null) {
            "Registro creado · " + repositorio.crear(datos).espanol
        } else {
            "Registro actualizado · " + repositorio.actualizar(id, datos).espanol
        }
    }

    fun eliminar(id: Long) = modificar {
        repositorio.eliminar(id)
        "Registro eliminado."
    }

    private fun ocupado() = _lista.value == EstadoRemoto.Cargando || _accion.value == EstadoRemoto.Cargando

    private fun modificar(peticion: suspend () -> String) {
        if (ocupado()) return
        _accion.value = EstadoRemoto.Cargando
        viewModelScope.launch {
            val resultado = ejecutar(peticion)
            if (resultado is EstadoRemoto.Exito) _lista.value = ejecutar(repositorio::listar)
            _accion.value = resultado
        }
    }
}

@Composable
fun PantallaAdministracionLocal(repositorio: VocabularioRemotoRepository) {
    val factory = remember(repositorio) {
        viewModelFactory { initializer { AdministrarVocabularioViewModel(repositorio) } }
    }
    val modelo: AdministrarVocabularioViewModel = viewModel(factory = factory)
    val lista by modelo.lista.collectAsStateWithLifecycle()
    val accion by modelo.accion.collectAsStateWithLifecycle()
    val ocupado = lista == EstadoRemoto.Cargando || accion == EstadoRemoto.Cargando

    var seleccionado by rememberSaveable { mutableStateOf<Long?>(null) }
    var espanol by rememberSaveable { mutableStateOf("") }
    var turco by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("Naturaleza") }
    var pendienteDeBorrar by remember { mutableStateOf<VocabularioDto?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(espanol, { espanol = it }, label = { Text("Español") })
        OutlinedTextField(turco, { turco = it }, label = { Text("Turco") })
        OutlinedTextField(categoria, { categoria = it }, label = { Text("Categoría") })
        Button(
            enabled = !ocupado && espanol.isNotBlank() && turco.isNotBlank() && categoria.isNotBlank(),
            onClick = { modelo.guardar(seleccionado, VocabularioRequest(espanol, turco, categoria)) }
        ) { Text(if (seleccionado == null) "Crear" else "Actualizar") }
        TextButton(
            enabled = !ocupado,
            onClick = {
                seleccionado = null
                espanol = ""
                turco = ""
                categoria = "Naturaleza"
            }
        ) { Text("Nuevo registro") }

        MostrarEstado(accion) { Text(it) }
        Button(enabled = !ocupado, onClick = modelo::listar) { Text("Recargar") }

        MostrarEstado(lista) { registros ->
            if (registros.isEmpty()) Text("El vocabulario está vacío.")
            registros.forEach { registro ->
                Text(registro.espanol + " → " + registro.turco + " · " + registro.categoria)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(enabled = !ocupado, onClick = {
                        seleccionado = registro.id
                        espanol = registro.espanol
                        turco = registro.turco
                        categoria = registro.categoria
                    }) { Text("Editar") }
                    TextButton(enabled = !ocupado, onClick = { pendienteDeBorrar = registro }) {
                        Text("Eliminar")
                    }
                }
            }
        }
    }

    pendienteDeBorrar?.let { registro ->
        AlertDialog(
            onDismissRequest = { pendienteDeBorrar = null },
            title = { Text("¿Eliminar " + registro.espanol + "?") },
            confirmButton = {
                TextButton(onClick = {
                    modelo.eliminar(registro.id)
                    if (seleccionado == registro.id) seleccionado = null
                    pendienteDeBorrar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendienteDeBorrar = null }) { Text("Cancelar") }
            }
        )
    }
}
```

## Abrir la pantalla de prueba

En la variante `debug`, crea `DemoApiLocal.kt` en el mismo paquete de desarrollo. Puedes llamar a `DemoApiLocal()` desde el contenido Compose de la actividad que uses para demostrar las consultas. Para una actividad de administración de desarrollo, llama a `DemoApiLocal(administrar = true)` y mantén esa actividad fuera de la navegación de las lecciones.

```kotlin
package com.example.appturcoespanol.vocabularioremoto

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Composable
fun DemoApiLocal(administrar: Boolean = false) {
    val contexto = LocalContext.current
    var redDisponible by remember(contexto) {
        mutableStateOf(
            Build.VERSION.SDK_INT < 37 || ContextCompat.checkSelfPermission(
                contexto, Manifest.permission.ACCESS_LOCAL_NETWORK
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permisoRed = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        redDisponible = concedido
    }
    if (!redDisponible) {
        Column {
            Text("Permite el acceso local para conectar con Spring Boot.")
            Button(onClick = { permisoRed.launch(Manifest.permission.ACCESS_LOCAL_NETWORK) }) {
                Text("Permitir red local")
            }
        }
        return
    }

    val repositorio = remember {
        VocabularioRemotoRepository(RetrofitClient.crear("http://10.0.2.2:8080/"))
    }
    if (administrar) {
        PantallaAdministracionLocal(repositorio)
    } else {
        PantallaVocabularioRemoto(repositorio)
    }
}
```

1. Inicia el backend y comprueba `http://localhost:8080/api/traduccion?palabra=gato` desde el computador.
2. En el emulador, usa la lección que ya tiene **Consultar API REST** o la pantalla de consulta anterior. Prueba `gato`, `ÁRBOL` y `computadora`.
3. Abre la pantalla de administración en la variante local. Crea `luna / ay / Naturaleza`, edita el registro y comprueba el cambio en el listado. Elimina el registro de prueba.
4. Detén el backend y repite una consulta para ver el estado de error. Si la conexión falla mientras el servidor está activo, revisa la política HTTP de `debug`, el puerto y, en Android 17, el permiso de red local. Usa una URL HTTPS de tu entorno cuando prepares una versión publicada.
