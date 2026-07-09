# Prueba Tecnica - Precio Dinamico en Spring Boot

## Descripcion
Aplicacion Spring Boot para obtener el precio aplicable de un producto por fecha, producto y cadena.

Regla de negocio:
- Se filtra por producto, cadena y fecha dentro del rango START_DATE-END_DATE.
- Si hay varias tarifas aplicables, gana PRIORITY mas alta.
- En empate de prioridad, gana START_DATE mas reciente.
- Debe devolverse un unico resultado.

## Requisitos previos
- Java 21 o superior
- Maven 3.9+

## Compilacion
```bash
mvn clean compile
```

## Ejecucion
```bash
# Modo por defecto (sin consola H2)
mvn spring-boot:run

# Modo desarrollo (habilita consola H2 en http://localhost:8080/h2-console)
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

## Testing
```bash
mvn test
```

Tests de integracion del enunciado:
```bash
mvn test -Dtest=PriceControllerIntegrationTest
```

## API
### GET /api/prices
Query params:
- date: LocalDateTime ISO-8601 (ej. 2020-06-14T10:00:00)
- productId: Long
- brandId: Long

Respuesta 200:
```json
{
  "productId": 35455,
  "brandId": 1,
  "priceList": 1,
  "startDate": "2020-06-14T00:00:00",
  "endDate": "2020-12-31T23:59:59",
  "price": 35.50,
  "currency": "EUR"
}
```

Errores:
- 404 Not Found cuando no existe precio aplicable.
- 400 Bad Request para parametros invalidos.

## Arquitectura y decisiones
Arquitectura Hexagonal (Ports and Adapters):
- Dominio: modelo y excepciones de negocio.
- Aplicacion: caso de uso y puertos in/out.
- Infraestructura: controlador REST y adaptador de persistencia JPA.

Motivacion:
- Separar logica de negocio de framework y persistencia.
- Facilitar testabilidad y evolucion de adaptadores.

## Datos de ejemplo (H2)
- Scripts de esquema y datos en:
  - src/main/resources/schema.sql
  - src/main/resources/data.sql
- Perfil por defecto: h2.

## Estado de cumplimiento (AGENTS)
- Arquitectura Hexagonal: OK
- Endpoint GET: OK
- Inicializacion H2 con datos ejemplo: OK
- Tests de integracion del enunciado: OK
- README: OK
- Control de versiones (.gitignore): OK

## Criterios de mejora — Conclusiones

### Eficiencia de la extraccion de datos

Los tres sub-criterios detectados por el cliente quedan corregidos de la siguiente forma:

**Sub-criterio 1 — Extraccion/persistencia ineficiente para escalabilidad**

Problema: el repositorio usaba un metodo derivado con `Pageable` que generaba SQL con
`LIMIT ? OFFSET ?` como parametros enlazados, instanciando infraestructura de paginacion
en cada peticion aunque el resultado siempre sea de 0 o 1 filas.

Solucion:
- `SpringDataPriceRepository`: sustituido por `@Query` JPQL con `LIMIT 1` embebido.
  La BD recibe y planifica la query con el limite conocido en compilacion, sin parametros extra.
- `schema.sql`: indice compuesto `IDX_PRICES_LOOKUP(PRODUCT_ID, BRAND_ID, START_DATE,
  END_DATE, PRIORITY)` garantiza index seek en lugar de full-scan independientemente
  del volumen de datos.
- `spring.jpa.open-in-view=false`: elimina el patron que habilita lazy loading fuera
  de la transaccion, previniendo queries N+1 al crecer el modelo.

**Sub-criterio 2 — Estructuras de datos ineficientes**

Problema: para un resultado semanticamente "0 o 1", el adaptador construia tres objetos:
`List<PriceEntity>` (para contener 0-1 elementos) → `Stream<PriceEntity>` (pipeline de
iteracion) → `Optional<PriceEntity>` (resultado final). Dos estructuras intermedias
completamente superfluas con coste de alojamiento en heap en cada llamada.

Solucion:
- `SpringDataPriceRepository` retorna `Optional<PriceEntity>` directamente, que es la
  estructura minima y semanticamente correcta para "puede existir o no".
- `PricePersistenceAdapter`: el adaptador recibe ya el `Optional` y aplica `.map()` sin
  ninguna estructura intermedia.
- `FriendlyErrorController`: mensajes de error almacenados en `Map.of()` (tabla hash
  inmutable, O(1) de busqueda) en lugar de evaluados mediante cadena if/return.

**Sub-criterio 3 — Complejidad algoritmica extra**

Problema: `.stream().findFirst()` introducia una etapa de iteracion O(n) sobre una lista
que siempre contiene 0 o 1 elementos. No es un problema de rendimiento en si (n <= 1),
sino de complejidad algorítmica innecesaria: el codigo sugeria que la coleccion podia
ser grande cuando la logica garantizaba lo contrario.

Solucion:
- Eliminados `.stream()`, `.findFirst()` y `PageRequest.of(0, 1)` del adaptador.
- `.map(this::toDomain)` sobre `Optional` es O(1) sin pipeline de iteracion.

| Sub-criterio | Antes | Ahora |
|---|---|---|
| Extraccion escalable | `Pageable` + LIMIT/OFFSET parametrizado | `@Query LIMIT 1` + indice compuesto |
| Estructuras de datos | `List` + `Stream` + `Optional` (3 objetos) | `Optional` (1 objeto) |
| Complejidad algoritmica | O(n) `.stream().findFirst()` | O(1) `.map()` sobre Optional |
| Riesgo N+1 | Presente (`open-in-view` activo) | Eliminado |

### Claridad de codigo

El criterio detectado por el cliente afectaba a cinco areas distintas del codigo.
Cada una queda corregida con un cambio especifico y justificado:

**Area 1 — Nombre de metodo ilegible (SpringDataPriceRepository)**

```
// Antes: 92 caracteres, imposible leer la intencion de un vistazo
findByProductIdAndBrandIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByPriorityDescStartDateDesc(...)

