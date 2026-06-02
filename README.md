# Futura Assistant

Futura Assistant is a professional Java Swing desktop AI assistant with a modern ChatGPT-style interface, voice input/output support, local chat persistence, and **local Ollama integration** (phi3 model).

## Features

- Cyberpunk-inspired dark UI with rounded bubbles
- Sidebar chat history and session management
- Typing animation and loading spinner
- User and AI message avatars
- **Ollama local API integration** with `phi3` model for chat responses
- Voice recording support (transcription requires separate STT service)
- Local chat saving in the `chats/` folder
- AI personality selection and settings panel
- Export chat sessions as JSON
- MVC architecture with modular packages

## Requirements

- Java 17 or newer
- **Ollama** running locally on `localhost:11434`
- **phi3 model** installed: `ollama pull phi3`

## Run

### With Maven (recommended)

```bash
cd /home/rohitth-konge/Desktop/project-2
mvn compile exec:java -Dexec.mainClass=com.futuraassistant.MainApp
```

### Without Maven

```bash
cd /home/rohitth-konge/Desktop/project-2
find src/main/java -name '*.java' > sources.txt
javac -cp lib/gson-2.10.1.jar @sources.txt
java -cp lib/gson-2.10.1.jar:src/main/java com.futuraassistant.MainApp
```

## Setup

1. **Install and run Ollama:**
   ```bash
   # Install Ollama from https://ollama.ai
   # Then start the server:
   ollama serve
   ```

2. **Pull the phi3 model:**
   ```bash
   ollama pull phi3
   ```

3. **Start the Futura Assistant application** using Maven or javac (see Run section below).

## Notes

- Chats are saved under `chats/` as JSON files.
- The app connects to **Ollama at `http://localhost:11434`** — ensure the service is running before starting the app.
- Chat responses use the **phi3** model locally (no cloud API calls).
- Voice playback uses system TTS if available (`say`, `espeak`, or PowerShell Speech).
- Voice recording is preserved for future speech-to-text integration.
