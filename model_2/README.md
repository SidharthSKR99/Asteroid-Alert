# 🛰️ NEOSS — Near-Earth Object Surveillance System

A SaaS platform for Space Situational Awareness (SSA) built for multi-tenant asteroid tracking, real-time alerting, and hazard analysis.

## Architecture

```mermaid
graph TB
    subgraph Frontend
        R[React 19 + Vite]
        R3F[React Three Fiber]
        TW[Tailwind CSS v4]
    end
    subgraph Backend
        SB[Spring Boot 3.2]
        SEC[Spring Security + JWT]
        JPA[Spring Data JPA]
        WS[WebSocket/STOMP]
    end
    subgraph Infrastructure
        PG[(PostgreSQL 15)]
        KF[Apache Kafka]
    end
    subgraph External
        NASA[NASA NeoWs API]
    end

    R --> SB
    R3F --> R
    SB --> PG
    SB --> KF
    SB --> NASA
    KF --> SB
    SB --> WS
    WS --> R
```

## Tech Stack

| Layer          | Technology                                     |
|----------------|------------------------------------------------|
| **Frontend**   | React 19, Vite, React Three Fiber, Tailwind v4 |
| **Backend**    | Spring Boot 3.2, Java 17                       |
| **Database**   | PostgreSQL 15 with RLS                         |
| **Messaging**  | Apache Kafka (2 topics, 2 consumer groups)     |
| **Security**   | JWT + RBAC + WebSocket auth                    |
| **API Docs**   | Swagger/OpenAPI at `/swagger-ui.html`          |
| **CI/CD**      | GitHub Actions                                 |

## Features

- 🔭 **Real-time asteroid tracking** with 3D visualization (Three.js)
- ⚠️ **Configurable alert rules** — filter by diameter, hazard status, miss distance
- 📡 **Kafka event pipeline** — NASA batch ingestion + simulated sensor feed
- 🔐 **Multi-tenant security** — JWT, RBAC, Row-Level Security, WebSocket auth
- 📊 **Live dashboard** — hazardous counts, closest approach, velocity analytics

## Getting Started

### Prerequisites

- Docker & Docker Compose
- Java 17 (for local backend dev)
- Node.js 20 (for local frontend dev)

### Quick Start (Docker)

```bash
# Start everything (PostgreSQL, Kafka, Zookeeper, Backend, Frontend)
docker compose up --build

# Access:
# Frontend:  http://localhost:3000
# Backend:   http://localhost:8080
# Swagger:   http://localhost:8080/swagger-ui.html
```

### Local Development

```bash
# 1. Start infrastructure only
docker compose up postgres kafka zookeeper -d

# 2. Start backend
cd backend
./mvnw spring-boot:run

# 3. Start frontend (separate terminal)
cd frontend
npm install
npm run dev
```

### Demo Login

| Email               | Password   |
|---------------------|------------|
| admin@asteroid.demo | admin123   |

## Running Tests

```bash
cd backend
./mvnw test
```

## API Documentation

Once the backend is running, visit:
- **Swagger UI**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON**: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

## Project Structure

```
Astroid/
├── backend/                 # Spring Boot API
│   ├── src/main/java/com/asteroid/
│   │   ├── config/          # Security, WebSocket, OpenAPI config
│   │   ├── controller/      # REST endpoints
│   │   ├── dto/             # Data Transfer Objects
│   │   ├── kafka/           # Producers, consumers, events
│   │   ├── model/           # JPA entities
│   │   ├── repository/      # Data access layer
│   │   ├── security/        # JWT filter, utilities
│   │   ├── service/         # Business logic
│   │   └── websocket/       # WebSocket messaging
│   └── src/test/            # Unit tests
├── frontend/                # React + Vite
│   ├── src/
│   │   ├── api/             # Axios client, WebSocket service
│   │   ├── components/      # Dashboard, Alerts, 3D Scene
│   │   └── pages/           # Landing, Login, Dashboard
│   ├── Dockerfile           # Multi-stage: Node build → Nginx
│   └── nginx.conf           # SPA routing + API proxy
├── docker/postgres/         # DB init script (schema + seed data)
├── docker-compose.yml       # Full stack orchestration
└── .github/workflows/       # CI pipeline
```

## License

MIT
