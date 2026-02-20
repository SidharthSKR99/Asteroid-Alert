"""
Asteroid Threat ML Model — Logistic Regression Classifier

Trains on NASA's Near-Earth Object (NEO) data to classify asteroids as
hazardous vs non-hazardous. Uses learned feature weights instead of
hand-tuned heuristics.

Features used:
  1. estimated_diameter_max_km     (size → impact energy)
  2. miss_distance_km              (proximity → collision probability)
  3. relative_velocity_kph         (speed → kinetic energy E=½mv²)
  4. absolute_magnitude_h          (brightness → inverse size proxy)
  5. is_sentry_object              (JPL Sentry watch list flag)

Target: is_potentially_hazardous (NASA's expert classification)
"""

import logging
import os
from pathlib import Path

import httpx
import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
)
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import StandardScaler

logger = logging.getLogger(__name__)

MODEL_DIR = Path(__file__).parent.parent / "models"
MODEL_PATH = MODEL_DIR / "threat_classifier.joblib"
SCALER_PATH = MODEL_DIR / "scaler.joblib"
METRICS_PATH = MODEL_DIR / "metrics.joblib"

FEATURE_COLUMNS = [
    "estimated_diameter_max_km",
    "miss_distance_km",
    "relative_velocity_kph",
    "absolute_magnitude_h",
    "is_sentry_object",
]

NASA_API_KEY = os.getenv("NASA_API_KEY", "DEMO_KEY")


def fetch_nasa_data(days: int = 7, pages: int = 10) -> pd.DataFrame:
    """
    Fetches NEO data from NASA's NeoWs API across multiple date ranges
    to build a training dataset.
    """
    all_records = []
    base_url = "https://api.nasa.gov/neo/rest/v1/feed"

    from datetime import datetime, timedelta
    end_date = datetime.now()

    for i in range(pages):
        start = end_date - timedelta(days=days)
        params = {
            "start_date": start.strftime("%Y-%m-%d"),
            "end_date": end_date.strftime("%Y-%m-%d"),
            "api_key": NASA_API_KEY,
        }

        try:
            resp = httpx.get(base_url, params=params, timeout=30.0)
            resp.raise_for_status()
            data = resp.json()

            for date_key, neos in data.get("near_earth_objects", {}).items():
                for neo in neos:
                    record = _parse_neo(neo)
                    if record:
                        all_records.append(record)
        except Exception as e:
            logger.warning(f"Failed to fetch page {i}: {e}")

        end_date = start - timedelta(days=1)

    logger.info(f"Fetched {len(all_records)} NEOs from NASA API")
    return pd.DataFrame(all_records)


def _parse_neo(neo: dict) -> dict | None:
    """Parse a single NEO JSON object into a flat record."""
    try:
        diameter = neo.get("estimated_diameter", {}).get("kilometers", {})
        close_approach = neo.get("close_approach_data", [{}])[0]
        miss = close_approach.get("miss_distance", {})
        velocity = close_approach.get("relative_velocity", {})

        return {
            "name": neo.get("name", ""),
            "estimated_diameter_max_km": float(diameter.get("estimated_diameter_max", 0)),
            "miss_distance_km": float(miss.get("kilometers", 0)),
            "relative_velocity_kph": float(velocity.get("kilometers_per_hour", 0)),
            "absolute_magnitude_h": float(neo.get("absolute_magnitude_h", 25)),
            "is_sentry_object": 1 if neo.get("is_sentry_object", False) else 0,
            "is_potentially_hazardous": 1 if neo.get("is_potentially_hazardous_asteroid", False) else 0,
        }
    except (IndexError, TypeError, ValueError) as e:
        logger.warning(f"Failed to parse NEO: {e}")
        return None


def generate_synthetic_data(n: int = 2000) -> pd.DataFrame:
    """
    Generate synthetic training data based on NASA's known distributions.
    Used as fallback when API is unavailable or for augmenting small datasets.

    Distributions are modeled from:
    - CNEOS close approach data (avg miss distance, velocity ranges)
    - JPL Small-Body Database (diameter, magnitude distributions)
    """
    np.random.seed(42)

    # Non-hazardous asteroids (85% of NEOs)
    n_safe = int(n * 0.85)
    safe = pd.DataFrame({
        "estimated_diameter_max_km": np.random.exponential(0.05, n_safe),    # Most are small
        "miss_distance_km": np.random.uniform(1_000_000, 70_000_000, n_safe), # Far away
        "relative_velocity_kph": np.random.normal(40_000, 15_000, n_safe),    # ~40K kph avg
        "absolute_magnitude_h": np.random.normal(25, 3, n_safe),              # Faint (small)
        "is_sentry_object": np.zeros(n_safe),
        "is_potentially_hazardous": np.zeros(n_safe),
    })

    # Hazardous asteroids (15% of NEOs)
    n_haz = n - n_safe
    hazardous = pd.DataFrame({
        "estimated_diameter_max_km": np.random.exponential(0.3, n_haz) + 0.14, # ≥140m (NASA threshold)
        "miss_distance_km": np.random.uniform(10_000, 7_500_000, n_haz),       # Much closer
        "relative_velocity_kph": np.random.normal(55_000, 20_000, n_haz),      # Slightly faster
        "absolute_magnitude_h": np.random.normal(20, 2, n_haz),                # Brighter (larger)
        "is_sentry_object": np.random.binomial(1, 0.05, n_haz).astype(float),
        "is_potentially_hazardous": np.ones(n_haz),
    })

    df = pd.concat([safe, hazardous], ignore_index=True)
    # Clamp values to physical reality
    df["estimated_diameter_max_km"] = df["estimated_diameter_max_km"].clip(lower=0.001)
    df["miss_distance_km"] = df["miss_distance_km"].clip(lower=100)
    df["relative_velocity_kph"] = df["relative_velocity_kph"].clip(lower=1000)
    df["absolute_magnitude_h"] = df["absolute_magnitude_h"].clip(10, 33)

    return df.sample(frac=1, random_state=42).reset_index(drop=True)


