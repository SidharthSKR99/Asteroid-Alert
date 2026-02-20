# 🐛 Error Log — NEOSS Project

This file tracks every error encountered during development and how it was resolved.

---

## Error #1 — Hibernate Schema Validation: Missing Columns

**Date:** 2026-02-12  
**Severity:** 🔴 Application won't start  

### Error Message
```
Schema-validation: missing column [risk_level] in table [asteroids]
```

### Full Stack Trace (Key Lines)
```
org.hibernate.tool.schema.spi.SchemaManagementException: 
  Schema-validation: missing column [risk_level] in table [asteroids]

org.springframework.beans.factory.BeanCreationException: 
  Error creating bean with name 'entityManagerFactory'
  [PersistenceUnit: default] Unable to build Hibernate SessionFactory
```

### Root Cause

Hibernate is configured with `ddl-auto: validate` in `application.yml`:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate  # ← checks DB schema matches JPA entities exactly
```

We added two new fields to `Asteroid.java`:
```java
@Column(name = "risk_score")
private Integer riskScore;

@Column(name = "risk_level")
private String riskLevel;
```

And updated `init.sql` to include these columns. **However**, `init.sql` only runs when the database is first created (inside Docker's `docker-entrypoint-initdb.d`). Since the database already existed, the columns were never added to the live schema.

When Hibernate starts with `validate` mode, it compares the JPA entity fields against the actual database columns. It found `risk_level` and `risk_score` in the entity but **not in the database** → crash.

### Solution

Run `ALTER TABLE` to add the missing columns to the existing database:

```sql
ALTER TABLE asteroids ADD COLUMN IF NOT EXISTS risk_score INTEGER DEFAULT 0;
ALTER TABLE asteroids ADD COLUMN IF NOT EXISTS risk_level VARCHAR(20) DEFAULT 'MINIMAL';
```

**Alternative fix** (destructive — resets all data):
```bash
docker compose down -v   # removes volumes, destroying the database
docker compose up -d     # recreates DB from init.sql with new columns
```

### Prevention

When adding new columns to JPA entities:
1. Always add the column to `init.sql` (for fresh installs)
2. **Also** run `ALTER TABLE` on existing databases
3. In production, use a migration tool like **Flyway** or **Liquibase** instead of raw `init.sql`

---

## Error #2 — Cursor Lag Across All Pages

**Date:** 2026-02-12  
**Severity:** 🟡 Performance degradation

### Symptom
Mouse cursor movement caused visible lag and stutter across all pages, especially on the dashboard.

### Root Cause
`App.jsx` rendered a **persistent Three.js Canvas** with a `ShootingStarCursor` component + `EffectComposer` (Bloom + ChromaticAberration) on every single frame, across ALL routes:

```jsx
// This ran 60 FPS across the entire app
<Canvas>
    <ShootingStarCursor />
    <EffectComposer>
        <Bloom />
        <ChromaticAberration />
    </EffectComposer>
</Canvas>
```

A full WebGL render pipeline running continuously just for a cursor effect = massive GPU overhead.

### Solution
Replaced with a lightweight **CSS CursorGlow** component — a 16x16px div with `radial-gradient` and `box-shadow`, positioned via `mousemove` listener. Zero GPU usage, same visual effect.

---

## Error #3 — ThreatPanel Card Overlap

**Date:** 2026-02-12  
**Severity:** 🟡 UI layout broken

### Symptom
On the Threat Scores page (`/dashboard/threats`), asteroid cards overlapped each other — risk bars covered text, stats bled into adjacent cards.

### Root Cause
The original layout used a 4-column grid (`grid-cols-4`) for stats within each card. On smaller viewports, Tailwind grid columns compressed, causing text to wrap and overlap with adjacent elements.

### Solution
Replaced the 4-column grid with a single-line flex layout using compact inline stats:
```jsx
<div className="flex gap-4 text-[9px] text-gray-500">
    <span>⌀ 0.370 km</span>
    <span>↔ 31,000 km</span>
    <span>📅 2026-02-14</span>
