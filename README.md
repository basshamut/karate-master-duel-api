# Karate Master Duel API

API REST para el juego de cartas táctico **Karate Master**, basado en Karate Shotokan. Construida con Kotlin + Spring Boot 4.0 + PostgreSQL (documentos JSONB).

Motor de juego completo en Kotlin, sincronizado con el frontend (`engine.js`). Soporta modo multijugador online con lobby, polling de estado y acciones vía HTTP.

---

## Stack Tecnológico

| Componente | Versión | Propósito |
|---|---|---|
| **Kotlin** | 2.2.21 | Lenguaje principal |
| **Spring Boot** | 4.0.6 | Framework Web |
| **Spring Security** | 7.x (via Boot 4.0.6) | Autenticación y autorización |
| **Spring JDBC** | — | Acceso a datos JSONB |
| **PostgreSQL** | 17 | Base de datos documental JSONB |
| **Flyway** | — | Versionado del esquema SQL |
| **JJWT** | 0.12.6 | Tokens JWT |
| **SpringDoc OpenAPI** | 2.8.6 | Documentación Swagger |
| **Dotenv Java** | 3.0.2 | Variables de entorno |
| **JUnit 5** | — | Testing |
| **MockK** | 1.13.17 | Mocking en Kotlin |
| **Testcontainers** | 1.21.1 | Contenedores para tests |
| **Gradle** | 9.4.1 | Build |
| **Java** | 21 | JDK target |

---

## Requisitos Previos

- **Java 21** o superior
- **Gradle 9.4** (incluido como `gradlew`)
- **Docker** y **Docker Compose** para el PostgreSQL local y los tests
- **PostgreSQL 17** (incluido en `docker-compose.yml` en la raíz)

---

## Configuración

### 1. Variables de Entorno

Copia `.env.example` a `.env` y ajusta los valores:

```env
APP_NAME=karate-master-duel-api

DB_URL=jdbc:postgresql://localhost:5432/karate_cards_master_dev
DB_USER=karate
DB_PASSWORD=karate

SERVER_PORT=8080

JWT_SECRET=your-super-secret-jwt-key-change-this-in-production-1234567890
JWT_EXPIRATION=86400000

LOG_LEVEL_APP=DEBUG

# Opcional: si se omite, Swagger usa el origen actual de la API
# OPENAPI_SERVER_URL=https://api-karate-master-dev.webtechnologysoftware.net
```

> ⚠️ El archivo `.env` está en `.gitignore`. Nunca lo commitees. Usa `.env.example` como plantilla.
>
> `MONGODB_URI` y `MONGODB_DATABASE` ya no los usa la API en runtime; solo los lee el script de migración desde el `.env` que se le indique.

### 2. PostgreSQL Local con Docker Compose

Desde la raíz del proyecto:

```bash
docker compose up -d postgres
docker compose ps
docker compose exec postgres pg_isready -U karate -d karate_cards_master_dev
```

Para detenerlo:

```bash
docker compose down
```

El esquema lo gestiona Flyway con las migraciones SQL de `src/main/resources/db/migration/`. Al arrancar la aplicación se aplican automáticamente y se registran en `flyway_schema_history`.

---

## Ejecución

```bash
./gradlew build         # Compilar
./gradlew bootRun       # Desarrollo (hot reload)
./gradlew test          # Tests (incluye Testcontainers PostgreSQL)
./gradlew clean         # Limpiar
```

La aplicación arranca en **http://localhost:8080**

### Docker

```bash
docker build -t karate-master-duel-api:latest .
docker run -d -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/karate_cards_master_dev \
  -e DB_USER=karate \
  -e DB_PASSWORD=karate \
  --name karate-api \
  karate-master-duel-api:latest
```

---

## Migración MongoDB → PostgreSQL

El script `scripts/migrate_mongo_to_postgres.py` importa las colecciones `cards`, `players` y `games` desde MongoDB a las tablas JSONB de PostgreSQL. Lee `MONGODB_URI` y `MONGODB_DATABASE` del archivo `.env` indicado por `--env-file` (por defecto el `.env` de la raíz del proyecto) y `DB_URL`, `DB_USER` y `DB_PASSWORD` para PostgreSQL. Las variables de entorno del proceso tienen prioridad sobre el archivo.

