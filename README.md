# Karate Cards Master API

API REST para el juego de cartas táctico **Karate Master**, basado en Karate Shotokan. Construida con Kotlin + Spring Boot 4.0 + MongoDB.

---

## Stack Tecnológico

| Componente | Versión | Propósito |
|---|---|---|
| **Kotlin** | 2.2.21 | Lenguaje principal |
| **Spring Boot** | 4.0.6 | Framework Web |
| **Spring Security** | 7.x (via Boot 4.0.6) | Autenticación y autorización |
| **Spring Data MongoDB** | 5.6.5 (driver) | Acceso a datos |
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
- **MongoDB** (local o Atlas)
- **Docker** (opcional, para contenedor de MongoDB o de la app)

---

## Configuración

### 1. Variables de Entorno

Copia `.env.example` a `.env` y ajusta los valores:

```env
APP_NAME=karate-master-duel-api

# Local: mongodb://localhost:27017
# Atlas: mongodb+srv://usuario:contraseña@cluster.mongodb.net/
MONGODB_URI=mongodb://localhost:27017
MONGODB_DATABASE=karate_cards_master_dev

SECURITY_USER_NAME=admin
SECURITY_USER_PASSWORD=admin123

SERVER_PORT=8080

JWT_SECRET=your-super-secret-jwt-key-change-this-in-production-1234567890
JWT_EXPIRATION=86400000

LOG_LEVEL_APP=DEBUG
```

### 2. MongoDB Local con Docker (alternativa)

```bash
docker run -d -p 27017:27017 --name mongodb mongo:latest
```

---

## Ejecución

```bash
# Compilar
./gradlew build

# Desarrollo (hot reload)
./gradlew bootRun

# Tests
./gradlew test

# Limpiar
./gradlew clean
```

La aplicación arranca en **http://localhost:8080**

### Docker

```bash
docker build -t karate-cards-api:latest .
docker run -d -p 8080:8080 \
  -e MONGODB_URI=mongodb://host.docker.internal:27017 \
  --name karate-api \
  karate-cards-api:latest
```

---

## Documentación Swagger

| Recurso | URL |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |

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
POST   /api/v1/games              — Crear partida { player1Id }
POST   /api/v1/games/{id}/join    — Unirse { playerId }
POST   /api/v1/games/{id}/play    — Jugar carta { playerId, cardId, targetPlayerId? }
GET    /api/v1/games/{id}         — Estado de la partida
GET    /api/v1/games/available    — Partidas en espera
GET    /api/v1/games/player/{pid} — Partidas de un jugador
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
GET /actuator/metrics — Métricas
GET /actuator/info    — Información
GET /actuator/prometheus — Métricas Prometheus
```

---

## Autenticación

1. `POST /api/v1/auth/register` o `POST /api/v1/auth/login` → obtienes un JWT
2. Inclúyelo en el header: `Authorization: Bearer <token>`
3. En Swagger UI: botón **Authorize** → `Bearer <token>`

**Nota:** Actualmente la cadena de seguridad usa HTTP Basic como fallback. El filtro JWT para validar tokens Bearer en cada request está pendiente de integrar (`JwtAuthenticationFilter` no está registrado en `SecurityConfig`).

---

## Modelo de Datos (MongoDB)

### Colección `games`

```kotlin
id: String
player1Id: String
player2Id: String?            // null hasta que se une el 2º
status: GameStatus            // WAITING | IN_PROGRESS | COMPLETED | CANCELLED
currentPlayerId: String?      // a quién le toca
player1Resistance: Int        // default 20 (en creación default 100 — por corregir)
player2Resistance: Int
winnerId: String?
victoryType: VictoryType?     // DESGASTE | IPPON
createdAt / updatedAt / completedAt: LocalDateTime
```

> ⚠️ El modelo `Game` actual solo almacena HP. El plan multijugador contempla expandirlo con `deck`, `player1State`, `player2State`, `phase`, `log` y `turnNumber`.

### Colección `cards`

```kotlin
id: String
name: String
type: CardType         // WAZA | REI | KATA | FLUIDEZ | CONTROL
description: String
value: Int
beltLevel: BeltLevel   // WHITE..BLACK
connections: List<String>
isActive: Boolean
```

### Colección `players`

```kotlin
id: String
username / email / password (hash)
resistance: Int (default 20)
currentBelt / completedKatas
stats: PlayerStats (gamesPlayed, gamesWon, ipponsScored, perfectKatas)
```

---

## Estado Actual del Proyecto

| Componente | Estado |
|---|---|
| Modelos, repositorios, DTOs | ✅ Completos |
| CRUD de cartas | ✅ Completo |
| CRUD de jugadores | ✅ Completo |
| Auth (registro + login + JWT) | ✅ Implementado |
| Filtro JWT en Security Chain | ❌ Pendiente |
| Crear / unirse a partida | ✅ Implementado |
| Motor de juego (`playCard`) | ⬜ **Stub vacío** — sin lógica de juego |
| Tests | ❌ No escritos (`src/test/` vacío) |
| Docker | ✅ Multi-stage, non-root user, health check |
| Swagger / OpenAPI | ✅ Configurado |
| Modo multijugador online | 📄 Plan definido en `karate_master_multiplayer_plan.md` |

### Próximos pasos (ver plan multijugador)

El documento [`karate_master_multiplayer_plan.md`](../karate_master_multiplayer_plan.md) detalla la implementación en 10 fases:

1. Modelos `GameCard`, `PlayerState`, `GamePhase`
2. Expandir modelo `Game` con mazo, manos, fase, log
3. Portar el motor de juego (`engine.js` → `GameEngine.kt`)
4. `GameActionRequest` + DTOs de estado
5. `GameService` con lógica real
6. Endpoints actualizados (GET con `playerId`, POST `/action`)
7. ~~Frontend: lobby~~ (corresponde al frontend)

---

## Estructura del Proyecto

```
karate-cards-master-api/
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
│   │   ├── GlobalExceptionHandler.kt       # Manejador global de errores
│   │   ├── HealthController.kt             # /api/v1/health
│   │   └── PlayerController.kt             # /api/v1/players
│   ├── dto/DTOs.kt                         # Todos los request/response
│   ├── model/
│   │   ├── Card.kt                         # Entidad carta + enums
│   │   ├── Game.kt                         # Entidad partida + enums
│   │   └── Player.kt                       # Entidad jugador + stats
│   ├── repository/
│   │   ├── CardRepository.kt
│   │   ├── GameRepository.kt
│   │   └── PlayerRepository.kt
│   └── service/
│       ├── CardService.kt
│       ├── GameService.kt                  # playCard() es stub
│       └── PlayerService.kt
├── src/test/kotlin/                        # Vacío
├── build.gradle.kts
├── Dockerfile
├── .env / .env.example
└── README.md
```

---

## Proyecto Relacionado

El frontend del juego está en [`karate-master-duel/`](../karate-master-duel/): React 19 + TanStack Start + TailwindCSS v4 con motor de juego completo en JavaScript (hot-seat). Pendiente de conectar con esta API para el modo multijugador.

---

## Troubleshooting

| Problema | Solución |
|---|---|
| `Port 8080 already in use` | Cambiar `SERVER_PORT` en `.env` |
| No conecta a MongoDB | Verificar que MongoDB corra (`mongosh`) y que `MONGODB_URI` sea correcta |
| `.env` no se carga | Asegurar que está en la raíz del proyecto; reiniciar la app |
| JWT expirado | Obtener nuevo token via `/api/v1/auth/login` |

---

**Versión:** 0.0.1-SNAPSHOT
