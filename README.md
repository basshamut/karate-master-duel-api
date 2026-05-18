# Karate Master Duel API

API REST para el juego de cartas táctico **Karate Master**, basado en Karate Shotokan. Construida con Kotlin + Spring Boot 4.0 + MongoDB.

Motor de juego completo en Kotlin, sincronizado con el frontend (`engine.js`). Soporta modo multijugador online con lobby, polling de estado y acciones vía HTTP.

---

## Stack Tecnológico

| Componente | Versión | Propósito |
|---|---|---|
| **Kotlin** | 2.2.21 | Lenguaje principal |
| **Spring Boot** | 4.0.6 | Framework Web |
| **Spring Security** | 7.x (via Boot 4.0.6) | Autenticación y autorización |
| **Spring Data MongoDB** | 5.6.5 | Acceso a datos |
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
- **Docker** (opcional)

---

## Configuración

### 1. Variables de Entorno

Copia `.env.example` a `.env` y ajusta los valores:

```env
APP_NAME=karate-master-duel-api

MONGODB_URI=mongodb://localhost:27017
MONGODB_DATABASE=karate_cards_master_dev

SECURITY_USER_NAME=admin
SECURITY_USER_PASSWORD=admin123

SERVER_PORT=8080

JWT_SECRET=your-super-secret-jwt-key-change-this-in-production
JWT_EXPIRATION=86400000

LOG_LEVEL_APP=DEBUG
```

> ⚠️ El archivo `.env` está en `.gitignore`. Nunca lo commitees. Usa `.env.example` como plantilla.

### 2. MongoDB Local con Docker

```bash
docker run -d -p 27017:27017 --name mongodb mongo:latest
```

---

## Ejecución

```bash
./gradlew build         # Compilar
./gradlew bootRun       # Desarrollo (hot reload)
./gradlew test          # Tests
./gradlew clean         # Limpiar
```

La aplicación arranca en **http://localhost:8080**

### Docker

```bash
docker build -t karate-master-duel-api:latest .
docker run -d -p 8080:8080 \
  -e MONGODB_URI=mongodb://host.docker.internal:27017 \
  --name karate-api \
  karate-master-duel-api:latest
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

## Modelo de Datos (MongoDB)

### Colección `games`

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
| Tests | ❌ No escritos |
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
│   │   ├── CardRepository.kt
│   │   ├── GameRepository.kt
│   │   └── PlayerRepository.kt
│   └── service/
│       ├── CardService.kt
│       ├── GameEngine.kt                   # Motor de juego (puro, sin efectos)
│       ├── GameService.kt                  # Orquestación de partidas
│       └── PlayerService.kt
├── src/test/kotlin/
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
| No conecta a MongoDB | Verificar que MongoDB corra (`mongosh`) y que `MONGODB_URI` sea correcta |
| `.env` no se carga | Asegurar que está en la raíz del proyecto; reiniciar la app |
| JWT expirado | Obtener nuevo token via `/api/v1/auth/login` |

---

**Versión:** 0.0.1-SNAPSHOT