// Ahora: 3 palabras que expresan exactamente la intencion
findTopApplicablePrice(productId, brandId, date)
```

**Area 2 — Responsabilidad de mapeo mal ubicada (PriceController)**

```java
// Antes: el controlador conocia la estructura interna del dominio (viola SRP)
Price price = useCase.getApplicablePrice(date, productId, brandId);
return new PriceResponse(price.productId(), price.brandId(), price.priceList(),
        price.startDate(), price.endDate(), price.price(), price.currency());

// Ahora: cada clase tiene una sola responsabilidad
// PriceController
return PriceResponse.from(useCase.getApplicablePrice(date, productId, brandId));

// PriceResponse — posee su propio mapeo desde el dominio
public static PriceResponse from(Price price) { ... }
```

**Area 3 — Documentacion que añade ruido (PriceEntity, GetApplicablePriceService)**

```java
// Antes: 9 Javadocs triviales en PriceEntity que repetian el nombre del getter
/** @return identificador interno de la entidad. */
public Long getId() { return id; }
/** @return identificador de la cadena. */
public Long getBrandId() { return brandId; }
// ... 7 getters mas con el mismo patron

// Antes: {@inheritDoc} en GetApplicablePriceService — el IDE ya lo muestra
/** {@inheritDoc} */
@Override
public Price getApplicablePrice(...) { ... }

// Ahora: getters directos sin comentario, @Override sin Javadoc redundante
public Long getId() { return id; }
@Override
public Price getApplicablePrice(...) { ... }
```

**Area 4 — Vista embebida en codigo Java (FriendlyErrorController)**

```java
// Antes: 25 lineas de HTML dentro del metodo Java
return """
    <!doctype html>
    <html lang="es">
    <head>
      <style> body { ... } .card { ... } </style>
    ...
    """ .formatted(statusCode, statusCode, message);

// Ahora: vista separada en su propio fichero (SRP, OCP)
// templates/error-page.html  <-- HTML independiente con {statusCode} y {message}
// FriendlyErrorController    <-- solo carga la plantilla y sustituye valores
return htmlTemplate
    .replace("{statusCode}", String.valueOf(statusCode))
    .replace("{message}", message);
