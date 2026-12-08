# Sistema de Gestion Inmobiliaria y Control Documental — parte funcional

Java 17 + JDBC (MySQL local) + carpeta local de PDFs. Sin frameworks: la unica dependencia es
`mysql-connector-j`. La interfaz es un **prototipo de consola** para probar las funciones.

## Estructura de paquetes (`com.inmobiliaria`)

| Paquete | Responsabilidad |
|---|---|
| `dominio` | Clases del diagrama de clases + reglas propias (login, expediente completo, actas vigentes...) |
| `service` | Casos de uso: `AuthService`, `PropiedadService`, `PropietarioService`, `AsociacionService`, `ExpedienteService` (+ `ExpedienteEvaluador`, `ContextoAsesor`, validaciones) |
| `dao` | **Interfaces** de acceso a datos y `Transaccion` (los servicios solo conocen esto) |
| `dao.jdbc` | Implementaciones MySQL: `ConexionJdbc` (conexion + transacciones), `*DaoJdbc` (PreparedStatement) |
| `storage` | `AlmacenamientoDocumentos` (interfaz) y `AlmacenamientoLocal` (carpeta en disco) |
| `config` | `AppConfig`: lee la configuracion (archivo, propiedades de sistema o variables de entorno) |
| `seguridad` | `PasswordHasher` (PBKDF2, solo JDK) |
| `ui` | Prototipo de consola. No tiene reglas de negocio |
| `Main` | Unico lugar donde se eligen las implementaciones concretas (raiz de composicion) |

Cambiar de MySQL a otra base, o de la carpeta local a otro almacenamiento, es escribir otra
implementacion de `dao.*` / `AlmacenamientoDocumentos` y cambiarla en `Main`; los servicios no se tocan.

## Puesta en marcha

1. **MySQL 8.0.16+**: `mysql -u root -p < sql/schema.sql` (crea la base `inmobiliaria` y las tablas).
2. **Configuracion**: copie `config/application.properties.ejemplo` a `config/application.properties`
   (junto a donde ejecutara la app) y edite:
   ```properties
   db.url=jdbc:mysql://localhost:3306/inmobiliaria?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8&connectionTimeZone=LOCAL
   db.user=root
   db.password=su_clave
   storage.root=./storage/documentos_pdf     # o una ruta absoluta, ej. D:/documentos_inmobiliaria
   storage.max-bytes=26214400                # 25 MB por PDF
   ```
   Alternativas sin archivo: `-Dinmobiliaria.config=/ruta/mi.properties` o las variables de entorno
   `INMOBILIARIA_DB_URL`, `INMOBILIARIA_DB_USER`, `INMOBILIARIA_DB_PASSWORD`, `INMOBILIARIA_STORAGE_ROOT`.
   Para migrar a otro equipo/servidor basta cambiar esos valores (las rutas guardadas en MySQL son
   **relativas** a `storage.root`, asi que se puede mover la carpeta completa).
3. **Ejecutar**: `mvn compile exec:java` (Maven descarga el driver).
   Sin Maven: descargue `mysql-connector-j-8.4.0.jar` y use
   `javac --release 17 -d out $(find src/main -name "*.java")`, copie `src/main/resources/application.properties`
   a `out/` y ejecute `java -cp out:mysql-connector-j-8.4.0.jar com.inmobiliaria.Main`
   (en Windows el separador del classpath es `;`).
4. En la pantalla inicial use **3) Registrar nuevo asesor** y luego inicie sesion.

## Prueba sin MySQL

`PruebaFuncional` (88 verificaciones) ejecuta los servicios reales, el almacenamiento real de PDFs
(carpeta temporal) y DAOs en memoria que imitan unicidad y claves foraneas:

```
mvn test-compile
java -cp target/classes:target/test-classes com.inmobiliaria.pruebas.PruebaFuncional
```

## Flujos del UML y donde estan

| UML | Implementacion |
|---|---|
| Frag Sec Login / Recuperar contrasena | `AuthService.login`, `reestablecerContrasenia` (genera clave temporal; el "correo" se imprime en consola via `NotificadorConsola`) |
| Verificar datos del asesor | `SesionAsesor.requerirAsesor()` en cada servicio + `Asesor.exigirSesion()` en el dominio |
| Registrar / Eliminar Propiedad (alt por tipo) | `PropiedadFactory.crear` + `PropiedadService.registrar/eliminar` |
| Registrar / Eliminar Propietario | `PropietarioService.nuevoPropietario/registrar/actualizar/eliminar` |
| Asociar Propietario a Propiedad | `AsociacionService.buscarEnCatalogo/asociar` |
| Cargar Expediente / Validar Expediente | `ExpedienteService.cargarDocumentoPropiedad/agregarDocumentoOpcional/cargarActa/validarExpediente` |
| Auditoria Documental (loop + alt de estados) | `documentosPorAuditar`, `cambiarEstadoDocumento`, `cambiarEstadoActa` |

