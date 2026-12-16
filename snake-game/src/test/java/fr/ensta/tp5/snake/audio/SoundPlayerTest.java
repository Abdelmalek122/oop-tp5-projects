package fr.ensta.tp5.snake.audio;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundPlayerTest {

    private static final int RATE = SoundPlayer.SAMPLE_RATE;

    private static int sample(byte[] pcm, int index) {
        int low = pcm[index * 2] & 0xFF;
        int high = pcm[index * 2 + 1];
        return (short) ((high << 8) | low);
    }

    private static int peak(byte[] pcm, int fromSample, int toSample) {
        int peak = 0;
        for (int i = fromSample; i < toSample; i++) {
            peak = Math.max(peak, Math.abs(sample(pcm, i)));
        }
        return peak;
    }

    private static int peak(byte[] pcm) {
        return peak(pcm, 0, pcm.length / 2);
    }

    private static int samplesFor(int durationMs, int sampleRate) {
        return (int) Math.round(durationMs * (double) sampleRate / 1000.0);
    }

    @Test
    void toneByteLengthMatchesDuration() {
        assertEquals(samplesFor(100, RATE) * 2, SoundPlayer.tone(440, 100, 0.3, RATE).length);
        assertEquals(8820, SoundPlayer.tone(440, 100, 0.3, RATE).length);
        assertEquals(4410, SoundPlayer.tone(440, 50, 0.3, RATE).length);
        assertEquals(3970, SoundPlayer.tone(1318.5, 45, 0.3, RATE).length, "45 ms rounds 1984.5 samples up");
        assertEquals(1600, SoundPlayer.tone(440, 100, 0.3, 8000).length);
        assertEquals(88, SoundPlayer.tone(440, 1, 0.3, RATE).length);
    }

    @Test
    void toneEnvelopeStartsAndEndsAtSilence() {
        for (int duration : new int[]{30, 45, 70, 140, 300}) {
            byte[] pcm = SoundPlayer.tone(880, duration, 0.3, RATE);
            int n = pcm.length / 2;
            int peak = peak(pcm);
            assertEquals(0, sample(pcm, 0), "first sample silent for " + duration + " ms");
            assertEquals(0, sample(pcm, n - 1), "last sample silent for " + duration + " ms");
            assertTrue(Math.abs(sample(pcm, 1)) < peak / 20.0, "attack ramps up");
            assertTrue(Math.abs(sample(pcm, n - 2)) < peak / 20.0, "release ramps down");
        }
    }

    @Test
    void toneAmplitudeStaysWithinVolumeBoundsAndIsAudible() {
        for (double volume : new double[]{0.05, 0.2, 0.32, 0.6, 1.0}) {
            byte[] pcm = SoundPlayer.tone(440, 100, volume, RATE);
            int limit = (int) Math.floor(volume * 32767.0);
            int peak = peak(pcm);
            assertTrue(peak <= limit, "peak " + peak + " exceeds " + limit + " at volume " + volume);
            assertTrue(peak > limit * 0.5, "peak " + peak + " too quiet at volume " + volume);
        }
    }

    @Test
    void zeroVolumeProducesSilence() {
        byte[] pcm = SoundPlayer.tone(440, 50, 0.0, RATE);
        assertEquals(0, peak(pcm));
    }

    @Test
    void toneRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(0, 50, 0.3, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(-100, 50, 0.3, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(Double.NaN, 50, 0.3, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(440, 0, 0.3, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(440, -5, 0.3, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(440, 50, -0.01, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(440, 50, 1.01, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(440, 50, Double.NaN, RATE));
        assertThrows(IllegalArgumentException.class, () -> SoundPlayer.tone(440, 50, 0.3, 0));
    }

    @Test
    void sequenceByteLengthIncludesSilentGaps() {
        double[] freqs = {440, 660};
        int[] durations = {100, 50};
        byte[] pcm = SoundPlayer.sequence(20, 0.3, RATE, freqs, durations);
        int toneSamples = samplesFor(100, RATE) + samplesFor(50, RATE);
        int gapSamples = samplesFor(20, RATE);
        assertEquals((toneSamples + gapSamples) * 2, pcm.length);
        assertEquals(14_994, pcm.length);
    }

    @Test
    void sequencePlacesSilentGapBetweenTones() {
        byte[] pcm = SoundPlayer.sequence(20, 0.3, RATE, new double[]{440, 660}, new int[]{100, 50});
        int tone1Samples = samplesFor(100, RATE);
        int gapSamples = samplesFor(20, RATE);
        int tone2Samples = samplesFor(50, RATE);
        int gapStart = tone1Samples;
        int gapEnd = tone1Samples + gapSamples;

        assertEquals(0, peak(pcm, gapStart, gapEnd), "gap must be pure silence");
        int tone1Peak = peak(pcm, 0, tone1Samples);
        int tone2Peak = peak(pcm, gapEnd, gapEnd + tone2Samples);
        assertTrue(tone1Peak > 1000);
        assertTrue(tone2Peak > 1000);
        assertTrue(tone1Peak <= (int) Math.floor(0.3 * 32767.0));
        assertTrue(tone2Peak <= (int) Math.floor(0.3 * 32767.0));
    }

    @Test
    void sequenceUsesTheSamePcmAsIndividualTones() {
        byte[] sequence = SoundPlayer.sequence(20, 0.3, RATE, new double[]{440, 660}, new int[]{100, 50});
        byte[] first = SoundPlayer.tone(440, 100, 0.3, RATE);
        byte[] second = SoundPlayer.tone(660, 50, 0.3, RATE);
        int firstLen = first.length;
        int gapBytes = samplesFor(20, RATE) * 2;
        assertArrayEquals(first, Arrays.copyOfRange(sequence, 0, firstLen));
        assertArrayEquals(second, Arrays.copyOfRange(sequence, firstLen + gapBytes, sequence.length));
        byte[] single = SoundPlayer.sequence(0, 0.3, RATE, new double[]{440}, new int[]{100});
        assertArrayEquals(first, single);
    }

    @Test
    void sequenceWithZeroGapHasNoExtraSamples() {
        byte[] pcm = SoundPlayer.sequence(0, 0.3, RATE, new double[]{440, 660}, new int[]{100, 100});
        assertEquals(samplesFor(100, RATE) * 2 * 2, pcm.length);
        int boundary = samplesFor(100, RATE);
        assertEquals(0, sample(pcm, boundary - 1));
        assertEquals(0, sample(pcm, boundary));
    }

    @Test
    void sequenceRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> SoundPlayer.sequence(10, 0.3, RATE, new double[]{}, new int[]{}));
        assertThrows(NullPointerException.class,
                () -> SoundPlayer.sequence(10, 0.3, RATE, null, new int[]{10}));
        assertThrows(NullPointerException.class,
                () -> SoundPlayer.sequence(10, 0.3, RATE, new double[]{440}, null));
        assertThrows(IllegalArgumentException.class,
                () -> SoundPlayer.sequence(10, 0.3, RATE, new double[]{440, 550}, new int[]{10}));
        assertThrows(IllegalArgumentException.class,
                () -> SoundPlayer.sequence(-1, 0.3, RATE, new double[]{440}, new int[]{10}));
    }

    @Test
    void everyEffectRendersAnAudibleWellFormedBuffer() {
        assertEquals(5, SoundPlayer.Effect.values().length);
        for (SoundPlayer.Effect effect : SoundPlayer.Effect.values()) {
            byte[] pcm = SoundPlayer.renderEffect(effect);
            assertNotNull(pcm, effect.name());
            assertTrue(pcm.length > 0, effect.name());
            assertEquals(0, pcm.length % 2, effect.name());
            assertTrue(pcm.length < RATE * 4, "effect stays short: " + effect);
            assertEquals(0, sample(pcm, 0), "starts silent: " + effect);
            assertEquals(0, sample(pcm, pcm.length / 2 - 1), "ends silent: " + effect);
            int peak = peak(pcm);
            assertTrue(peak > 1000, "audible: " + effect);
            assertTrue(peak <= (int) Math.floor(0.32 * 32767.0) + 1, "bounded: " + effect);
        }
    }

    @Test
    void effectsAreDistinct() {
        SoundPlayer.Effect[] effects = SoundPlayer.Effect.values();
        for (int i = 0; i < effects.length; i++) {
            for (int j = i + 1; j < effects.length; j++) {
                assertFalse(Arrays.equals(SoundPlayer.renderEffect(effects[i]), SoundPlayer.renderEffect(effects[j])),
                        effects[i] + " vs " + effects[j]);
            }
        }
    }

    @Test
    void playbackDegradesSilentlyAndCloseIsIdempotent() throws InterruptedException {
        SoundPlayer player = new SoundPlayer();
        try {
            player.play(null);
            for (SoundPlayer.Effect effect : SoundPlayer.Effect.values()) {
                player.play(effect);
            }
            Thread.sleep(200);
        } finally {
            player.close();
        }
        player.close();
        player.play(SoundPlayer.Effect.EAT);
    }
}
