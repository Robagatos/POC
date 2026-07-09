# Prueba Técnica - Precio Dinámico en Springboot

## 📋 Descripción del Proyecto

POC para prueba técnica que requiere construir una aplicación Springboot para consultar precios dinámicos de productos. El servicio debe resolver conflictos de precios usando **prioridad** y retornar el precio más relevante en un rango de fechas.

**Parámetros de entrada**: fecha de aplicación, ID del producto, ID de la cadena  
**Retorno**: ID producto, ID cadena, tarifa a aplicar, fechas de aplicación, precio final

## 🏗️ Arquitectura Hexagonal

**Stack Tecnológico:**
- Spring Boot 3.x (o 2.7+)
- H2 (base de datos en memoria, auto-inicializada)
- JUnit 5 + AssertJ (testing)
- Maven

**Estructura (Arquitectura Hexagonal - Ports & Adapters):**
```
src/
├── main/
│   ├── java/com/company/prices/
│   │   ├── application/         # Casos de uso / Servicios de aplicación
│   │   │   ├── port/            # Puertos (interfaces)
│   │   │   │   ├── in/          # Puertos de entrada (use cases)
│   │   │   │   └── out/         # Puertos de salida (repositories)
│   │   │   └── service/         # Implementación de casos de uso
│   │   ├── domain/              # Lógica de negocio (Entidades, Value Objects)
│   │   ├── infrastructure/      # Adaptadores
│   │   │   ├── persistence/     # JPA repositories, mappers
│   │   │   ├── api/             # REST controllers
│   │   │   └── config/          # Configuración Spring
│   │   └── PricesApplication.java
│   └── resources/
│       ├── application.properties
│       ├── application-h2.properties
│       └── data.sql              # Inicialización H2 automática
└── test/
    ├── java/com/company/prices/
    │   ├── application/         # Tests de casos de uso
    │   ├── infrastructure/      # Tests de integración
    │   └── domain/              # Tests de dominio
    └── resources/
        └── application-test.properties
```

## ✅ Requisitos Funcionales

### Tabla PRICES (Dominio)
```
- BRAND_ID: Foreign key de la cadena
- PRODUCT_ID: ID del producto
- START_DATE: Inicio del rango de aplicación
- END_DATE: Fin del rango de aplicación
- PRICE_LIST: Identificador de tarifa
- PRIORITY: Desambiguador (mayor valor = mayor prioridad)
- PRICE: Precio final de venta
- CURR: Moneda (ISO)
```

### Endpoint GET
```
GET /api/prices
Query Parameters:
  - date: LocalDateTime (formato ISO-8601: 2020-06-14T10:00:00)
  - productId: Long
  - brandId: Long

Response (200 OK):
{
  "productId": 35455,
  "brandId": 1,
  "priceList": 1,
  "startDate": "2020-06-14T00:00:00",
  "endDate": "2020-12-31T23:59:59",
  "price": 35.50,
  "currency": "EUR"
}

Comportamiento:
- Si NO hay precio aplicable: 404 Not Found
- Si hay múltiples precios: Resolver por PRIORITY (mayor gana)
- En caso de empate: Mayor START_DATE gana
- Devolver ÚNICO resultado
```

### Casos de Test (Integración)
Basados en TestJava2026.txt con datos del 2020-06-14 a 2020-06-16:

1. **10:00 del 14** → tarifa 1 (PRIORITY 0), precio 35.50
2. **16:00 del 14** → tarifa 2 (PRIORITY 1), precio 25.45
3. **21:00 del 14** → tarifa 1 (PRIORITY 0), precio 35.50
4. **10:00 del 15** → tarifa 3 (PRIORITY 1), precio 30.50
5. **21:00 del 16** → tarifa 4 (PRIORITY 1), precio 38.95

## 🛠️ Comandos de Construcción

```bash
# Compilar y crear JAR
mvn clean install

# Ejecutar aplicación
mvn spring-boot:run

# Ejecutar todos los tests
mvn test

# Tests de integración solamente
mvn test -Dtest=*IntegrationTest

# Tests específicos de controller
mvn test -Dtest=PriceControllerIntegrationTest

# Limpiar y compilar solo
mvn clean compile
```

## 📂 Estructura de Entrega

**Requerimientos:**
- ✅ Repositorio Git con `.gitignore` apropiado
- ✅ Archivo `README.md` con:
  - Descripción del proyecto
  - Requisitos previos (Java 11+, Maven)
  - Instrucciones de compilación
  - Instrucciones de ejecución
  - Cómo ejecutar tests
  - Descripción de la API
  - Decisiones arquitectónicas

## 📝 Convenciones Clave del Proyecto

