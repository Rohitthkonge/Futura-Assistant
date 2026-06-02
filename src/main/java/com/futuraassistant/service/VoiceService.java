package com.futuraassistant.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

/**
 * VoiceService manages microphone recording, audio transcription, and optional TTS playback.
 * Note: Audio transcription requires an external service as Ollama does not provide STT.
 */
public class VoiceService {

    private static final AudioFormat AUDIO_FORMAT = new AudioFormat(16000f, 16, 1, true, false);
    private final OllamaService ollamaService;
    private TargetDataLine targetLine;
    private Path recordedFile;
    private Thread recordingThread;

    public VoiceService(OllamaService ollamaService) {
        this.ollamaService = ollamaService;
    }

    public Path startRecording() throws LineUnavailableException, IOException {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, AUDIO_FORMAT);
        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("Microphone is unavailable on this system.");
        }

        targetLine = (TargetDataLine) AudioSystem.getLine(info);
        targetLine.open(AUDIO_FORMAT);
        targetLine.start();

        recordedFile = Files.createTempFile("futura-voice", ".wav");
        recordingThread = new Thread(() -> {
            try (AudioInputStream inputStream = new AudioInputStream(targetLine)) {
                AudioSystem.write(inputStream, AudioFileFormat.Type.WAVE, recordedFile.toFile());
            } catch (IOException ignored) {
            }
        }, "FuturaVoiceRecorder");
        recordingThread.start();
        return recordedFile;
    }

    public Path stopRecording() throws InterruptedException {
        if (targetLine != null) {
            targetLine.stop();
            targetLine.close();
        }
        if (recordingThread != null) {
            recordingThread.join(2000);
        }
        return recordedFile;
    }

    public String transcribeLastRecording() throws IOException, InterruptedException {
        if (recordedFile == null || !Files.exists(recordedFile)) {
            return "";
        }
        return ollamaService.transcribeAudio(recordedFile);
    }

    public void speak(String text) {
        try {
            String normalized = text.replace("\"", "'");
            if (System.getProperty("os.name").toLowerCase(Locale.ENGLISH).contains("mac")) {
                Runtime.getRuntime().exec(new String[]{"say", normalized});
            } else if (System.getProperty("os.name").toLowerCase(Locale.ENGLISH).contains("win")) {
                String command = "Add-Type –AssemblyName System.Speech; (New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak(\"" + normalized + "\")";
                Runtime.getRuntime().exec(new String[]{"powershell", "-Command", command});
            } else {
                Runtime.getRuntime().exec(new String[]{"espeak", normalized});
            }
        } catch (Exception ignored) {
            // Voice output is best-effort; ignore if unavailable.
        }
    }
}
