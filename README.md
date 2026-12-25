# Azeryon AI

An Android-first personal AI companion with a local-first design.

## What is included in this first implementation

- Native Android app built with Kotlin and Jetpack Compose.
- Chat with a locally hosted Ollama model (no provider API key or daily quota; inference uses your own computer resources).
- A small, opt-in PC companion service for authenticated workspace file listing, reading, and writing.
- Story narration using Android Text-to-Speech with distinct pitch/rate profiles for tagged speakers.
- GitHub Actions workflow to build a debug APK and publish it as a workflow artifact.

## Important scope and safety notes

This repository is the initial working foundation, not a claim that every future feature is already complete. It does not silently take over the computer, run arbitrary terminal commands, capture the desktop, or expose a remote shell. PC file operations are restricted to a configured workspace and require a bearer token. Start the companion manually and only on a trusted network. Do not forward its port to the public internet.

The app does not include a paid AI service or an embedded large language model. For free local inference, install Ollama on your own PC, download a model there, and point the app to the PC's Ollama address. Model downloads and inference use PC storage/RAM/CPU/GPU.

## Build the Android app

Open this repository in Android Studio (JDK 17). The GitHub Actions workflow builds the debug APK automatically on pushes and pull requests. Download the artifact named `azeryon-debug-apk` from the successful workflow run.

## Run the PC companion

Python 3.10+ is required.

```bash
cd pc-companion
python -m venv .venv
# Windows:
.venv\\Scripts\\activate
# macOS/Linux:
source .venv/bin/activate
pip install -r requirements.txt
```

Set a long random token in the environment before starting the service:

Windows PowerShell:
```powershell
$env:AZERYON_TOKEN = "use-a-long-random-secret"
$env:AZERYON_WORKSPACE = "$HOME\\AzeryonWorkspace"
python server.py --host 0.0.0.0 --port 8765
```

macOS/Linux:
```bash
export AZERYON_TOKEN="use-a-long-random-secret"
export AZERYON_WORKSPACE="$HOME/AzeryonWorkspace"
python server.py --host 0.0.0.0 --port 8765
```

The companion exposes only:
- `GET /health`
- `GET /files/list`
- `GET /files/read?path=...`
- `POST /files/write`

Every file path is resolved under the configured workspace. Keep the service on a trusted private network and stop it when not in use. Plain HTTP is intended only for trusted LAN testing; use a properly configured HTTPS reverse proxy before any remote-network use.

## Local AI connection

Run Ollama on the PC and pull a model suitable for its hardware. In the Android app, enter the PC's Ollama base URL (for example `http://192.168.1.20:11434`) and model name. The Android app and PC must be on the same trusted network unless you have configured a secure private network.

## Project layout

- `app/`: Android application.
- `pc-companion/`: restricted PC workspace service.
- `.github/workflows/android.yml`: Android debug build workflow.

## License

No license has been added yet.