### SOLID Principles
- **S**ingle Responsibility: Cada clase tiene UNA responsabilidad
- **O**pen/Closed: Abierto a extensión, cerrado a modificación
- **L**iskov: Las interfaces deben poder sustituirse
- **I**nterface Segregation: Interfaces específicas, no genéricas
- **D**ependency Inversion: Inyectar dependencias (Spring @Autowired)

### Arquitectura Hexagonal
- **Core (Dominio)**: Lógica de negocio pura, sin dependencias externas
- **Puertos (Interfaces)**: Contratos entre core y adaptadores
- **Adaptadores**: Controllers, Repositories, Configuración

### Eficiencia de Datos
```sql
-- Query optimizada esperada:
SELECT * FROM PRICES 
WHERE PRODUCT_ID = ? 
  AND BRAND_ID = ? 
  AND START_DATE <= ? 
  AND END_DATE >= ?
ORDER BY PRIORITY DESC, START_DATE DESC
LIMIT 1
```
- Usar índices en (PRODUCT_ID, BRAND_ID, START_DATE, END_DATE)
- Evitar N+1 queries
- Usar @Query nativas si es necesario para óptimo rendimiento

### Formato de Fechas
- Usar `java.time.LocalDateTime` (sin zona horaria)
- Formato entrada/salida: ISO-8601 (2020-06-14T10:00:00)
- Las fechas en BD deben ser comparables directamente

### Base de Datos H2
- Inicialización automática: `data.sql` en `src/main/resources/`
- Se reinicializa en cada ejecución (en-memoria)
- Schema: Usar `schema.sql` para crear tablas

### Response DTO
- Separar modelo JPA (Entity) del API (DTO)
- Mapear explícitamente Entity → DTO
- Ejemplo: `PriceResponse` distinct de `Price` entity

### Testing
- **Unitarios**: Tests de Domain y Service (sin BD)
- **Integración**: Tests del Controller + BD en memoria
- **Nomenclatura**: `PriceServiceTest`, `PriceControllerIntegrationTest`
- Tests deben pasar los 5 casos específicos del requisito

### Control de Versiones
```
.gitignore debe incluir:
- target/
- .idea/
- *.iml
- .DS_Store
- application-*.properties (si contiene secrets)
```

### Configuración
- `application.properties`: Configuración por defecto
- `application-h2.properties`: Específica H2 (URL, usuario, contraseña)
- `application-test.properties`: Configuración tests

## 🎯 Criterios de Éxito (Evaluación)

- ✅ **Arquitectura Hexagonal**: Core limpio, puertos definidos, adaptadores aislables
- ✅ **Endpoint GET**: Parámetros query bien definidos, respuesta con único resultado
- ✅ **Inicialización H2**: Data cargada automáticamente al arrancar
- ✅ **5 Tests de Integración**: Todos pasando con datos correctos
- ✅ **SOLID Principles**: Código extensible y mantenible
- ✅ **Eficiencia**: Queries optimizadas, sin N+1
- ✅ **Claridad de Código**: Nombres descriptivos, métodos pequeños
- ✅ **README.md**: Instrucciones de construcción, uso, y arquitectura
- ✅ **Control de Versiones**: .gitignore correcto, commits limpios
- ✅ **Configuración**: Properties bien organizadas
- ✅ **Testing**: Coverage adecuado, tests claros y sin datos hardcoded
- ✅ **Manejo Excepciones**: 404 cuando no hay precio, validaciones de entrada

### Criticas de cliente a mejorar:
Criterios de enunciado & info cliente:
- Eficiencia de la extracción de datos
- Claridad de código

Eficiencia:
- Se detecta que la solución de extracción y/o persistencia de datos podría ser más eficiente para mayor escalabilidad
- Se detecta que las estructuras de datos utilizadas podrían ser más eficientes
- Se detecta que se añade complejidad algorítmica extra a la solución

Testing:
- Se han detectado errores en el testing, podrían ser por clases vacías, validación de resultados, cobertura
- Se han detectado puntos de mejora en las pruebas unitarias

Cláridad código:
- Se detecta que no se cumplen los estándares para una buena claridad de código

Control versiones:
- Se detecta que no se han utilizado los estándares en el trabajo de control de versiones

Configuración:
- Se detecta que el fichero de configuración no está optimizado o no está correctamente configurado

## 📚 Archivos Referencia

- [TestJava2026.txt](TestJava2026.txt) - Descripción completa de requisitos y casos de test
- `criterios evaluación prueba técnica.pdf` - Criterios de evaluación

## 📚 Auditoria en fichero Readme.md

- Generacion de un fichero Readme.md donde se guardará registro del proceso de creacion del proyecto.

---

*Last updated: 2026-06-29*
*Énfasis: Arquitectura Hexagonal, SOLID, Eficiencia, Testing de Integración, Claridad, Control de Versiones*
