# TurcoEspañol Kids API

Backend para TurcoEspañol Kids, aplicación educativa de DSY1105 en Duoc UC. Sirve vocabulario español–turco a niños turcoparlantes menores de 10 años que comienzan a aprender español. La API permite consultar el diccionario desde Android y mantener sus registros por separado.

## Ejecutar en Windows

Instala un JDK 21 y abre PowerShell en la carpeta que contiene `pom.xml`. El Maven Wrapper usa Maven 3.10.1 y descarga las dependencias de Maven Central en la primera ejecución. Deja disponible el puerto 8080.

```powershell
java -version
.\mvnw.cmd -version
.\mvnw.cmd spring-boot:run
```

El servidor escucha en `127.0.0.1:8080`. Para comprobarlo, abre [la consulta de gato](http://localhost:8080/api/traduccion?palabra=gato).

También puedes generar y ejecutar el JAR desde la raíz del proyecto.

```powershell
.\mvnw.cmd clean package
java -jar target\api-turco-espanol-0.0.1-SNAPSHOT.jar
```

## Tecnologías

| Tecnología | Uso |
| --- | --- |
| Java 21 y Maven Wrapper 3.10.1 | Compilación y empaquetado |
| Spring Boot 4.2.0 y Spring MVC | API REST en el puerto 8080 |
| Spring Data JPA, Hibernate 7.4.15.Final y H2 2.5.252 | Persistencia en archivo |
| Jakarta Bean Validation | Validación de los cuerpos JSON |
| Springdoc OpenAPI 3.2.1 y Swagger UI | Contratos y pruebas manuales de los endpoints |
| JUnit Jupiter 5.14.5, Mockito 5.24.0 y MockMvc | Pruebas unitarias y de integración |

Springdoc 3.2.1 admite Spring Boot 4.2. Las pruebas fijan JUnit 5 para la evaluación y crean contextos de Spring de forma explícita. La extensión `SpringExtension` de Spring Framework 7 requiere JUnit 6. [Matriz de Springdoc](https://springdoc.org/#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot) · [Pruebas en Spring Framework](https://docs.spring.io/spring/reference/7.0/testing/testcontext-framework/support-classes.html)

## Arquitectura

Una solicitud entra por el controlador, que valida el cuerpo y delega al servicio. El servicio aplica la normalización y las reglas de negocio dentro de transacciones. El repositorio usa JPA para leer y escribir en H2. Los DTO definen el contrato JSON y el manejador de excepciones traduce errores a respuestas HTTP.

```text
src/main/java/com/example/api_turco_espanol/
├── ApiTurcoEspanolApplication.java
├── controller/       TraduccionController
├── service/          TraduccionService
├── repository/       TraduccionRepository
├── model/            Traduccion, Categoria, CargaInicial
├── dto/              TraduccionRequest, TraduccionResponse,
│                     TraduccionConsultaResponse, ErrorResponse
├── config/           DataInitializer
├── exception/        GlobalExceptionHandler, VocabularioException
└── util/             TextoEspanol
```

## Base de datos

H2 escribe en `data/turco-espanol.mv.db`, relativo al directorio desde el que arranca Spring Boot. Usa el mismo directorio en cada ejecución. Hibernate conserva el esquema y los datos con `spring.jpa.hibernate.ddl-auto=update`.

| Variable de entorno | Valor de desarrollo |
| --- | --- |
| `VOCABULARIO_DB_URL` | `jdbc:h2:file:./data/turco-espanol;DB_CLOSE_ON_EXIT=FALSE` |
| `VOCABULARIO_DB_USER` | `sa` |
| `VOCABULARIO_DB_PASSWORD` | Vacío |

La tabla `traducciones` almacena el ID numérico generado, las palabras, la categoría y una clave española normalizada con restricción de unicidad. Al iniciar por primera vez, `DataInitializer` carga las 37 traducciones y registra la carga en `cargas_iniciales` dentro de la misma transacción. En arranques posteriores, las altas, las ediciones y las bajas quedan tal como se guardaron, incluso si se vació el diccionario.

Las búsquedas en español ignoran mayúsculas, tildes y espacios sobrantes. El CRUD conserva la grafía española para mostrarla y conserva los caracteres turcos, como `ğ`, `ş` e `ı`.

### Consola H2 local

Inicia Spring Boot con el perfil `dev` desde la raíz.

```powershell
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'
```

Abre [la consola H2](http://localhost:8080/h2-console/) y elige conexión embebida. Usa el controlador `org.h2.Driver`, la misma URL JDBC de la aplicación y el usuario `sa` con la contraseña vacía si mantuviste los valores de desarrollo. Ejecuta `SELECT * FROM traducciones ORDER BY id;` para inspeccionar los registros. El perfil predeterminado tiene la consola desactivada.

## Swagger

Usa [Swagger UI](http://localhost:8080/swagger-ui/index.html) para ver los esquemas y probar solicitudes. La [especificación OpenAPI](http://localhost:8080/v3/api-docs) está disponible en JSON.

## Endpoints

| Método | Ruta | Resultado |
| --- | --- | --- |
| GET | `/api/traduccion?palabra=gato` | `200` con `palabra` y `traduccion`. `400` si falta el parámetro. |
| GET | `/api/traducciones` | `200` con el diccionario de claves normalizadas. |
| GET | `/api/vocabulario` | `200` con los registros completos, ordenados por ID. |
| GET | `/api/vocabulario/{id}` | `200` con el registro. `400` para ID inválido y `404` si no existe. |
| GET | `/api/vocabulario/categoria/{categoria}` | `200` con una lista, que puede estar vacía. `400` para una categoría inválida. |
| POST | `/api/vocabulario` | `201` con el registro generado y la cabecera `Location`. `400` para datos inválidos y `409` para duplicados. |
| PUT | `/api/vocabulario/{id}` | `200` con el registro actualizado. `400` para datos inválidos, `404` si no existe y `409` para duplicados. |
| DELETE | `/api/vocabulario/{id}` | `204` sin cuerpo. `400` para ID inválido y `404` si no existe. |
| GET | `/api/categorias` | `200` con los nombres de las nueve categorías admitidas. |

Para POST y PUT usa `Content-Type: application/json`. Un tipo de contenido incompatible recibe `415`. Un fallo interno en la API devuelve `500` con un mensaje genérico. Los ID deben ser enteros positivos. El filtro y las solicitudes de escritura admiten categorías con o sin tildes y devuelven el nombre canónico, por ejemplo `Números`. Las categorías disponibles se conservan aunque queden sin palabras.

### Ejemplos JSON

`GET /api/traduccion?palabra=gato` devuelve HTTP `200`.

```json
{"palabra":"gato","traduccion":"kedi"}
```

`GET /api/traduccion?palabra=computadora` también devuelve HTTP `200`.

```json
{"palabra":"computadora","traduccion":"No disponible"}
```

`GET /api/traducciones` devuelve un objeto de cadenas. Ejemplo parcial.

```json
{"gato":"kedi","pajaro":"kuş","agua":"su"}
```

Para crear un registro, envía `POST /api/vocabulario` con este cuerpo.

```json
{"espanol":"luna","turco":"ay","categoria":"Naturaleza"}
```

Respuesta `201` con un ID ilustrativo y `Location: http://localhost:8080/api/vocabulario/38`.

```json
{"id":38,"espanol":"luna","turco":"ay","categoria":"Naturaleza"}
```

Para modificar ese registro, envía `PUT /api/vocabulario/38` con los tres campos.

```json
{"espanol":"luna llena","turco":"dolunay","categoria":"Naturaleza"}
```

Respuesta `200`.

```json
{"id":38,"espanol":"luna llena","turco":"dolunay","categoria":"Naturaleza"}
```

Una solicitud con la palabra en español vacía devuelve `400` y un campo de error específico.

```json
{
  "estado": 400,
  "mensaje": "Revisa los campos indicados.",
  "ruta": "/api/vocabulario",
  "campos": {"espanol": "Escribe la palabra en español."}
}
```

## Ejecutar las pruebas

```powershell
.\mvnw.cmd clean test
```

- `TraduccionServiceTest` usa Mockito para simular el repositorio.
- `TraduccionControllerTest` usa MockMvc con el servicio simulado para verificar rutas, JSON, validaciones y códigos HTTP.
- `TraduccionRepositoryTest` comprueba Hibernate y sus restricciones contra H2 en memoria.
- `ApiTurcoEspanolApplicationTests` verifica el diccionario original completo y reinicia la aplicación sobre un archivo H2 temporal para comprobar altas, ediciones y bajas.

Los informes quedan en `target/surefire-reports/`.

## Android

El emulador usa la base `http://10.0.2.2:8080/`. El código actual que llama a `api/traduccion` puede seguir usando sus modelos y el parámetro `palabra`. La guía incluye el listado remoto, la administración local, los estados de UI y los permisos. [Integración Android](INTEGRACION_ANDROID.md)

Para defender el proyecto, sigue el recorrido de navegador, Swagger, H2, pruebas y reinicio. [Guía de demostración](GUIA_DEMOSTRACION.md)

## Alcance y mejoras futuras

- El servicio ofrece búsquedas en un diccionario y trabaja con nueve categorías fijas.
- H2 en archivo y la actualización automática del esquema están pensados para el desarrollo académico en un equipo. Para un despliegue, evalúa una base administrada, migraciones versionadas y copias de seguridad.
- Los endpoints de escritura carecen de autenticación y autorización. Antes de publicar la API, incorpora HTTPS y protege POST, PUT y DELETE con un rol de administración. Mantén H2 desactivado y configura los secretos fuera del repositorio.
- Si el catálogo crece, incorpora paginación y búsqueda parcial con pruebas de contrato para Android.
