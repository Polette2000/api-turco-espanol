# API REST español–turco — Proyecto AppTurcoEspanol

Este es el proyecto **Spring Boot** actualizado. Conserva el endpoint que la aplicación Android ya consume con Retrofit y amplía el diccionario a **las 36 palabras (9 categorías) de `VocabularioRepository.kt`**; además se mantiene `agua → su` de la API original (**37 entradas en total**).

## Cómo abrir e iniciar en Windows

1. Descomprime este ZIP. La carpeta `api-turco-espanol` contiene directamente `pom.xml` y `mvnw.cmd` (se eliminó el anidamiento duplicado del ZIP anterior).
2. En Visual Studio Code abre la **carpeta `api-turco-espanol`** (File → Open Folder).
3. Abre Terminal → New Terminal y comprueba que estás junto a `pom.xml`.
4. Ejecuta `./mvnw.cmd spring-boot:run` en PowerShell o `mvnw.cmd spring-boot:run` en CMD. El proyecto está configurado para **Java 21** en `pom.xml`.
5. No abras otra instancia de Spring Boot en el mismo puerto 8080.

Si aparece `Port 8080 was already in use`, probablemente ya se está ejecutando otra instancia. Primero consulta la dirección del paso siguiente. Evita cerrar procesos desconocidos.

## Cómo comprobar la API en Chrome

- `http://localhost:8080/api/traduccion?palabra=hola` → `{ "palabra": "hola", "traduccion": "merhaba" }`
- `http://localhost:8080/api/traduccion?palabra=manzana` → `{ "palabra": "manzana", "traduccion": "elma" }`
- `http://localhost:8080/api/traduccion?palabra=plátano` → `{ "palabra": "plátano", "traduccion": "muz" }` (Chrome codifica automáticamente los caracteres especiales).
- `http://localhost:8080/api/traduccion?palabra=desconocida` → `No disponible` en el campo `traduccion`.
- `http://localhost:8080/api/traducciones` → lista completa de las 37 traducciones.

La API acepta mayúsculas, espacios exteriores y las palabras sin tildes españolas, sin alterar la estructura JSON que Android espera. Si la palabra no existe devuelve `No disponible` como la API original.

## Integración con Android Studio

La aplicación Android **no está incluida en este ZIP**, solo el servidor/API. Si tu Android Studio ejecuta el emulador, Retrofit debe utilizar `http://10.0.2.2:8080/` como `baseUrl`. También necesita el permiso `INTERNET` y, para la prueba local con HTTP, habilitar temporalmente el tráfico sin cifrar en el manifest.

**Importante**: `localhost` funciona en Chrome del computador, pero **no** como `baseUrl` desde el emulador. El servidor debe mantenerse encendido durante las consultas. Para ejecutar un APK fuera de la red local, publica la API en un servidor accesible por HTTPS y actualiza `baseUrl`.

En Android: abre una lección de la app, presiona **Consultar API REST**, y debe mostrar la traducción de la palabra en español. Ejemplos: Manzana → `elma`, Hola → `merhaba`, Pájaro → `kuş`.

## Pruebas de API

Desde la terminal (sin iniciar el servidor) ejecuta:

```powershell
.\mvnw.cmd test
```

Se incluye `TraduccionControllerTest.java` con cinco pruebas que verifican las **36 palabras**, tildes/mayúsculas, palabra desconocida, compatibilidad con `agua` y tamaño del diccionario. Se mantiene la prueba original de carga del contexto Spring Boot.

## Categorías cubiertas

| Categoría | Cantidad |
|---|---:|
| Animales | 4 |
| Frutas | 4 |
| Naturaleza | 4 |
| Colores | 4 |
| Formas | 4 |
| Números | 4 |
| Saludos | 4 |
| Familia | 4 |
| Emociones | 4 |

## Archivos principales

- `src/main/java/com/example/api_turco_espanol/TraduccionController.java`: endpoints y diccionario.
- `src/test/java/com/example/api_turco_espanol/TraduccionControllerTest.java`: pruebas.
- `src/main/resources/application.properties`: configuración del servidor.
- `pom.xml`: Maven, Spring Boot y dependencias.

**Nota:** La API ofrece un diccionario fijo para el alcance del proyecto académico; no es un traductor universal. Para incorporar más palabras, agrega nuevas entradas en `crearDiccionario()` y sus pruebas.