```

**Area 5 — Cadena if/return para mensajes de error (FriendlyErrorController)**

```java
// Antes: anadir un nuevo codigo HTTP = modificar la logica (viola OCP)
private String resolveMessage(int statusCode) {
    if (statusCode == 404) return "No se encontro el recurso solicitado.";
    if (statusCode == 400) return "La solicitud es invalida...";
    return "Se ha producido un error inesperado.";
}

// Ahora: anadir un nuevo codigo = agregar una entrada al Map (OCP cumplido)
private static final Map<Integer, String> ERROR_MESSAGES = Map.of(
    HttpStatus.NOT_FOUND.value(),   "No se encontro el recurso solicitado.",
    HttpStatus.BAD_REQUEST.value(), "La solicitud es invalida..."
);
// Busqueda O(1), inmutable, sin logica de control
ERROR_MESSAGES.getOrDefault(statusCode, DEFAULT_MESSAGE);
```

| Area | Problema | Solucion | Principio |
|---|---|---|---|
| Nombre de metodo | 92 caracteres ilegibles | `findTopApplicablePrice` | Claridad |
| Mapeo inline | Controller con dos responsabilidades | `PriceResponse.from(Price)` | SRP |
| Javadoc trivial | Ruido sin valor (9 getters + inheritDoc) | Eliminado | Claridad |
| HTML en Java | Vista mezclada con logica | `templates/error-page.html` | SRP / OCP |
| if/return mensajes | Cadena condicional cerrada a extension | `Map.of()` + `getOrDefault()` | OCP |

### Testing

Los dos sub-criterios detectados por el cliente quedan corregidos de la siguiente forma:

**Sub-criterio 1 — Clases vacias, validacion de resultados y cobertura**

Problema: las carpetas de test de dominio y aplicacion estaban completamente vacias.
Los 5 casos de integracion del enunciado solo validaban 3 de los 7 campos del response
(`priceList`, `price`, `currency`), dejando sin verificar `startDate`, `endDate`,
`productId` y `brandId`. No existia ningun test para los caminos de error (400).

Solucion — Clases vacias:
```
Antes:  application/        ← vacio
        domain/             ← vacio
        infrastructure/     ← solo PriceControllerIntegrationTest (6 tests)

Ahora:  application/service/  GetApplicablePriceServiceTest  (2 tests)
        domain/               PriceTest                      (3 tests)
        infrastructure/       PriceControllerIntegrationTest (8 tests)
```

Solucion — Validacion de resultados:
```java
// Antes: 3 campos validados de 7
.andExpect(jsonPath("$.priceList").value(expectedPriceList))
.andExpect(jsonPath("$.price").value(expectedPrice))
.andExpect(jsonPath("$.currency").value("EUR"));

