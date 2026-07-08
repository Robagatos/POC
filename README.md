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
mvn spring-boot:run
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

## Auditoria de construccion del proyecto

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

- Fecha: 2026-06-29 13:10
  Cambio: correccion de rutas API y manejo de errores, incluyendo pagina amigable para /error sin Whitelabel.
  Impacto: /api/prices vuelve a responder correctamente y errores en navegador muestran pagina personalizada.
  Verificacion: tests de integracion en verde (7/7) tras ajustar mappings.
