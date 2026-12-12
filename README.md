# Kata 6 — Persistencia con SQLite (Arquitectura Hexagonal)

**Enlace al vídeo explicativo (máx. 7 min)**: https://youtu.be/xX9PDm3UWU0?si=PP7fOU-jmvcICoXL

---

## 1. Objetivo de la entrega

El objetivo de esta kata es introducir **persistencia relacional real mediante SQLite** manteniendo intacto el núcleo de la aplicación bajo una **Arquitectura Hexagonal (Puertos y Adaptadores)** y principios **SOLID**.

El diseño desacopla completamente la lógica y el modelo de dominio de los detalles de infraestructura (`java.sql`, `ResultSet`, `Connection` o drivers concretos). De este modo, es posible sustituir un origen de datos en memoria o remoto por SQLite —o intercambiarlo por MySQL— sin modificar el modelo de dominio ni el código cliente.

---

## 2. Requisitos, dependencias y versión de JDK

* **Java Development Kit (JDK):** Java 21 o superior (probado con OpenJDK 25).
* **Gestor de dependencias y construcción:** Apache Maven (`pom.xml`).
* **Docker & Docker Compose (opcional):** Únicamente necesario para levantar el contenedor de MySQL en la prueba de intercambio de adaptador (`docker-compose.yaml`).

### Dependencias principales (`pom.xml`)
* `org.xerial:sqlite-jdbc:3.49.1.0` — Driver JDBC oficial para SQLite embebido.
* `com.mysql:mysql-connector-j:9.2.0` — Driver JDBC para el adaptador alternativo MySQL en Docker.
* `com.google.code.gson:gson:2.12.1` — Deserialización JSON para el adaptador remoto `RandomPersonStore`.

---

## 3. Cómo compilar y ejecutar