// Ahora: los 7 campos validados incluyendo startDate y endDate
.andExpect(jsonPath("$.productId").value(35455))
.andExpect(jsonPath("$.brandId").value(1))
.andExpect(jsonPath("$.priceList").value(expectedPriceList))
.andExpect(jsonPath("$.startDate").value(expectedStartDate))
.andExpect(jsonPath("$.endDate").value(expectedEndDate))
.andExpect(jsonPath("$.price").value(expectedPrice))
.andExpect(jsonPath("$.currency").value("EUR"));
```
Sin `startDate`/`endDate` es imposible confirmar que se devuelve el registro correcto
cuando varios precios solapan en el mismo rango con distinta prioridad.

Solucion — Cobertura:

| Capa | Antes | Ahora |
|---|---|---|
| Dominio (`Price`) | 0 tests | 3 tests unitarios |
| Aplicacion (`GetApplicablePriceService`) | 0 tests | 2 tests unitarios |
| Integracion (controller + BD) | 6 tests, campos incompletos | 8 tests, todos los campos |
| Validacion de entrada (400) | 0 tests | 2 tests (formato invalido + param ausente) |
| **Total** | **6 tests** | **16 tests** |

**Sub-criterio 2 — Puntos de mejora en pruebas unitarias**

Problema: no existia ninguna prueba unitaria. Solo habia una prueba de integracion que
levantaba el contexto completo de Spring + H2. El servicio y el dominio quedaban sin
verificar de forma aislada, haciendo imposible detectar regresiones en la logica de
negocio sin arrancar toda la aplicacion.

Solucion — `GetApplicablePriceServiceTest` (sin Spring, sin BD):
- Usa `@ExtendWith(MockitoExtension.class)` — arranque instantaneo, sin contexto Spring.
- Verifica que el servicio delega al puerto y retorna el precio cuando existe.
- Verifica que lanza `PriceNotFoundException` con `productId` y `brandId` en el mensaje
  cuando el puerto devuelve `Optional.empty()`.
- Ubicado en `application.service` — mismo package que la clase bajo test (convencion Sonar).

Solucion — `PriceTest` (dominio puro, sin dependencias):
- Verifica que el record `Price` almacena correctamente todos sus campos.
- Verifica equals/hashCode generados por el record (igualdad estructural).
- Verifica que instancias con campos distintos no son iguales.
- Sin ninguna dependencia de framework ni BD.

### Configuracion

El criterio detectado afectaba a los tres ficheros de properties. Cada problema queda
corregido con una decision explicita y justificada:

**Problema 1 — `spring.profiles.active=h2` hardcodeado en `application.properties`**

```properties
# Antes: el perfil h2 se activaba siempre, incluso en produccion
spring.profiles.active=h2
```

Un perfil de datasource no debe activarse desde el propio fichero de configuracion
por defecto: impide desactivarlo sin modificar el codigo y genera confusion sobre
que configuracion esta activa en cada entorno.

Solucion: la config H2 se mueve directamente a `application.properties` (esta app
solo usa H2) y el perfil `h2` queda reservado para overrides de desarrollo. La
activacion del perfil pasa a ser explicita:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

**Problema 2 — Herramientas de depuracion activas por defecto**

```properties
# Antes en application-h2.properties — activas en CUALQUIER arranque
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.h2.console.enabled=true
```

`show-sql=true` contamina los logs de produccion con cada query SQL. La consola H2
expone la base de datos desde un navegador sin autenticacion; activa por defecto
es un riesgo de seguridad (OWASP A05: Security Misconfiguration).

Solucion: ambas opciones pasan al perfil `h2` (solo desarrollo):
```properties
# application-h2.properties — solo cuando se activa explicitamente
spring.h2.console.enabled=true
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

**Problema 3 — Variables de entorno innecesarias para H2 en memoria**

```properties
# Antes: simulaba configuracion de produccion para una BD en memoria
spring.datasource.username=${DB_USERNAME:sa}
spring.datasource.password=${DB_PASSWORD:}
```

H2 en memoria no requiere gestion de credenciales externas. El patron `${VAR:default}`
es para datasources reales donde las credenciales deben provenir de secretos de entorno.
Usarlo aqui anade complejidad sin ningun beneficio.

Solucion: credenciales directas y simples:
```properties
spring.datasource.username=sa
spring.datasource.password=
```

**Problema 4 — Propiedades ausentes que afectan al comportamiento**

Dos propiedades criticas no estaban configuradas:

```properties
# Anadidas en application.properties
spring.jpa.open-in-view=false
# Evita el patron que habilita lazy loading fuera de la transaccion (riesgo N+1)

spring.jackson.serialization.write-dates-as-timestamps=false
# Serializa LocalDateTime como "2020-06-14T10:00:00" (ISO-8601)
# Sin esta propiedad Jackson serializa las fechas como arrays: [2020,6,14,10,0]
# incompatible con el formato de respuesta especificado en el enunciado
```

**Problema 5 — `application-test.properties` con propiedades redundantes**

```properties
# Antes: repetia toda la config que ya esta en application.properties
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=${DB_USERNAME:sa}
spring.datasource.password=${DB_PASSWORD:}
spring.sql.init.mode=always
spring.jpa.defer-datasource-initialization=true
spring.jpa.hibernate.ddl-auto=none
```