</div>
```

Each card now has exactly 3 clean rows: name+badge, score bar+number, compact stats.


---

## Error #4 — NasaApiService Fire-and-Forget WebClient
**Date**: 2026-02-15
**Severity**: 🔴 Critical
**Symptom**: If NASA API fails (403/500), errors are swallowed. Zero asteroids processed with no error logs.
**Root Cause**: `.subscribe()` is used without error handling.
**Solution**: Use `.block()` with timeout or `.doOnError()` with retry logic.

## Error #5 — Duplicate Threat Scoring
**Date**: 2026-02-15
**Severity**: 🔴 Critical / Race Condition
**Symptom**: Double ML load and potential data overwrite.
**Root Cause**: Scoring happens in `NasaApiService` AND `ThreatScoringConsumer`.
**Solution**: Remove scoring from `NasaApiService`. Rely on Kafka consumer.

## Error #6 — Hardcoded JWT Secret
**Date**: 2026-02-15
**Severity**: 🟡 Security Risk
**Symptom**: Weak/exposed specific secret key.
**Root Cause**: Hardcoded string in `application.yml`.
**Solution**: Use environment variable `${JWT_SECRET}`.

## Error #7 — RLS Policies Not Enforced
**Date**: 2026-02-15
**Severity**: 🟡 Security Risk
**Symptom**: Row-Level Security policies exist but `current_setting` is never set.
**Root Cause**: Hibernate connection doesn't set the session variable.
**Solution**: Remove policies (handled by App) or implement `ConnectionCustomizer`.

## Error #8 — ML Service CORS Allows All
**Date**: 2026-02-15
**Severity**: 🟡 Security Risk
**Symptom**: API accessible from any origin.
**Root Cause**: `allow_origins=["*"]`.
**Solution**: Restrict to backend URL.

## Error #9 — MlScoringClient Blocking
**Date**: 2026-02-15
**Severity**: 🟠 Performance
**Symptom**: Blocking threads in potential async flows.
**Root Cause**: `.block()` used in `WebClient`.
**Solution**: Ensure usage is safe or switch to `RestTemplate`/Async.

## Error #10 — No DB Migration Tool
**Date**: 2026-02-15
**Severity**: 🟠 Operational
**Symptom**: Manual Schema updates required.
**Root Cause**: Relying on `init.sql` and `ddl-auto`.
**Solution**: (Long term) Flyway/Liquibase.

## Error #11 — NASA API Key Default
**Date**: 2026-02-15
**Severity**: 🟠 Reliability
**Symptom**: Rate limiting on DEMO_KEY.
**Root Cause**: Default fallbacks.
**Solution**: Add logging/warning for DEMO_KEY usage.

## Error #12 — ThreatController ClassCastException
**Date**: 2026-02-15
**Severity**: 🟠 Stability
**Symptom**: Potential crash on sorting.
**Root Cause**: Unsafe casting of Map values.
**Solution**: Use DTOs.

## Error #13 — AsteroidController No Error Handling
**Date**: 2026-02-15
**Severity**: 🟠 Stability
**Symptom**: 500 error on 404.
**Root Cause**: Missing `.orElseThrow`.
**Solution**: Add proper exception handling.

## Error #14 — Frontend Hardcoded BaseURL
**Date**: 2026-02-15
**Severity**: 🔵 Config
**Symptom**: Fails in Docker/Production.
**Root Cause**: Hardcoded localhost.
**Solution**: Use `import.meta.env`.

## Error #15 — AuthContext useEffect Warning
**Date**: 2026-02-15
**Severity**: 🔵 Code Quality
**Symptom**: Linter warning, potential loop.
**Root Cause**: Missing dependency.
**Solution**: Use `useCallback`.

## Error #16 — WebSocket Unused in ThreatPanel
**Date**: 2026-02-15
**Severity**: 🔵 Feature Gap
**Symptom**: No real-time updates on Threat page.
**Root Cause**: Missing subscription.
**Solution**: Add WebSocket listener.

## Error #17 — Frontend Lint Error
**Date**: 2026-02-15
**Severity**: 🔵 Code Quality
**Symptom**: Lint check failure.
**Root Cause**: `ThreatPanel.jsx` lint issue.
**Solution**: Fix lint verification.
