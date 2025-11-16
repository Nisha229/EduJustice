from fastapi import FastAPI, UploadFile, File
from fastapi.middleware.cors import CORSMiddleware
from vosk import Model, KaldiRecognizer
import wave, json, tempfile, os

app = FastAPI()
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"]
)

# Set VOSK_MODEL_DIR env or place a folder named 'model' next to this file
MODEL_DIR = os.environ.get("VOSK_MODEL_DIR", os.path.join(os.path.dirname(__file__), "model"))
_model = None

def get_model():
    global _model
    if _model is None:
        _model = Model(MODEL_DIR)
    return _model

@app.get("/health")
def health():
    return {"ok": True}

@app.post("/transcribe")
async def transcribe(file: UploadFile = File(...)):
    mdl = get_model()
    with tempfile.NamedTemporaryFile(delete=False, suffix=".wav") as tmp:
        tmp.write(await file.read())
        tmp.flush()
        with wave.open(tmp.name, "rb") as wf:
            rec = KaldiRecognizer(mdl, wf.getframerate())
            text = ""
            while True:
                data = wf.readframes(4000)
                if len(data) == 0:
                    break
                if rec.AcceptWaveform(data):
                    try:
                        text = json.loads(rec.Result()).get("text", "")
                    except Exception:
                        pass
            try:
                final = json.loads(rec.FinalResult()).get("text", "")
            except Exception:
                final = ""
    try:
        os.unlink(tmp.name)
    except Exception:
        pass
    return {"text": final or text}
