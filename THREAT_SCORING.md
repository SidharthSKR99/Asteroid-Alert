# 🎯 Threat Risk Scoring — Technical Explanation

## Overview

NEOSS includes an **ML-powered Threat Risk Scoring Engine** that classifies asteroid danger using a **scikit-learn Random Forest Classifier** model trained on NASA NEO data.

The system uses a **ML-first, rule-based fallback** architecture:
- **Primary**: Python ML microservice (FastAPI + scikit-learn)
- **Fallback**: Java rule-based weighted model (if ML service is down)

---

## Architecture

```mermaid
graph LR
    subgraph Java Backend
        NASA[NASA API Sync] --> TSS[ThreatScoringService]
        KC[Kafka Consumer] --> TSS
        TSS -->|ML-first| MLC[MlScoringClient]
        TSS -->|fallback| RB[Rule-Based Engine]
        MLC -->|HTTP POST /predict| ML
    end
    subgraph Python ML Service
        ML[FastAPI] --> RF[RandomForestClassifier]
        RF --> SC[StandardScaler]
        RF --> JB[(joblib model)]
    end
```

---

## The ML Model

### Algorithm: Random Forest Classifier

**Why Random Forest?**
- Binary classification (hazardous vs non-hazardous) — handles non-linear decision boundaries
- **Feature importances** — built-in importance scores show which features matter most
- Fast inference (~1ms per prediction), no GPU required
- Robust to overfitting with `class_weight='balanced'` for imbalanced data
- Works well with small datasets (NASA gives ~100 NEOs per week)
- Ensemble of 100 decision trees — more stable than a single model

### Features (5 inputs)

| Feature | Type | Why It Matters |
|---|---|---|
| `estimated_diameter_max_km` | float | Impact energy scales with mass (cubic of diameter) |
| `miss_distance_km` | float | Primary proximity indicator |
| `relative_velocity_kph` | float | Kinetic energy = ½mv² |
| `absolute_magnitude_h` | float | Brightness → inverse size proxy |
| `is_sentry_object` | binary | JPL Sentry watch list (expert signal) |

### Target Variable

`is_potentially_hazardous` — NASA's expert classification from CNEOS.

### Training Pipeline

```
NASA NeoWs API (7-day windows × 10 pages)
        ↓
    Parse NEO JSON → flat DataFrame
        ↓
    Augment with synthetic data (2000 samples, 85/15 class split)
        ↓
    StandardScaler normalization
        ↓
    Stratified 80/20 train/test split
        ↓
    RandomForestClassifier(n_estimators=100, class_weight='balanced', n_jobs=-1)
        ↓
    Evaluate: accuracy, precision, recall, F1, confusion matrix
        ↓
    Save model + scaler via joblib
```

### Synthetic Data Generation

When NASA API data is insufficient (<50 samples), the model augments with **synthetic data modeled from known distributions**:

| Parameter | Non-Hazardous (85%) | Hazardous (15%) |
|---|---|---|
| Diameter | Exponential(0.05 km) | Exponential(0.3 km) + 0.14 km baseline |
| Miss Distance | Uniform(1M–70M km) | Uniform(10K–7.5M km) |
| Velocity | Normal(40K, 15K kph) | Normal(55K, 20K kph) |
| Magnitude | Normal(25, 3) | Normal(20, 2) |

The 0.14 km baseline for hazardous asteroids comes from NASA's threshold: objects ≥140m are classified as potentially hazardous.

---

## ML-First + Fallback Strategy

```java
public ThreatScore score(Asteroid asteroid) {
    // 1. Try ML service
    Map<String, Object> mlResult = mlClient.predict(...);
    if (mlResult != null) {
        return buildFromML(mlResult);  // scikit-learn prediction
    }
    // 2. Fallback to rule-based
    return scoreRuleBased(asteroid);   // weighted heuristic
}
```

**Why this pattern?**
- ML service may be down, cold-starting, or retraining
- Rule-based fallback ensures **zero downtime** for scoring
- In production, you'd add circuit breaker (Resilience4j) for this pattern

---

## Explainable AI

Every prediction includes **feature contributions** showing what drove the score:

```json
{
  "hazardous_probability": 0.8721,
  "risk_score": 87,
  "risk_level": "CRITICAL",
  "feature_contributions": {
    "estimated_diameter_max_km": 35.2,
    "miss_distance_km": 28.7,
    "relative_velocity_kph": 18.1,
    "absolute_magnitude_h": 12.5,
    "is_sentry_object": 5.5
  },
  "model_type": "RandomForestClassifier"
}
```

Contributions are derived from the model's `feature_importances_` (mean decrease in impurity across all trees), normalized to show relative percentages. Note: these are global importances, not per-prediction explanations.

---

## API Endpoints

### Python ML Service (port 8000)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/predict` | Classify a single asteroid |
| `POST` | `/train` | Train/retrain model on NASA data |
| `GET` | `/model/info` | Accuracy, F1, feature importances |
| `GET` | `/health` | Service health + model status |

### Java Backend (port 8080)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/threat/scores` | All asteroids sorted by risk score |
| `GET` | `/api/threat/score/{id}` | Detailed score breakdown for one asteroid |

---

## Kafka Integration (3-Way Fan-Out)

```
                            ┌──────────────────────────────┐
                            │  Topic: asteroid-events      │
                            └──────┬───────────────────────┘
                                   │
                    ┌──────────────┼──────────────┐
                    │              │              │
            ┌───────▼──────┐ ┌────▼──────┐ ┌─────▼────────┐
            │ alert-       │ │ analytics-│ │ threat-      │
            │ processor    │ │ processor │ │ scorer       │
            │              │ │           │ │              │
            │ Triggers     │ │ Tracks    │ │ ML scoring   │
            │ alerts       │ │ stats     │ │ + WebSocket  │
            └──────────────┘ └───────────┘ └──────────────┘
```

---

## Running the ML Service

```bash
# Docker (recommended)
docker compose up ml-service

# Local development
cd ml-service
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000

# Swagger docs
http://localhost:8000/docs
```

---

## Interview Talking Points

> **"What AI did you use?"**
> *"I built a Python ML microservice using scikit-learn's Random Forest Classifier. It's trained on NASA's Near Earth Object dataset — I fetch historical NEO data from the NeoWs API, extract 5 features (diameter, miss distance, velocity, magnitude, sentry status), normalize them with StandardScaler, and train an ensemble of 100 decision trees with balanced class weights to handle the 85/15 hazardous/non-hazardous imbalance."*

> **"Why Random Forest?"**
> *"Three reasons: First, it handles non-linear relationships between features — asteroid danger isn't a simple linear function. Second, ensemble feature importances show analysts which factors matter most. Third, inference is ~1ms, fast enough for real-time scoring in my Kafka pipeline, and the ensemble of 100 trees is robust against overfitting on small datasets."*

> **"What if the ML service goes down?"**
> *"The Java backend uses a ML-first with rule-based fallback pattern. If the Python service is unreachable, it falls back to a local weighted scoring model. In production, I'd wrap this with a circuit breaker using Resilience4j."*

> **"How do you evaluate the model?"**
> *"I use a stratified 80/20 train/test split and track accuracy, precision, recall, and F1 score. The /model/info endpoint exposes all metrics live. I specifically use class_weight='balanced' to handle the imbalanced dataset — most NEOs are non-hazardous. Random Forest also gives me out-of-bag error estimates for free."*