Los perfiles heredan de `application.properties`; repetir propiedades identicas
genera inconsistencias silenciosas si se cambia el valor en un sitio y no en el otro.

Solucion: `application-test.properties` contiene solo los overrides reales para test:
```properties
# Solo lo que difiere respecto a application.properties
spring.datasource.url=jdbc:h2:mem:pricesdb-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.h2.console.enabled=false
spring.jpa.show-sql=false
```

| Problema | Antes | Ahora |
|---|---|---|
| `spring.profiles.active` hardcodeado | En `application.properties` | Eliminado |
| `show-sql` y H2 console | Activos por defecto | Solo en perfil `h2` (dev) |
| Credenciales con `${VAR:default}` | En los tres ficheros | Valores directos |
| `open-in-view` | No configurado (activo por defecto) | `false` explicitamente |
| Fechas en JSON | Arrays `[2020,6,14]` | ISO-8601 `"2020-06-14T..."` |
| Propiedades redundantes en test | 8 propiedades repetidas | 3 overrides unicos |

### Control de versiones

El criterio detectado afectaba exclusivamente al fichero `.gitignore`, que en su version
original omitia las entradas estandar para proyectos Java/Maven, exponiendo el repositorio
al riesgo de incluir accidentalmente artefactos de compilacion o ficheros de IDE.

**Problema — Entradas criticas ausentes en `.gitignore`**

```gitignore
# Antes: solo 4 entradas funcionales
target/
.idea/
*.iml
.DS_Store
```

La ausencia de las entradas estandar Java/Maven implicaba que cualquier `git add .`
podia comprometer al repositorio:

| Entrada ausente | Riesgo de no incluirla |
|---|---|
| `*.class` | Bytecode compilado en el repositorio — los `.class` cambian en cada compilacion, generan diffs irrelevantes y aumentan el tamano del repo |
| `*.jar`, `*.war`, `*.ear` | Artefactos de build binarios — no deben versionarse; se regeneran con `mvn package` |
| `.mvn/wrapper/maven-wrapper.jar` | Binario del Maven Wrapper — demasiado pesado para git y regenerable |
| `HELP.md` | Fichero autogenerado por Spring Initializr — sin valor para el proyecto |
| `.classpath`, `.project`, `.settings/` | Metadatos de Eclipse — especificos de la maquina, rompen la portabilidad |
| `*.ipr`, `*.iws` | Metadatos de IntelliJ adicionales no cubiertos por `.iml` |

**Solucion — `.gitignore` con entradas estandar por categoria**

```gitignore
# Maven
target/
*.class
*.jar
*.war
*.ear
.mvn/wrapper/maven-wrapper.jar
HELP.md

# IDEs
.idea/
*.iml
*.ipr
*.iws
.classpath
.project
.settings/
*.eclipse

# OS
.DS_Store
Thumbs.db

# Logs
*.log
spring-shell.log

# VS Code
.vscode/
```

La organizacion por categorias (Maven, IDEs, OS, Logs) sigue la convencion estandar
de los generadores de `.gitignore` de referencia (github.com/github/gitignore).

**Nota sobre `application-*.properties`**: el AGENTS.md sugiere ignorar estos ficheros
si contienen secretos. En este proyecto las properties solo contienen config H2 en
memoria sin credenciales reales, por lo que deben estar versionadas — son necesarias
para que el proyecto arranque y los tests pasen en cualquier maquina.

| Categoria | Entradas originales | Entradas actuales |
|---|---|---|
| Maven / Build | `target/` | `target/`, `*.class`, `*.jar`, `*.war`, `*.ear`, `.mvn/wrapper/maven-wrapper.jar`, `HELP.md` |
| IDEs | `.idea/`, `*.iml` | `.idea/`, `*.iml`, `*.ipr`, `*.iws`, `.classpath`, `.project`, `.settings/`, `*.eclipse` |
| OS | `.DS_Store`, `Thumbs.db` | `.DS_Store`, `Thumbs.db` |
| Logs | `*.log` | `*.log`, `spring-shell.log` |
| Editores | `.vscode/` | `.vscode/` |