Flujo local recomendado:

```bash
# 1. Levantar PostgreSQL local (desde la raíz)
docker compose up -d postgres

# 2. Aplicar el esquema con Flyway sin ejecutar el seed de cartas todavía
cd karate-master-duel-api
SEED_DATA_ENABLED=false ./gradlew bootRun
# Esperar a que arranque y detener con Ctrl+C

# 3. Preparar el entorno Python del script
python3 -m venv .venv
source .venv/bin/activate
pip install -r scripts/requirements.txt

# 4. Validar sin escribir en PostgreSQL
python scripts/migrate_mongo_to_postgres.py --env-file ../.env --dry-run

# 5. Ejecutar la migración y reconciliación
python scripts/migrate_mongo_to_postgres.py --env-file ../.env

# 6. Arrancar la API normalmente
./gradlew bootRun
```

Si tus variables de MongoDB están en `karate-master-duel-api/.env`, usa `--env-file .env` en lugar de `--env-file ../.env`.

El script:

- Conserva los `_id` de MongoDB como `id` (los `ObjectId` se convierten a texto hexadecimal).
- Elimina `_class` y convierte fechas BSON a ISO-8601.
- Conserva los objetos anidados de jugadores y partidas.
- Valida todos los documentos antes de escribir y ejecuta la inserción en una transacción.
- Es idempotente: una segunda ejecución no duplica filas.
- Compara los conteos de origen y destino y termina con error si no coinciden.

Respaldo y rollback: antes de migrar, genera un respaldo con `mongodump` usando `MONGODB_URI` y `MONGODB_DATABASE`; conserva la imagen anterior de la API y el respaldo hasta validar los smoke tests. Ante un fallo, vuelve a desplegar la imagen anterior y restaura MongoDB si es necesario.

---

## Documentación Swagger

| Recurso | URL |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |

Swagger usa por defecto el origen desde el que se abre la documentación, por lo que funciona tanto en local como en producción. Si necesitas fijar una URL pública concreta, define `OPENAPI_SERVER_URL` en el entorno.

Los endpoints de cartas, jugadores y partidas requieren un JWT válido (`Authorization: Bearer <token>`); el botón **Authorize** de Swagger está disponible con el esquema `bearerAuth`.

---

## Endpoints

### Autenticación — `/api/v1/auth` (público)

```
POST /api/v1/auth/register   — Registro { username, email, password }
POST /api/v1/auth/login      — Login { username, password } → JWT
```

### Cartas — `/api/v1/cards` (requiere JWT)

```
GET    /api/v1/cards              — Todas las cartas
GET    /api/v1/cards/{id}         — Por ID
GET    /api/v1/cards/type/{type}  — Por tipo (WAZA, REI, KATA, FLUIDEZ, CONTROL)
GET    /api/v1/cards/belt/{level} — Por nivel de cinturón
POST   /api/v1/cards              — Crear carta
DELETE /api/v1/cards/{id}         — Eliminar carta
```

### Juego — `/api/v1/games` (requiere JWT)

```
POST   /api/v1/games                — Crear partida { player1Id }
POST   /api/v1/games/{id}/join      — Unirse { playerId }
POST   /api/v1/games/{id}/action    — Enviar acción { playerId, action, cardId, ... }
GET    /api/v1/games/{id}           — Estado de la partida (con manos, HP, log, fase)
GET    /api/v1/games/{id}/state     — Estado formateado por jugador (oculta mano rival)
GET    /api/v1/games/available      — Partidas en espera
GET    /api/v1/games/player/{pid}   — Partidas de un jugador
```

### Jugadores — `/api/v1/players` (requiere JWT)

```
GET /api/v1/players                — Todos los jugadores
GET /api/v1/players/{id}           — Por ID
GET /api/v1/players/username/{usr} — Por username
```

### Health — `/api/v1/health` (público)

```
GET /api/v1/health    — Estado de la API
GET /actuator/health  — Health de Spring Boot Actuator
```

---

## Autenticación

