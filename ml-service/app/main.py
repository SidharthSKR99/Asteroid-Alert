"""
NEOSS ML Service — FastAPI Application

Endpoints:
  POST /predict          — Score a single asteroid's threat level
  POST /train            — Train/retrain the classifier on NASA data
  GET  /model/info       — Model metrics, feature importances, training info
  GET  /health           — Health check
"""

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException, BackgroundTasks
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from app.model import fetch_nasa_data, load_model, predict, train_model

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Train model on startup if not already trained."""
    model, _, _ = load_model()
    if model is None:
        logger.info("No pre-trained model found. Training on startup...")
        try:
            nasa_data = fetch_nasa_data(days=7, pages=5)
            train_model(nasa_data)
        except Exception as e:
            logger.warning(f"NASA API unavailable, training on synthetic data: {e}")
            train_model(None)
    else:
        logger.info("Pre-trained model loaded successfully.")
    yield


app = FastAPI(
    title="NEOSS ML Service",
    description="Asteroid threat classification using scikit-learn Random Forest Classifier",
    version="1.0.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:8080", "http://backend:8080"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


# --- Request/Response Models ---

class AsteroidFeatures(BaseModel):
    """Input features for threat prediction."""
    estimated_diameter_max_km: float = Field(..., description="Max estimated diameter in km")
    miss_distance_km: float = Field(..., description="Miss distance in km")
    relative_velocity_kph: float = Field(..., description="Relative velocity in km/h")
    absolute_magnitude_h: float = Field(25.0, description="Absolute magnitude H")
    is_sentry_object: int = Field(0, description="1 if on JPL Sentry list, 0 otherwise")


class PredictionResponse(BaseModel):
    """ML prediction result with explainability."""
    hazardous_probability: float
    risk_score: int
    risk_level: str
    feature_contributions: dict
    model_type: str


class ModelInfo(BaseModel):
    """Model performance metrics and feature importances."""
    accuracy: float
    precision: float
    recall: float
    f1_score: float
    confusion_matrix: list
    feature_importances: dict
    training_samples: int
    test_samples: int


# --- Endpoints ---

@app.post("/predict", response_model=PredictionResponse)
async def predict_threat(features: AsteroidFeatures):
    """
    Predict asteroid threat level using the trained ML model.

    Returns probability of being hazardous, risk score (0-100),
    risk level, and per-feature contribution breakdown.
    """
    try:
        result = predict(features.model_dump())
        return PredictionResponse(**result)
    except RuntimeError as e:
        raise HTTPException(status_code=503, detail=str(e))


@app.post("/train")
async def train(background_tasks: BackgroundTasks):
    """
    Trigger async model training.
    """
    def training_task():
        try:
            nasa_data = fetch_nasa_data(days=7, pages=10)
            train_model(nasa_data)
        except Exception as e:
            logger.warning(f"Training failed: {e}")
            train_model(None)

    background_tasks.add_task(training_task)
    
    return {
        "status": "accepted",
        "message": "Model training started in background"
    }


@app.get("/model/info", response_model=ModelInfo)
async def model_info():
    """
    Get model performance metrics, feature importances,
    and training metadata.
    """
    _, _, metrics = load_model()
    if not metrics:
        raise HTTPException(status_code=404, detail="No trained model found. POST /train first.")
    return ModelInfo(**{k: metrics[k] for k in ModelInfo.model_fields.keys()})


@app.get("/health")
async def health():
    """Health check endpoint."""
    model, _, _ = load_model()
    return {
        "status": "healthy",
        "model_loaded": model is not None,
    }
