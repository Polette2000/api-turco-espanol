# Guía de demostración de TurcoEspañol Kids

## 1. Arrancar el backend

Abre PowerShell en la raíz del proyecto y usa un archivo H2 de demostración. Si ya existe una demostración anterior, elige otro nombre de archivo para partir de las 37 filas iniciales. Conserva la misma URL durante los reinicios de la defensa.

```powershell
java -version
$env:VOCABULARIO_DB_URL = 'jdbc:h2:file:./data/demostracion;DB_CLOSE_ON_EXIT=FALSE'
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'
```

Busca `Started ApiTurcoEspanolApplication` en la terminal. Mantén el servidor activo mientras haces las consultas.

## 2. Consultar el contrato de Android en el navegador

| Dirección | Resultado esperado |
| --- | --- |
| [http://localhost:8080/api/traduccion?palabra=gato](http://localhost:8080/api/traduccion?palabra=gato) | `{"palabra":"gato","traduccion":"kedi"}` |
| [http://localhost:8080/api/traduccion?palabra=%20%C3%81RBOL%20](http://localhost:8080/api/traduccion?palabra=%20%C3%81RBOL%20) | `{"palabra":" ÁRBOL ","traduccion":"ağaç"}` |
| [http://localhost:8080/api/traduccion?palabra=computadora](http://localhost:8080/api/traduccion?palabra=computadora) | `{"palabra":"computadora","traduccion":"No disponible"}` con HTTP `200` |
| [http://localhost:8080/api/traducciones](http://localhost:8080/api/traducciones) | Objeto JSON con 37 traducciones en una base recién creada |
| [http://localhost:8080/api/vocabulario](http://localhost:8080/api/vocabulario) | Lista JSON de registros con ID, español, turco y categoría |
| [http://localhost:8080/api/categorias](http://localhost:8080/api/categorias) | Lista de nueve categorías |

Muestra en las herramientas de red del navegador el estado `200` y el contenido JSON. La palabra consultada se conserva tal como se recibió y el servicio usa una clave normalizada para buscarla.

## 3. Abrir Swagger y H2

1. Abre [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html). Expande una operación del grupo **Vocabulario**, selecciona **Try it out**, completa sus campos y pulsa **Execute**. Puedes mostrar el contrato JSON en [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).
2. Abre [http://localhost:8080/h2-console/](http://localhost:8080/h2-console/). En **JDBC URL** escribe `jdbc:h2:file:./data/demostracion;DB_CLOSE_ON_EXIT=FALSE`. Usa `org.h2.Driver`, usuario `sa` y contraseña vacía para la configuración local. Pulsa **Connect**.
3. Ejecuta estas consultas en la consola. En una base recién creada, la primera muestra 37 filas y la segunda una fila de control.

```sql
SELECT id, espanol, turco, categoria, espanol_normalizado FROM traducciones ORDER BY id;
SELECT clave FROM cargas_iniciales;
```

## 4. Demostrar alta, conflicto, edición y baja

En Swagger, selecciona cada operación del grupo **Vocabulario**. En Postman, elige el mismo método y URL. Para POST y PUT usa **Body → raw → JSON**, que establece `Content-Type: application/json`.

1. Envía `POST http://localhost:8080/api/vocabulario` con el siguiente cuerpo. Debes recibir `201`. Guarda el ID devuelto y muestra la cabecera `Location`.

   ```json
   {"espanol":"luna","turco":"ay","categoria":"Naturaleza"}
   ```

2. Repite el POST con `{"espanol":"LÚNA","turco":"ay","categoria":"Naturaleza"}`. Debes recibir `409`. Si envías `{"espanol":"","turco":"ay","categoria":"Naturaleza"}`, debes recibir `400` y el mensaje de validación del campo `espanol`.
3. Envía `PUT http://localhost:8080/api/vocabulario/{id}` con el ID del paso 1. Debes recibir `200` y ver el mismo ID en la respuesta.

   ```json
   {"espanol":"luna llena","turco":"dolunay","categoria":"Naturaleza"}
   ```

4. Abre [http://localhost:8080/api/traduccion?palabra=luna%20llena](http://localhost:8080/api/traduccion?palabra=luna%20llena) y comprueba `dolunay`. Consulta [http://localhost:8080/api/vocabulario/categoria/Naturaleza](http://localhost:8080/api/vocabulario/categoria/Naturaleza), localiza el ID de `agua` y úsalo para un `DELETE http://localhost:8080/api/vocabulario/{id}` en la base de demostración. Debes recibir `204` con cuerpo vacío. Un GET por ese mismo ID devuelve `404`.

## 5. Verificar la persistencia después de reiniciar

1. Detén Spring Boot con `Ctrl+C`. En la misma terminal, ejecuta otra vez `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'`.
2. Consulta `GET http://localhost:8080/api/vocabulario/{id}` con el ID de `luna llena`. Debes ver la edición y el mismo identificador.
3. Abre [http://localhost:8080/api/traduccion?palabra=agua](http://localhost:8080/api/traduccion?palabra=agua). Debe devolver `No disponible`. La carga inicial queda registrada, por eso la palabra eliminada sigue ausente.
4. Vuelve a consultar la tabla `traducciones` en H2. Muestra el registro actualizado y la ausencia de `agua`.

## 6. Ejecutar y explicar las pruebas

En otra terminal, desde la raíz, ejecuta el comando de evaluación.

```powershell
.\mvnw.cmd clean test
```

Muestra `BUILD SUCCESS` y el resumen de pruebas. Abre `TraduccionServiceTest` para explicar la preparación, la ejecución y la aserción de un caso con Mockito. Usa `TraduccionControllerTest` para mostrar el JSON comparado de forma estricta y `ApiTurcoEspanolApplicationTests` para mostrar los dos arranques sobre un archivo temporal.

## 7. Conectar Android

1. Arranca el backend y abre TurcoEspañol Kids en el emulador de Android Studio.
2. Comprueba que la base de Retrofit sea `http://10.0.2.2:8080/`. En una lección elige **Consultar API REST** y muestra la traducción de un ejemplo disponible, como `gato → kedi`.
3. Para presentar el catálogo remoto o el CRUD desde Android, usa los ejemplos de la guía de integración y conserva la pantalla administrativa dentro de la variante local de desarrollo. [Integración Android](INTEGRACION_ANDROID.md)

## 8. Mostrar una modificación de código

1. Abre `src/main/java/com/example/api_turco_espanol/controller/TraduccionController.java`. En el método `listar`, cambia temporalmente el texto de `@Operation(summary = "Listar el vocabulario completo")` por `"Listar el vocabulario para la demostración"`.
2. Guarda el archivo, detén el servidor y vuelve a ejecutarlo con el mismo comando. Recarga [Swagger UI](http://localhost:8080/swagger-ui/index.html) y muestra el nuevo resumen de `GET /api/vocabulario`.
3. Restaura el texto original y ejecuta las pruebas. Al terminar, detén el servidor y elimina la variable de demostración de esa sesión de PowerShell.

```powershell
Remove-Item Env:VOCABULARIO_DB_URL
```
