"""Authenticated workspace file service; intentionally no shell execution."""
import os, argparse
from pathlib import Path
from secrets import compare_digest
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel, Field
import uvicorn

TOKEN=os.environ.get("AZERYON_TOKEN","")
ROOT=Path(os.environ.get("AZERYON_WORKSPACE",str(Path.home()/"AzeryonWorkspace"))).expanduser().resolve()
app=FastAPI(title="Azeryon PC Companion",version="0.1.0")

class WriteBody(BaseModel):
 path:str=Field(min_length=1,max_length=240)
 content:str=Field(max_length=200000)

def auth(value):
 if not TOKEN: raise HTTPException(503,"Set AZERYON_TOKEN before startup.")
 if not value or not compare_digest(value,"Bearer "+TOKEN): raise HTTPException(401,"Unauthorized")

def safe_path(relative):
 p=(ROOT/relative).resolve()
 if p!=ROOT and ROOT not in p.parents: raise HTTPException(400,"Path outside workspace.")
 return p

@app.on_event("startup")
def startup(): ROOT.mkdir(parents=True,exist_ok=True)

@app.get("/health")
def health(): return {"service":"azeryon-pc-companion","status":"online"}

@app.get("/files/list")
def listing(path:str="",authorization:str|None=Header(default=None)):
 auth(authorization); folder=safe_path(path) if path else ROOT
 if not folder.exists() or not folder.is_dir(): raise HTTPException(404,"Folder not found.")
 return {"items":[{"name":p.name,"directory":p.is_dir(),"size":p.stat().st_size if p.is_file() else None} for p in sorted(folder.iterdir())]}

@app.get("/files/read")
def read(path:str,authorization:str|None=Header(default=None)):
 auth(authorization); p=safe_path(path)
 if not p.is_file(): raise HTTPException(404,"File not found.")
 if p.stat().st_size>200000: raise HTTPException(413,"File too large.")
 try: return {"path":path,"content":p.read_text(encoding="utf-8")}
 except UnicodeDecodeError: raise HTTPException(415,"Only UTF-8 text is supported.")

@app.post("/files/write")
def write(body:WriteBody,authorization:str|None=Header(default=None)):
 auth(authorization); p=safe_path(body.path); p.parent.mkdir(parents=True,exist_ok=True)
 p.write_text(body.content,encoding="utf-8")
 return {"saved":True,"path":body.path,"bytes":p.stat().st_size}

if __name__=="__main__":
 parser=argparse.ArgumentParser(); parser.add_argument("--host",default="127.0.0.1"); parser.add_argument("--port",type=int,default=8765); args=parser.parse_args()
 if args.host not in ("127.0.0.1","localhost","0.0.0.0"): raise SystemExit("Unsupported host.")
 if not TOKEN: raise SystemExit("AZERYON_TOKEN is required.")
 uvicorn.run(app,host=args.host,port=args.port)