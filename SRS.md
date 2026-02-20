# Software Requirements Specification (SRS)
## Project: Astroid (Asteroid Collision Notification System)

---

## 1. Introduction

### 1.1 Purpose
The purpose of this document is to define the functional and non-functional requirements for the **Astroid** platform. This system is designed to provide real-time Space Situational Awareness (SSA) by monitoring Near-Earth Objects (NEOs), visualizing them in a 3D interactive environment, and alerting organizations of potential collision hazards.

### 1.2 Scope
**Astroid** is a web-based SaaS platform that:
*   Ingests orbital data from the NASA JPL Asteroids - NeoWs API.
*   Visualizes the solar system and asteroid positions in real-time using WebGL (Three.js).
*   Allows organizations to configure custom alert rules for Potentially Hazardous Asteroids (PHAs).
*   Delivers real-time alerts via WebSockets when asteroids breach safety thresholds.
*   Provides a multi-tenant environment with Role-Based Access Control (RBAC).

---

## 2. Overall Description

### 2.1 Product Perspective
The system operates as a client-server application:
*   **Frontend**: React.js application with React Three Fiber for 3D rendering.
*   **Backend**: Spring Boot REST API for data management and alert processing.
*   **Database**: PostgreSQL for persistent storage of user data, configuration, and cached asteroid telemetry.
*   **Message Broker**: Kafka/Zookeeper for handling high-throughput event streaming (alert triggers).
*   **External Dependency**: NASA JPL API for source data.

### 2.2 User Classes and Characteristics
| User Class | Description |
| :--- | :--- |
| **Admin** | Full system access. Can manage users, organization settings, and global configurations. |
| **Security Officer** | Responsible for risk assessment. Can dismiss alerts, view detailed hazards, and override risk levels. |
| **Analyst** | Operational user. Monitors the dashboard, views asteroid data, and configures specific alert rules. |
| **Observer** | Read-only access to dashboards and visualizations. |

### 2.3 Operating Environment
*   **Client**: Modern web browsers (Chrome/Firefox/Edge) with WebGL support.
*   **Server**: Containerized environment (Docker) running Java 17+, PostgreSQL 15+, and Kafka.

---

## 3. System Features (Functional Requirements)

### 3.1 3D Space Situational Awareness
*   **REQ-3.1.1**: The system shall render an interactive 3D map of the solar system.
*   **REQ-3.1.2**: The system shall visualize Earth and asteroids with relative positions based on orbital data.
*   **REQ-3.1.3**: The system shall represent asteroid size and hazard status visually (e.g., color-coding hazardous asteroids in red).
*   **REQ-3.1.4**: Users shall be able to zoom, pan, and rotate the verification camera view.

### 3.2 Hazard Detection & Alerting
*   **REQ-3.2.1**: The system shall allow users to create alert configurations based on:
    *   Minimum estimated diameter (km).
    *   Maximum miss distance (km).
    *   Hazardous status (Is PHA?).
*   **REQ-3.2.2**: The system shall automatically trigger alerts when incoming asteroid data matches active configurations.
*   **REQ-3.2.3**: Alerts shall be pushed to the frontend in real-time using WebSockets.
*   **REQ-3.2.4**: Security Officers shall be able to "dismiss" alerts with a reason code.

### 3.3 Data Ingestion & Management
*   **REQ-3.3.1**: The system shall periodically sync with the NASA JPL NeoWs API to fetch updated asteroid data.
*   **REQ-3.3.2**: The system shall store historical approach data for trend analysis.
*   **REQ-3.3.3**: The system shall normalize data units (e.g., converting lunar distances to kilometers) for consistent processing.

### 3.4 Security & Access Control
*   **REQ-3.4.1**: The system shall authenticate users via JWT (JSON Web Tokens).
*   **REQ-3.4.2**: The system shall enforce multi-tenancy, ensuring users only access data belonging to their Organization.
*   **REQ-3.4.3**: Database queries shall utilize Row-Level Security (RLS) to enforce isolation at the persistence layer.

---

## 4. External Interface Requirements

### 4.1 User Interfaces
*   **Dashboard**: A unified view showing the 3D map, active alerts list, and key metrics.
*   **Hazards View**: A tabular representation of PHAs with sorting and filtering capabilities.
*   **Login/Register**: Standard authentication forms.

### 4.2 Software Interfaces
*   **PostgreSQL**: Used for relational data storage.
*   **Kafka**: Used for decoupling data ingestion from alert processing.
*   **NASA NeoWs API**: HTTP REST interface for fetching orbital data.

---

## 5. Non-Functional Requirements

### 5.1 Performance
*   **NFR-5.1**: 3D visualization shall maintain a minimum of 30 FPS on standard business laptops.
*   **NFR-5.2**: WebSocket alerts shall be delivered within 2 seconds of event detection.

### 5.2 Security
*   **NFR-5.3**: All passwords must be hashed using BCrypt before storage.
*   **NFR-5.4**: API endpoints must be secured using Spring Security role-based checks.

### 5.3 Reliability
*   **NFR-5.5**: The system shall utilize Kafka to ensure no lost alert events during high-load periods.

---

## 6. System Models

### 6.1 Use Case Diagram

```mermaid
usecaseDiagram
    actor "Observer" as Obs
    actor "Analyst" as Ana
    actor "Security Officer" as Sec
    actor "Admin" as Adm
    actor "NASA API" as NASA

    package "Astroid System" {
        usecase "View 3D Solar System" as UC1
        usecase "View Hazards List" as UC2
        usecase "Configure Alert Rules" as UC3
        usecase "Receive Real-time Alerts" as UC4
        usecase "Dismiss Alerts" as UC5
        usecase "Manage Users & Orgs" as UC6
        usecase "Sync Orbital Data" as UC7
    }

    Obs -- UC1
    Obs -- UC2
    
    Ana -- UC1
    Ana -- UC2
    Ana -- UC3
    Ana -- UC4

    Sec -- UC1
    Sec -- UC2
    Sec -- UC3
    Sec -- UC4
    Sec -- UC5

    Adm -- UC6

    UC7 -- NASA
```

### 6.2 Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    ORGANIZATION ||--|{ USER : "has members"
    ORGANIZATION ||--|{ ASTEROID : "tracks"
    ORGANIZATION ||--|{ ALERT_CONFIG : "defines"
    ORGANIZATION ||--|{ ALERT_HISTORY : "logs"

    USER ||--|{ USER_ORGANIZATION : "belongs to"
    ROLE ||--|{ USER_ORGANIZATION : "assigned"
    ROLE ||--|{ PERMISSION : "contains"
    
    ALERT_CONFIG ||--|{ ALERT_HISTORY : "triggers"
    ASTEROID ||--|{ ALERT_HISTORY : "subject of"

    ORGANIZATION {
        UUID id PK
        string name
        string slug
    }

    USER {
        UUID id PK
        string email
        string password_hash
    }

    ASTEROID {
        UUID id PK
        string name
        decimal diameter_max_km
        decimal miss_distance_km
        boolean is_hazardous
        date close_approach_date
    }

    ALERT_CONFIG {
        UUID id PK
        decimal min_diameter_km
        decimal max_miss_distance_km
        boolean hazardous_only
    }

    ALERT_HISTORY {
        UUID id PK
        string severity
        string message
        boolean is_dismissed
    }
```
