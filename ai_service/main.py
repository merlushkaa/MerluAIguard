from fastapi import FastAPI, BackgroundTasks
from pydantic import BaseModel
import onnxruntime as ort
import numpy as np
import os
from trainer import train_model

app = FastAPI()

ONNX_MODEL_PATH = "models/model.onnx"
ort_session = None

def load_model():
    global ort_session
    if os.path.exists(ONNX_MODEL_PATH):
        print(f"Loading ONNX model from {ONNX_MODEL_PATH}")
        ort_session = ort.InferenceSession(ONNX_MODEL_PATH)
    else:
        print("Model not found. Please train first.")

load_model()

class PredictRequest(BaseModel):
    nick: str
    sequence: list[list[float]]

class PredictResponse(BaseModel):
    probability: float

@app.post("/predict", response_model=PredictResponse)
async def predict(request: PredictRequest):
    global ort_session
    if ort_session is None:
        return {"probability": 0.0}

    input_data = np.array([request.sequence], dtype=np.float32)
    
    ort_inputs = {ort_session.get_inputs()[0].name: input_data}
    ort_outs = ort_session.run(None, ort_inputs)
    
    probability = float(ort_outs[0][0][0])
    return {"probability": probability}

@app.post("/train")
async def trigger_train(background_tasks: BackgroundTasks):
    background_tasks.add_task(run_training_and_reload)
    return {"status": "Training started in background."}

def run_training_and_reload():
    train_model(csv_path="train_data.csv")
    load_model()

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
