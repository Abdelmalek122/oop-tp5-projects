package fr.ensta.tp5.snake.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * Tiny synthesizer and player: short 16-bit mono PCM effects are generated in memory
 * (no audio files) and played on a daemon thread. If no audio line is available the
 * player simply stays silent.
 */
public final class SoundPlayer implements AutoCloseable {

    public static final int SAMPLE_RATE = 44_100;
    private static final int MAX_AMPLITUDE = 32_767;
    private static final double HARMONIC_MIX = 0.15;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    public enum Effect {
        START,
        EAT,
        LEVEL_UP,
        GAME_OVER,
        PAUSE
    }

    private final ExecutorService audio = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "orchard-sound");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<Effect, byte[]> rendered = new EnumMap<>(Effect.class);

    public SoundPlayer() {
        for (Effect effect : Effect.values()) {
            rendered.put(effect, renderEffect(effect));
        }
    }

    /** Queues an effect for asynchronous playback; never blocks the caller. */
    public void play(Effect effect) {
        if (effect == null) {
            return;
        }
        byte[] pcm = rendered.get(effect);
        try {
            audio.execute(() -> playBlocking(pcm));
        } catch (RejectedExecutionException ignored) {
            // Player already closed: stay silent.
        }
    }

    @Override
    public void close() {
        audio.shutdownNow();
    }

    private static void playBlocking(byte[] pcm) {
        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT, 8192);
            line.start();
            line.write(pcm, 0, pcm.length);
            line.drain();
            line.stop();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            // No usable audio device: gameplay continues silently.
        } catch (RuntimeException e) {
            // Playback must never break the game.
        }
    }

    /** Renders one enveloped tone as signed 16-bit little-endian mono PCM. */
    public static byte[] tone(double frequencyHz, int durationMs, double volume, int sampleRate) {
        if (!(frequencyHz > 0) || Double.isInfinite(frequencyHz)) {
            throw new IllegalArgumentException("frequency must be positive");
        }
        if (durationMs <= 0) {
            throw new IllegalArgumentException("duration must be positive");
        }
        validateVolumeAndRate(volume, sampleRate);
        int samples = samplesFor(durationMs, sampleRate);
        byte[] pcm = new byte[samples * 2];
        int attack = Math.max(1, Math.min(samples / 3, (int) Math.round(sampleRate * 0.006)));
        int release = Math.max(1, Math.min(samples / 2, (int) Math.round(sampleRate * 0.030)));
        int cap = (int) Math.floor(volume * MAX_AMPLITUDE);
        double step = 2.0 * Math.PI * frequencyHz / sampleRate;
        for (int i = 0; i < samples; i++) {
            double rise = Math.min(1.0, i / (double) attack);
            double fall = Math.min(1.0, (samples - 1 - i) / (double) release);
            double envelope = Math.min(rise, fall);
            double wave = (Math.sin(step * i) + HARMONIC_MIX * Math.sin(2.0 * step * i)) / (1.0 + HARMONIC_MIX);
            long value = Math.round(wave * envelope * cap);
            int clamped = (int) Math.max(-cap, Math.min(cap, value));
            pcm[i * 2] = (byte) (clamped & 0xFF);
            pcm[i * 2 + 1] = (byte) ((clamped >> 8) & 0xFF);
        }
        return pcm;
    }

    /** Renders a sequence of tones separated by silent gaps, at the given sample rate. */
    public static byte[] sequence(int gapMs, double volume, int sampleRate,
                                  double[] frequenciesHz, int[] durationsMs) {
        Objects.requireNonNull(frequenciesHz, "frequenciesHz");
        Objects.requireNonNull(durationsMs, "durationsMs");
        if (frequenciesHz.length == 0 || frequenciesHz.length != durationsMs.length) {
            throw new IllegalArgumentException("need one duration per frequency and at least one tone");
        }
        if (gapMs < 0) {
            throw new IllegalArgumentException("gapMs must not be negative");
        }
        validateVolumeAndRate(volume, sampleRate);
        int gapBytes = (int) Math.round(gapMs * (double) sampleRate / 1000.0) * 2;
        byte[][] tones = new byte[frequenciesHz.length][];
        int totalBytes = 0;
        for (int i = 0; i < tones.length; i++) {
            tones[i] = tone(frequenciesHz[i], durationsMs[i], volume, sampleRate);
            totalBytes += tones[i].length;
        }
        totalBytes += gapBytes * (tones.length - 1);

        byte[] pcm = new byte[totalBytes];
        int offset = 0;
        for (int i = 0; i < tones.length; i++) {
            System.arraycopy(tones[i], 0, pcm, offset, tones[i].length);
            offset += tones[i].length;
            if (i < tones.length - 1) {
                offset += gapBytes; // default zero bytes form the silent gap
            }
        }
        return pcm;
    }

    /** Renders one named effect at {@link #SAMPLE_RATE}. */
    public static byte[] renderEffect(Effect effect) {
        Objects.requireNonNull(effect, "effect");
        return switch (effect) {
            case START -> sequence(18, 0.28, SAMPLE_RATE,
                    new double[]{392.00, 523.25, 659.25}, new int[]{70, 70, 110});
            case EAT -> sequence(22, 0.32, SAMPLE_RATE,
                    new double[]{880.00, 1318.51}, new int[]{45, 70});
            case LEVEL_UP -> sequence(22, 0.30, SAMPLE_RATE,
                    new double[]{523.25, 659.25, 783.99, 1046.50}, new int[]{70, 70, 70, 140});
            case GAME_OVER -> sequence(16, 0.30, SAMPLE_RATE,
                    new double[]{392.00, 329.63, 261.63, 196.00}, new int[]{130, 130, 130, 260});
            case PAUSE -> sequence(0, 0.22, SAMPLE_RATE, new double[]{329.63}, new int[]{70});
        };
    }

    private static void validateVolumeAndRate(double volume, int sampleRate) {
        if (!(volume >= 0.0 && volume <= 1.0)) {
            throw new IllegalArgumentException("volume must be within [0, 1]");
        }
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("sampleRate must be positive");
        }
    }

    private static int samplesFor(int durationMs, int sampleRate) {
        return Math.max(1, (int) Math.round(durationMs * (double) sampleRate / 1000.0));
    }
}