### Opción A: Desde consola con Maven
1. Clonar el repositorio y entrar en el directorio del proyecto:
   ```bash
   git clone [https://github.com/](https://github.com/)<tu-usuario>/kata6.git
   cd kata6

(Opcional) Levantar el contenedor MySQL para validar el intercambio de motor:
```bash
docker compose up -d
```

Compilar el proyecto desde cero:
```bash
mvn clean compile
```


Ejecutar la clase principal (software.ulpgc.kata6.Main):
```bash
mvn exec:java -Dexec.mainClass="software.ulpgc.kata6.Main"
```

### Opción B: Desde IntelliJ IDEA
Abrir la carpeta raíz del proyecto (pom.xml) como proyecto Maven, compilar con Lifecycle -> clean <-> compile

Ejecutar directamente el método main de software.ulpgc.kata6.Main (run).

La base de datos SQLite (db/sqlite/people.db) y su tabla people se generan e inicializan automáticamente mediante rutas relativas si no existen previamente.

Además, puedes entrar en http://localhost:8080 (Adminer: Sistema MySQL, Servidor mysql-db, Usuario user, Contraseña 1234, Base de datos people) para verlo en el navegador.

## 4. Estructura del proyecto y clases principales

kata6/

    ├── db/

    │   └── mysql/

    │   └── sqlite/

    │        └── people.db # Base de datos SQLite generada (ruta relativa)

    ├── docker-compose.yaml                    # Entorno reproducible para MySQL (adaptador alternativo)

    ├── pom.xml                                # Dependencias Maven (sqlite-jdbc, mysql-connector-j, gson)
    
    ├── .gitignore
    
    ├── README.md                              # Documentación de la entrega

    └── src/main/java/software/ulpgc/kata6/

    ├── architecture/                      # Núcleo de dominio y puertos (sin dependencias de java.sql)

    │   ├── Person.java                    # Record inmutable del dominio (id, name, birthday)

    │   └── PersonStore.java               # Puerto de salida (interfaz de repositorio + AutoCloseable)

    ├── infrastructure/                    # Adaptadores de persistencia y fuentes externas

    │   ├── SqlitePersonStore.java         # Adaptador principal SQLite (esquema, PreparedStatement, mapeo)

    │   ├── InMemoryPersonStore.java       # Adaptador determinista en memoria (respaldo local y comparación)

    │   ├── RandomPersonStore.java         # Adaptador remoto contra API externa (randomuser.me)

    │   └── MySqlPersonStore.java          # Adaptador relacional alternativo sobre MySQL (Docker)

    └── Main.java                          # Punto de entrada y demostración de escenarios



## Decisiones de diseño aplicadas
Inversión de Dependencias (DIP) e ISP: PersonStore define el contrato común (load, loadAll, add) en architecture sin exponer ResultSet ni excepciones acopladas al motor.

Esquema idempotente y rutas relativas: SqlitePersonStore ejecuta CREATE TABLE IF NOT EXISTS people (...) y operaciones upsert sobre rutas relativas (db/sqlite/people.db), evitando rutas absolutas locales.

Prevención de inyección SQL y gestión de recursos: Todas las consultas parametrizadas utilizan PreparedStatement con marcadores ?, y todos los recursos JDBC (Connection, Statement, ResultSet) se cierran mediante try-with-resources.

Manejo explícito de errores: Las excepciones SQLException no se silencian devolviendo listas vacías; se propagan o capturan informando claramente del fallo de conexión.

## 5. Dinámica de repetición y variaciones introducidas
   Siguiendo la metodología de repetición deliberada, la kata se ha reconstruido en múltiples iteraciones incrementales reflejadas en el historial de commits del repositorio:

Repetición base: Definición del dominio (Person), puerto PersonStore y primera implementación funcional de SqlitePersonStore con creación de tabla y lectura completa (loadAll).

Variación 1 (Consultas parametrizadas y resiliencia de origen): Incorporación de búsqueda filtrada por identificador (load(int id)) mediante PreparedStatement, e integración de InMemoryPersonStore como fuente determinista en memoria para garantizar reproducibilidad independiente de la disponibilidad de la API externa (RandomPersonStore).

Variación 2 (Intercambio de almacenamiento y control de fallos): Incorporación de MySqlPersonStore con Docker y verificación explícita de errores de conexión mediante rutas inexistentes sin alterar el código cliente.

## 6. Evidencias de verificación
   Al ejecutar Main, se validan de forma reproducible los cuatro escenarios requeridos:

Persistencia y recuperación completa en SQLite (loadAll): Carga los 5 registros de prueba desde memoria, los persiste en db/sqlite/people.db y los recupera mapeados a objetos Person.

Consulta parametrizada por clave (load(1)): Recupera exactamente el registro con id=1 (Ana Torres).

Caso de fallo controlado: Al intentar conectar contra una ruta inexistente (non_existent_folder/people.db), se captura y muestra el error de conexión de forma explícita sin detener abruptamente el flujo.

Comparación e intercambio de adaptador (SQLite vs. Memoria vs. MySQL): Reutilizando la misma interfaz PersonStore, se persisten y consultan los mismos datos tanto en memoria como en SQLite y en MySQL (docker-compose.yaml).

Ejemplo de salida verificada (exit code 0)

=== 1. PERSISTENCE AND QUERY IN SQLITE ===

Total records in SQLite: 5

Person[id=1, name=Ana Torres, birthday=1995-03-12T10:00:00Z]

Person[id=2, name=Carlos Mendoza, birthday=1988-07-24T15:30:00Z]

Person[id=3, name=Lucia Navarro, birthday=2001-11-05T08:15:00Z]

Person[id=4, name=Javier Morales, birthday=1992-01-19T18:45:00Z]

Person[id=5, name=Elena Santana, birthday=1999-09-30T12:00:00Z]


=== 2. PARAMETERIZED QUERY BY ID (id=1) ===

Found: Person[id=1, name=Ana Torres, birthday=1995-03-12T10:00:00Z]

=== 3. CONTROLLED FAILURE TEST (NON-EXISTENT PATH) ===

Connection failure caught properly -> path to '...\non_existent_folder\people.db': '...\non_existent_folder' does not exist

=== 4. ADAPTER SWAP TO MYSQL (DOCKER) ===

Total records in MySQL: 15