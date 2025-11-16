from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import List, Optional
import uvicorn

app = FastAPI()
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

class ChatMessage(BaseModel):
    role: str
    content: str

class ChatRequest(BaseModel):
    model: Optional[str] = None
    messages: List[ChatMessage]

@app.post("/v1/chat/completions")
async def chat_completions(req: ChatRequest):
    # Very small deterministic helper to simulate an empathetic assistant
    user_last = next((m.content for m in reversed(req.messages) if m.role == "user"), "" )
    reply = (
        "I hear you. "
        + (f"You said: '{user_last}'. " if user_last else "")
        + "I'm here to help with campus safety and wellbeing. "
          "If you'd like, tell me more about what's happening, and I can suggest simple next steps."
    )
    return {
        "id": "chatcmpl-demo",
        "object": "chat.completion",
        "created": 0,
        "model": req.model or "local-demo",
        "choices": [
            {"index": 0, "message": {"role": "assistant", "content": reply}, "finish_reason": "stop"}
        ],
    }

@app.get("/")
async def root():
    return {"status": "ok", "service": "localai-demo"}

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8080)