## Reglas de negocio implementadas

- **Estados de documento**: `POR_PROCESAR`, `EN_PROCESO`, `PROCESADO` (UML) mas `RECHAZADO` y `VENCIDO`. Se aceptan escritos como "por procesar".
- **Documento valido** = tiene archivo + `PROCESADO` + no vencido.
- **Expediente COMPLETO** = documento de propiedad, ficha catastral e impuesto municipal validos **y** al menos un propietario asociado y todos con documentos completos (juridica: ambas actas vigentes; natural: datos de identidad completos). Los documentos opcionales no bloquean la completitud. Se recalcula y se guarda solo (`propiedad.estado_expediente`) al cargar/auditar documentos o asociar/desasociar propietarios.
- **Propiedades**: cada asesor solo ve y modifica las que gestiona. Eliminar borra primero las filas (una transaccion) y, ya confirmada, la carpeta de PDFs.
- **Propietarios**: no se eliminan con inmuebles asociados (hay que desasociarlos); el catalogo de busqueda es global. La suma de participaciones por propiedad no puede superar 100 %.
- **PDFs**: solo `.pdf`, cabecera `%PDF-` real, no vacio, tamano maximo configurable, nombre `UUID.pdf`, nunca se sobrescribe, hash SHA-256. Reemplazar un documento conserva la version anterior (`es_vigente = FALSE`). Si falla la base de datos tras copiar el archivo, el archivo se borra.
- **Transacciones**: `ConexionJdbc.ejecutar(...)` abre una transaccion (commit/rollback) compartida por todos los DAOs del hilo.

## Cambios respecto al UML (por necesidad)

- `Asesor.login()` ahora recibe `(correo, contrasena)`; `reestablecerContrasenia` devuelve la clave temporal; `Asesor.contrasena` guarda el **hash**.
- `Asesor.registrarPropietario(tipo)` solo crea el objeto vacio; se agrega a la coleccion cuando ya esta guardado (los `Set` usan el id para comparar).
- `Persona.verCatalogo()` imprime en consola los inmuebles del propietario.
- Tabla `propiedad`: nueva columna `estado_expediente`. Estados de `documento_pdf` alineados con el UML.

## Pendiente / siguientes iteraciones

- Probar los DAOs JDBC contra un MySQL real (aqui solo se comprobo que compilan y que sus nombres de tablas/columnas coinciden con `schema.sql`).
- Personas naturales: el diagrama de clases no define PDFs para ellas; hoy "documentos completos" = datos de identidad completos.
- Interfaz definitiva (el prototipo de consola es desechable), correo real para la recuperacion de contrasena, roles/permisos, bloqueo por intentos fallidos de login.

## Interfaz Grafica (Java Swing - sin dependencias adicionales)

El proyecto ahora inicia por defecto con una interfaz grafica de escritorio en `com.inmobiliaria.ui.swing`
(`VentanaPrincipal`) que conserva el 100% de las funcionalidades de los servicios:

- **Inicio de sesion, registro de asesor y recuperacion de contrasena** (`PanelLogin`).
- **Resumen general (Dashboard)** con indicadores de propiedades, expedientes completos/pendientes y accesos directos (`PanelDashboard`).
- **Gestion de propiedades** con formulario polimorfico segun tipo de inmueble (Casa, Apartamento, Oficina, Terreno, Local comercial), filtro, ficha tecnica, cambio de estado y eliminacion (`PanelPropiedades`).
- **Gestion de propietarios** naturales y juridicos, busqueda en el catalogo global, carga de actas PDF y consulta de inmuebles asociados (`PanelPropietarios`).
- **Asociacion y desasociacion** propietario-propiedad con control de porcentaje de participacion (`PanelAsociaciones`).
- **Expedientes y auditoria documental** con selector de archivos (`JFileChooser` filtrado a `.pdf`), apertura de PDFs en el visor del sistema, cambio de estatus de auditoria y validacion de requisitos faltantes (`PanelExpedientes`).

### Modos de ejecucion

1. **Interfaz grafica con MySQL (por defecto):**
   ```bash
   mvn compile exec:java
   ```
2. **Interfaz grafica en modo Demo (sin MySQL, con datos de ejemplo en memoria):**
   ```bash
   mvn test-compile
   java -cp target/classes:target/test-classes com.inmobiliaria.pruebas.PruebaVisualSinMySQL
   ```
   *(En Windows use `;` en lugar de `:` en el classpath. Usuario demo: `asesor@demo.com` / `Demo12345`).*
3. **Prototipo de consola original (opcional):**
   ```bash
   mvn compile exec:java -Dexec.args="--consola"
   ```