1. `POST /api/v1/auth/register` o `POST /api/v1/auth/login` → obtienes un JWT
2. Inclúyelo en el header: `Authorization: Bearer <token>`
3. En Swagger UI: botón **Authorize** → `Bearer <token>`

---

## Motor de Juego (`GameEngine.kt`)

El motor de juego en Kotlin replica la misma lógica que el motor JavaScript del frontend. Es una máquina de estados pura (sin efectos secundarios) que recibe el estado actual y devuelve el nuevo estado.

### Funciones principales

| Función | Descripción |
|---|---|
| `initGame` | Inicializa partida: mazo barajado, 5 cartas a cada jugador, fase ACTION |
| `drawCard` | Rellena la mano hasta 5 cartas (recicla descartes si el mazo se agota) |
| `playBasicAttack` | Juega una carta Waza, aplica defensa, descarta la carta, daña al rival |
| `playKata` | Valida secuencia Rei+movimientos, aplica kata, defensa, daño, chequea Ippon |
| `playSpecial` | Mokuso (purifica manos) o Kuzushi (descarta Kata rival) |
| `actionDiscard` | Descarte voluntario desde fase ACTION, termina el turno |
| `discardCard` | Descarte forzado desde fase DISCARD (skip+mano llena), termina el turno |
| `skipAction` | Mantener guardia. Si mano llena, fuerza DISCARD; si no, termina el turno |
| `endTurn` | Cambia turno, resetea `revealedToOpponent`, determina fase siguiente |

### Sistema de Defensa

Al recibir un ataque, el defensor bloquea automáticamente si tiene **Esquiva** (prioridad) o **Uke** en mano:

| Carta | Reducción base |
|---|---|
| Esquiva | -2 daño |
| Uke | -1 daño |

Bonificador adicional: `+1 cada 3 katas ejecutados por el defensor`. La carta de bloqueo se descarta y un mensaje en el log indica la defensa. Los Katas de nivel **Superior** son imbloqueables.

### Fases del Turno

```
DRAW → ACTION → endTurn → (siguiente jugador) → DRAW → ...
```

- **DRAW**: roba cartas hasta tener 5. Si ya tiene 5, salta a ACTION.
- **ACTION**: ataque, kata, especial, descartar voluntariamente, o mantener guardia.
- **DISCARD**: solo forzado al hacer "Mantener guardia" con mano llena.

---

## Modelo de Datos (PostgreSQL JSONB)

Cada colección se almacena como una tabla documental (`cards`, `players`, `games`) con `id TEXT PRIMARY KEY` y `data JSONB NOT NULL`. Los índices de expresión cubren las consultas por tipo, cinturón, estado, usuario, correo, jugadores y ganador.

### Documento `games`

```kotlin
id: String
player1Id / player2Id: String
status: GameStatus       // WAITING | IN_PROGRESS | COMPLETED | CANCELLED
currentPlayerId: String?
player1Resistance / player2Resistance: Int  // HP (default 20)
winnerId: String?
victoryType: VictoryType?   // DESGASTE | IPPON
deck: List<GameCard>         // Mazo restante
player1State / player2State: PlayerState?  // Mano, descarte, katas completados
phase: GamePhase             // DRAW | ACTION | DISCARD
log: List<LogEntry>          // Historial visible (40 entradas máx)
turnNumber: Int
createdAt / updatedAt / completedAt: LocalDateTime
```

### PlayerState

```kotlin
playerId: String
name: String
hp: Int
hand / discard: List<GameCard>
completedLevels: Set<String>
completedKatas: List<String>
revealedToOpponent: Boolean
```

### LogEntry

```kotlin
message: String      // Texto visible en el registro
kind: String         // info | hit | kata | ippon | warn | special | block
```

---

## Estado Actual del Proyecto