def train_model(data: pd.DataFrame | None = None) -> dict:
    """
    Train a logistic regression classifier.

    Returns metrics dict with accuracy, precision, recall, F1, confusion matrix,
    and learned feature importances.
    """
    MODEL_DIR.mkdir(parents=True, exist_ok=True)

    if data is None or len(data) < 50:
        logger.info("Insufficient NASA data. Using synthetic + any available real data.")
        synthetic = generate_synthetic_data(2000)
        if data is not None and len(data) > 0:
            data = pd.concat([data, synthetic], ignore_index=True)
            logger.info(f"Combined: {len(data)} records (real + synthetic)")
        else:
            data = synthetic
            logger.info(f"Using {len(data)} synthetic records")

    X = data[FEATURE_COLUMNS].copy()
    y = data["is_potentially_hazardous"].astype(int)

    # Train/test split (stratified to preserve class balance)
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )

    # Scale features — critical for logistic regression convergence
    scaler = StandardScaler()
    X_train_scaled = scaler.fit_transform(X_train)
    X_test_scaled = scaler.transform(X_test)

    # Train Random Forest Classifier
    model = RandomForestClassifier(
        n_estimators=100,
        random_state=42,
        class_weight="balanced",
        n_jobs=-1  # Use all CPU cores
    )
    model.fit(X_train_scaled, y_train)

    # Evaluate
    y_pred = model.predict(X_test_scaled)
    y_prob = model.predict_proba(X_test_scaled)[:, 1]

    metrics = {
        "accuracy": round(accuracy_score(y_test, y_pred), 4),
        "precision": round(precision_score(y_test, y_pred, zero_division=0), 4),
        "recall": round(recall_score(y_test, y_pred, zero_division=0), 4),
        "f1_score": round(f1_score(y_test, y_pred, zero_division=0), 4),
        "confusion_matrix": confusion_matrix(y_test, y_pred).tolist(),
        "classification_report": classification_report(y_test, y_pred, output_dict=True),
        "feature_importances": dict(zip(
            FEATURE_COLUMNS,
            [round(float(c), 4) for c in model.feature_importances_]
        )),
        "training_samples": len(X_train),
        "test_samples": len(X_test),
    }

    # Save model, scaler, and metrics
    joblib.dump(model, MODEL_PATH)
    joblib.dump(scaler, SCALER_PATH)
    joblib.dump(metrics, METRICS_PATH)

    logger.info(f"Model trained — Accuracy: {metrics['accuracy']}, F1: {metrics['f1_score']}")
    logger.info(f"Feature importances: {metrics['feature_importances']}")

    return metrics


def load_model():
    """Load trained model and scaler from disk."""
    if not MODEL_PATH.exists() or not SCALER_PATH.exists():
        return None, None, None
    model = joblib.load(MODEL_PATH)
    scaler = joblib.load(SCALER_PATH)
    metrics = joblib.load(METRICS_PATH) if METRICS_PATH.exists() else {}
    return model, scaler, metrics


def predict(features: dict) -> dict:
    """
    Predict threat risk for a single asteroid.

    Args:
        features: dict with keys matching FEATURE_COLUMNS

    Returns:
        dict with hazardous_probability, risk_score (0-100),
        risk_level, and per-feature contributions
    """
    model, scaler, _ = load_model()

    if model is None:
        raise RuntimeError("Model not trained. Call /train first.")

    # Build feature vector in correct order
    X = pd.DataFrame([{col: features.get(col, 0) for col in FEATURE_COLUMNS}])
    X_scaled = scaler.transform(X)

    # Get probability of being hazardous
    prob = model.predict_proba(X_scaled)[0]
    hazardous_prob = float(prob[1])

    # Convert probability to 0-100 risk score
    risk_score = int(min(100, max(0, round(hazardous_prob * 100))))

    # Calculate per-feature contributions using feature importances
    # Note: RF doesn't provide directional coefficients like LR. 
    # We use global importance as a proxy for local contribution magnitude.
    importances = model.feature_importances_
    
    # Normalize to 100%
    total_importance = sum(importances) or 1
    contributions = {
        FEATURE_COLUMNS[i]: round(float(importances[i] / total_importance * 100), 2)
        for i in range(len(FEATURE_COLUMNS))
    }

    # Risk level from score
    if risk_score >= 80:
        risk_level = "CRITICAL"
    elif risk_score >= 60:
        risk_level = "HIGH"
    elif risk_score >= 40:
        risk_level = "MEDIUM"
    elif risk_score >= 20:
        risk_level = "LOW"
    else:
        risk_level = "MINIMAL"

    return {
        "hazardous_probability": round(hazardous_prob, 4),
        "risk_score": risk_score,
        "risk_level": risk_level,
        "feature_contributions": contributions,
        "model_type": "RandomForestClassifier",
    }
