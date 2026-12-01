import os
import time
from typing import List, Optional
from fastapi import FastAPI, Depends, HTTPException, Header, Request, status
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, HttpUrl
import redis.asyncio as redis

app = FastAPI(title="KurdVision TV API", version="1.0.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=os.getenv("CORS_ORIGINS", "http://localhost:3000").split(","),
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

REDIS_URL = os.getenv("REDIS_URL", "redis://redis:6379/0")
ADMIN_API_KEY = os.getenv("ADMIN_API_KEY", "")


class ChannelCreate(BaseModel):
    name: str
    channel_number: int
    category: str
    stream_url: HttpUrl
    stream_type: str = "HLS"
    logo_url: Optional[str] = None
    is_featured: bool = False


class ChannelOut(BaseModel):
    id: str
    name: str
    channel_number: int
    category: str
    stream_url: str
    stream_type: str
    logo_url: str
    is_featured: bool
    health_status: str


async def rate_limit(request: Request):
    client_ip = request.client.host if request.client else "unknown"
    try:
        r = redis.from_url(REDIS_URL, decode_responses=True)
        key = f"rl:{client_ip}:{int(time.time() // 60)}"
        count = await r.incr(key)
        if count == 1:
            await r.expire(key, 60)
        await r.aclose()
        if count > 120:
            raise HTTPException(status_code=429, detail="Rate limit exceeded")
    except redis.RedisError:
        pass


def require_admin(x_admin_key: str = Header(default="")):
    if not ADMIN_API_KEY or x_admin_key != ADMIN_API_KEY:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Admin access required")


@app.get("/health")
async def health():
    return {"status": "ok", "service": "kurdvision-tv-api"}


@app.get("/api/v1/channels", response_model=List[ChannelOut], dependencies=[Depends(rate_limit)])
async def list_channels():
    # In production, query PostgreSQL `channels` table and cache in Redis.
    return []


@app.post("/api/v1/admin/channels", dependencies=[Depends(require_admin)])
async def create_channel(payload: ChannelCreate):
    return {"status": "created", "channel": payload.model_dump(mode="json")}


@app.get("/api/v1/admin/metrics", dependencies=[Depends(require_admin)])
async def admin_metrics():
    return {
        "total_channels": 144,
        "active_channels": 144,
        "online_streams": 140,
        "offline_streams": 4,
        "active_viewers": 0,
    }