| Componente | Estado |
|---|---|
| Modelos, repositorios, DTOs | ✅ Completos |
| CRUD de cartas | ✅ Completo |
| CRUD de jugadores | ✅ Completo |
| Auth (registro + login + JWT) | ✅ Implementado |
| Crear / unirse a partida | ✅ Implementado |
| **Motor de juego (`GameEngine.kt`)** | ✅ **Completo** |
| Defensa automática (Esquiva/Uke) | ✅ Implementada |
| Katas (Heian, Sentei, Superior) | ✅ Implementados |
| Victoria por desgaste e Ippon | ✅ Implementado |
| Reciclaje de mazo | ✅ Implementado |
| Sincronizado con frontend (`engine.js`) | ✅ Ambos engines replican la misma lógica |
| Endpoint `/action` con lógica real | ✅ Implementado |
| `GameStateResponse` con datos por jugador | ✅ Implementado |
| Tests | ✅ Integración PostgreSQL con Testcontainers |
| Docker | ✅ Multi-stage, non-root |
| Swagger / OpenAPI | ✅ Configurado |

---

## Estructura del Proyecto

```
karate-master-duel-api/
├── src/main/kotlin/com/karate/api/
│   ├── KarateCardsMasterApplication.kt     # Entry point
│   ├── config/
│   │   ├── EnvironmentConfig.kt            # Carga de .env
│   │   ├── JwtConfig.kt                    # Utilidades JWT
│   │   ├── OpenApiConfig.kt                # Swagger config
│   │   └── SecurityConfig.kt               # Spring Security chain
│   ├── controller/
│   │   ├── AuthController.kt               # /api/v1/auth
│   │   ├── CardController.kt               # /api/v1/cards
│   │   ├── GameController.kt               # /api/v1/games
│   │   ├── GlobalExceptionHandler.kt       # Errores globales
│   │   ├── HealthController.kt             # /api/v1/health
│   │   └── PlayerController.kt             # /api/v1/players
│   ├── dto/DTOs.kt                         # Request/Response DTOs
│   ├── model/
│   │   ├── Card.kt                         # CardDef, GameCard, enums
│   │   ├── Game.kt                         # Game + enums (GameStatus, GamePhase, VictoryType)
│   │   ├── Player.kt                       # Player + PlayerStats
│   │   ├── PlayerState.kt                  # Estado de jugador en partida
│   │   └── LogEntry.kt                     # Entrada de log
│   ├── repository/
│   │   ├── JsonbDocumentMapper.kt          # Serialización Jackson para JSONB
│   │   ├── JsonbDocumentStore.kt           # Acceso JDBC genérico a JSONB
│   │   ├── CardRepository.kt
│   │   ├── GameRepository.kt
│   │   └── PlayerRepository.kt
│   └── service/
│       ├── CardService.kt
│       ├── GameEngine.kt                   # Motor de juego (puro, sin efectos)
│       ├── GameService.kt                  # Orquestación de partidas
│       └── PlayerService.kt
├── src/main/resources/db/migration/
│   └── V1__create_document_tables.sql      # Esquema Flyway
├── src/test/kotlin/                        # Tests de integración PostgreSQL
├── scripts/
│   ├── migrate_mongo_to_postgres.py        # Migración MongoDB → PostgreSQL
│   ├── requirements.txt
│   └── tests/
├── build.gradle.kts
├── Dockerfile
├── .env / .env.example
└── README.md
```

---

## Proyecto Relacionado

El frontend del juego está en [`karate-master-duel/`](../karate-master-duel/): React 19 + TanStack Start + TailwindCSS v4, con motor de juego sincronizado en JavaScript para modo local y conexión online con esta API.

---

## Troubleshooting

| Problema | Solución |
|---|---|
| `Port 8080 already in use` | Cambiar `SERVER_PORT` en `.env` |
| No conecta a PostgreSQL | Verificar `docker compose ps`, `DB_URL`, `DB_USER` y `DB_PASSWORD` |
| Flyway no aplica el esquema | Revisar `flyway_schema_history` y los logs de arranque |
| La migración no encuentra MongoDB | Revisar `--env-file` y que `.env` tenga `MONGODB_URI` y `MONGODB_DATABASE` |
| `.env` no se carga | Asegurar que está en `karate-master-duel-api/` o pasar `--env-file` al script; reiniciar la app |
| JWT expirado | Obtener nuevo token via `/api/v1/auth/login` |

---

**Versión:** 0.0.1-SNAPSHOT