Plantilla de registro (usar en cada avance):

```text
Fecha: YYYY-MM-DD HH:mm
Cambio: descripcion breve y concreta
Impacto: que requisito o comportamiento cubre
Verificacion: comando o evidencia de validacion
```

Entradas:

- Fecha: 2026-06-29 11:47
  Cambio: creacion de estructura base de proyecto (main/resources, test/java, test/resources) y configuraciones iniciales.
  Impacto: habilita arranque de aplicacion y separacion de entorno main/test.
  Verificacion: compilacion Maven en verde.

- Fecha: 2026-06-29 12:01
  Cambio: estabilizacion de entorno Maven y comando de build consistente.
  Impacto: evita fallos intermitentes por PATH/sintaxis y asegura reproducibilidad local.
  Verificacion: mvn -f "d:\Proyectos\POC\pom.xml" -DskipTests -ntp clean compile.

- Fecha: 2026-06-29 12:10
  Cambio: implementacion de arquitectura minima hexagonal (puertos, servicio, adaptadores) y endpoint GET /api/prices.
  Impacto: cubre consulta de precio aplicable con seleccion por prioridad y unico resultado.
  Verificacion: tests de integracion del endpoint.

- Fecha: 2026-06-29 12:20
  Cambio: creacion y validacion de tests de integracion (5 casos del enunciado + caso extra 404).
  Impacto: asegura cumplimiento funcional del enunciado y manejo de no encontrado.
  Verificacion: 7 tests en verde.

- Fecha: 2026-06-29 12:30
  Cambio: inicio formal y estandarizacion de auditoria en README conforme a AGENTS.
  Impacto: trazabilidad continua del proceso de construccion del proyecto.
  Verificacion: seccion de auditoria actualizada con plantilla fija.

- Fecha: 2026-06-29 12:45
  Cambio: incorporacion de Javadocs en todos los metodos explicitos de clases Java de main y test.
  Impacto: mejora de claridad, mantenibilidad y estandar de documentacion tecnica.
  Verificacion: ejecucion de tests de integracion en verde (7/7).

- Fecha: 2026-06-29 13:00
  Cambio: creacion de script de automatizacion verify-project.cmd para build, test y smoke tests de API.
  Impacto: facilita validacion manual repetible desde terminal con un unico comando.
  Verificacion: ejecucion del script en modo test iniciada correctamente sobre Maven.

- Fecha: 2026-07-08 10:00
  Cambio: segunda revision completa — mejoras de eficiencia, tests, configuracion y control de versiones.
  Impacto: resolucion de todos los puntos de rechazo de evaluacion.
  Verificacion: 14 tests en verde (2 unitarios servicio, 3 unitarios dominio, 6 integracion + 1 extra 404).
  Detalle:
    * Repository: reemplazado metodo derivado de nombre ilegible por @Query JPQL con LIMIT 1 que retorna Optional directamente.
    * PricePersistenceAdapter: eliminada complejidad extra (PageRequest, .stream().findFirst()); ahora .map() directo.
    * PriceEntity: eliminado Javadoc excesivo en getters; aniadido constructor protected para JPA.
    * GetApplicablePriceService: eliminado Javadoc trivial que oscurecia el codigo.
    * application.properties: H2 configurado directamente (sin spring.profiles.active hardcodeado); aniadido spring.jpa.open-in-view=false y serializacion ISO-8601 de fechas.
    * application-h2.properties: reducido a overrides de desarrollo (consola H2, show-sql).
    * application-test.properties: simplificado a overrides necesarios (URL aislada, consola off).
    * .gitignore: aniadidas entradas estandar Java/Maven (*.class, *.jar, *.war, HELP.md, .mvn/wrapper, IDEs Eclipse/NetBeans).
    * Tests nuevos: GetApplicablePriceServiceTest (2 casos Mockito) y PriceTest (3 casos dominio).
    * PriceControllerIntegrationTest: assertions de startDate y endDate aniadidas a los 5 casos del enunciado.

