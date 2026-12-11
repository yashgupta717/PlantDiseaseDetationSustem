import io
import json

import numpy as np
import tensorflow as tf
from fastapi import FastAPI, File, HTTPException, UploadFile
from PIL import Image, ImageOps

MODEL_FILE = "m3_seed1.keras"
CLASSES_FILE = "classes.json"

# Cutoffs from the validation photos (mean of 3 seeds): ~10% and ~20% wrong answers
HIGH = 0.89   # at or above: confident
LOW = 0.65    # between LOW and HIGH: show answer but say "not sure"; below LOW: unknown

# The model was saved with a newer Keras that writes "quantization_config" for Dense layers.
# This Keras does not know that setting, so we drop it before the layer is built.
_orig_dense_init = tf.keras.layers.Dense.__init__


def _dense_init(self, *args, **kwargs):
    kwargs.pop("quantization_config", None)
    _orig_dense_init(self, *args, **kwargs)


tf.keras.layers.Dense.__init__ = _dense_init

model = tf.keras.models.load_model(MODEL_FILE, compile=False)
classes = json.load(open(CLASSES_FILE))
assert model.output_shape[-1] == len(classes), "classes.json does not match the model"

app = FastAPI(title="PlantCare M3")


def prepare(data: bytes) -> np.ndarray:
    # same steps as the training data: EXIF fix, RGB, 256x256, then 224x224
    im = Image.open(io.BytesIO(data))
    im = ImageOps.exif_transpose(im).convert("RGB").resize((256, 256), Image.BILINEAR)
    x = np.array(im, dtype=np.float32)[None]
    return tf.image.resize(x, (224, 224)).numpy()  # EfficientNet expects 0..255, no extra scaling


@app.get("/health")
def health():
    return {"status": "ok", "classes": len(classes)}


@app.post("/predict")
async def predict(file: UploadFile = File(...)):
    data = await file.read()
    try:
        x = prepare(data)
    except Exception:
        raise HTTPException(status_code=400, detail="Image could not be read")

    p = model.predict(x, verbose=0)[0]
    order = np.argsort(-p)[:3]
    top3 = [{"label": classes[i], "confidence": round(float(p[i]), 4)} for i in order]
    conf = float(p[order[0]])

    if conf >= HIGH:
        status, message = "confident", "Model is fairly confident."
    elif conf >= LOW:
        status, message = "unsure", "Not sure. Retake the photo or ask an expert."
    else:
        status, message = "unknown", "Cannot tell. Retake the photo."

    return {
        "status": status,
        "message": message,
        "prediction": top3[0]["label"] if status != "unknown" else None,
        "confidence": round(conf, 4),
        "top3": top3,
        "disclaimer": "Only a help tool. The final decision is the expert's.",
    }