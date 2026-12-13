// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.tools.assetgen;

import com.isolscross.ui.Audio;
import java.util.Random;

/** Deterministic procedural sound effects and music loops, 22050 Hz mono. */
public final class Synth {
    public static final int RATE = 22050;

    private static final double TWO_PI = Math.PI * 2;
    private static final double FADE_IN = 0.005;
    private static final double DECAY = 5.0;

    private Synth() {}

    private enum Wave { SQUARE, TRIANGLE, SAW, SINE, ORGAN, CHOIR, BELL }

    /** BELL (church bell) is phase-modulated from the unwrapped phase; every other timbre reads the wrapped fraction. */
    private static double osc(Wave w, double phase) {
        if (w == Wave.BELL) {
            return 0.7 * (Math.sin(TWO_PI * phase + 1.5 * Math.sin(TWO_PI * 3.5 * phase))
                    + 0.4 * Math.sin(TWO_PI * phase * 2.4));
        }
        double p = phase - Math.floor(phase);
        return switch (w) {
            case SQUARE -> p < 0.5 ? 1 : -1;
            case TRIANGLE -> 4 * Math.abs(p - 0.5) - 1;
            case SAW -> 2 * p - 1;
            case SINE -> Math.sin(TWO_PI * p);
            case ORGAN -> 0.85 * (Math.sin(TWO_PI * p) + 0.5 * Math.sin(2 * TWO_PI * p)
                    + 0.35 * Math.sin(3 * TWO_PI * p) + 0.2 * Math.sin(4 * TWO_PI * p));
            case CHOIR -> 0.88 * (Math.sin(TWO_PI * p) + 0.3 * Math.sin(2 * TWO_PI * p)
                    + 0.12 * Math.sin(3 * TWO_PI * p));
            case BELL -> throw new IllegalStateException();
        };
    }

    private static double hz(double midi) {
        return 440.0 * Math.pow(2, (midi - 69) / 12.0);
    }

    private static int samples(double seconds) {
        return (int) Math.round(seconds * RATE);
    }

    /** Oscillator gliding f0 to f1 (exponentially), with a fade-in and exponential decay. */
    private static float[] tone(Wave w, double f0, double f1, double seconds, double vibratoHz) {
        int n = samples(seconds);
        var out = new float[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double f = f0 * Math.pow(f1 / f0, t);
            if (vibratoHz > 0) f *= 1 + 0.03 * Math.sin(TWO_PI * vibratoHz * i / RATE);
            phase += f / RATE;
            out[i] = (float) (osc(w, phase) * envelope(i, n));
        }
        return out;
    }

    private static float[] tone(Wave w, double f, double seconds) {
        return tone(w, f, f, seconds, 0);
    }

    private static double envelope(int i, int n) {
        double fade = Math.min(1.0, i / (FADE_IN * RATE));
        return fade * Math.exp(-DECAY * i / n);
    }

    private static float[] noise(Random rng, double seconds) {
        int n = samples(seconds);
        var out = new float[n];
        for (int i = 0; i < n; i++) out[i] = (float) ((rng.nextDouble() * 2 - 1) * envelope(i, n));
        return out;
    }

    private static float[] lowpass(float[] in, double alpha) {
        var out = new float[in.length];
        float y = 0;
        for (int i = 0; i < in.length; i++) {
            y += (float) alpha * (in[i] - y);
            out[i] = y;
        }
        return out;
    }

    private static float[] gated(float[] in, Random rng) {
        var out = new float[in.length];
        int i = 0;
        while (i < in.length) {
            int burst = samples(0.002 + rng.nextDouble() * 0.004);
            int gap = samples(0.002 + rng.nextDouble() * 0.012);
            for (int j = 0; j < burst && i + j < in.length; j++) out[i + j] = in[i + j];
            i += burst + gap;
        }
        return out;
    }

    private static float[] concat(float[]... parts) {
        int total = 0;
        for (var p : parts) total += p.length;
        var out = new float[total];
        int at = 0;
        for (var p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }
        return out;
    }

    private static float[] mix(float[]... parts) {
        int max = 0;
        for (var p : parts) max = Math.max(max, p.length);
        var out = new float[max];
        for (var p : parts) for (int i = 0; i < p.length; i++) out[i] += p[i];
        return out;
    }

    private static float[] delayed(float[] in, double seconds) {
        return concat(new float[samples(seconds)], in);
    }

    private static float[] scaled(float[] in, double gain) {
        var out = new float[in.length];
        for (int i = 0; i < in.length; i++) out[i] = (float) (in[i] * gain);
        return out;
    }

    private static short[] normalized(float[] in, double peak) {
        float max = 0;
        for (float v : in) max = Math.max(max, Math.abs(v));
        var out = new short[in.length];
        if (max == 0) return out;
        double k = peak * Short.MAX_VALUE / max;
        for (int i = 0; i < in.length; i++) out[i] = (short) Math.round(in[i] * k);
        return out;
    }

    private static float[] arpeggio(Wave w, double seconds, double lastSeconds, double... midi) {
        var parts = new float[midi.length][];
        for (int i = 0; i < midi.length; i++) {
            parts[i] = tone(w, hz(midi[i]), i == midi.length - 1 ? lastSeconds : seconds);
        }
        return concat(parts);
    }

    private static Random seeded(String name) {
        return new Random(name.hashCode());
    }

    public static short[] sfx(Audio.Sfx s) {
        var rng = seeded(s.name());
        float[] out = switch (s) {
            case TYPE -> tone(Wave.ORGAN, hz(88), 0.035);
            case CORRECT -> arpeggio(Wave.ORGAN, 0.08, 0.2, 72, 76, 79, 84);
            case WRONG -> mix(tone(Wave.SAW, 150, 90, 0.22, 0), tone(Wave.SAW, 212, 127, 0.22, 0));
            case ENEMY_HIT -> mix(
                    lowpass(noise(rng, 0.12), 0.6),
                    tone(Wave.TRIANGLE, 900, 300, 0.1, 0),
                    tone(Wave.SINE, 120, 60, 0.15, 0));
            case PLAYER_HIT -> mix(lowpass(noise(rng, 0.2), 0.2), tone(Wave.SINE, 90, 40, 0.25, 0));
            case HEAL -> mix(
                    arpeggio(Wave.ORGAN, 0.1, 0.25, 67, 72, 76, 79),
                    delayed(tone(Wave.BELL, hz(91), 0.25), 0.3));
            case FAITH -> mix(
                    tone(Wave.CHOIR, 400, 1200, 0.3, 6),
                    delayed(tone(Wave.BELL, hz(96), 0.3), 0.18));
            case BURN -> gated(noise(rng, 0.25), rng);
            case LOCK -> concat(tone(Wave.BELL, hz(100), 0.05), tone(Wave.BELL, hz(88), 0.08));
            case SKILL -> concat(tone(Wave.SAW, 300, 900, 0.1, 0), tone(Wave.BELL, hz(84), 0.3));
            case POTION -> concat(
                    tone(Wave.SINE, 500, 500, 0.06, 6),
                    tone(Wave.SINE, 650, 650, 0.06, 6),
                    tone(Wave.SINE, 820, 820, 0.06, 6));
            case PHASE -> mix(
                    tone(Wave.SAW, 80, 50, 0.6, 0),
                    lowpass(noise(rng, 0.6), 0.1),
                    tone(Wave.BELL, hz(52), 0.6));
            case VICTORY -> concat(arpeggio(Wave.ORGAN, 0.12, 0.12, 72, 76, 79), tone(Wave.BELL, hz(84), 0.5));
            case DEFEAT -> arpeggio(Wave.CHOIR, 0.3, 0.3, 64, 60, 57, 52);
            case GOLD -> concat(tone(Wave.BELL, hz(83), 0.05), tone(Wave.BELL, hz(88), 0.25));
            case SELECT -> tone(Wave.ORGAN, hz(79), 0.04);
        };
        return normalized(out, 0.8);
    }

    private enum Beat { NONE, EVERY, OFFBEATS, EIGHTHS, SIXTEENTHS }

    private record Chord(int pitchClass, int third, int fifth) {
        int[] tones() {
            return new int[] {0, third, fifth};
        }
    }

    private static final Chord AM = new Chord(9, 3, 7);
    private static final Chord F = new Chord(5, 4, 7);
    private static final Chord C = new Chord(0, 4, 7);
    private static final Chord G = new Chord(7, 4, 7);
    private static final Chord DM = new Chord(2, 3, 7);
    private static final Chord BB = new Chord(10, 4, 7);
    private static final Chord EM = new Chord(4, 3, 7);
    private static final Chord D = new Chord(2, 4, 7);
    private static final Chord B = new Chord(11, 4, 7);
    private static final Chord FSM = new Chord(6, 3, 7);
    private static final Chord CSDIM = new Chord(1, 3, 6);
    private static final Chord GM = new Chord(7, 3, 7);
    private static final Chord A = new Chord(9, 4, 7);

    private enum LeadMode { ARP_EIGHTHS, STABS_2_4 }

    private record Spec(
            int bpm,
            Chord[] bars,
            Wave bass,
            boolean bassEighths,
            Wave lead,
            LeadMode leadMode,
            double leadGain,
            boolean pad,
            Beat kick,
            boolean kickOnFourAnd,
            Beat hat,
            boolean bells) {}

    private static Spec spec(Audio.Track t) {
        return switch (t) {
            case MENU -> new Spec(72, new Chord[] {AM, AM, G, G, F, F, EM, EM}, Wave.TRIANGLE, false, Wave.ORGAN,
                    LeadMode.ARP_EIGHTHS, 0.35, true, Beat.NONE, false, Beat.NONE, true);
            case MAP -> new Spec(84, new Chord[] {DM, DM, C, C, BB, BB, C, C}, Wave.TRIANGLE, false, Wave.CHOIR,
                    LeadMode.ARP_EIGHTHS, 0.30, true, Beat.NONE, false, Beat.OFFBEATS, false);
            case COMBAT -> new Spec(132, new Chord[] {EM, EM, C, C, D, D, EM, B}, Wave.TRIANGLE, false, Wave.ORGAN,
                    LeadMode.ARP_EIGHTHS, 0.5, false, Beat.EVERY, false, Beat.EIGHTHS, false);
            case ELITE -> new Spec(144, new Chord[] {FSM, FSM, G, G, FSM, FSM, CSDIM, CSDIM}, Wave.SAW, false,
                    Wave.ORGAN, LeadMode.ARP_EIGHTHS, 0.5, false, Beat.EVERY, true, Beat.EIGHTHS, true);
            case BOSS -> new Spec(120, new Chord[] {DM, DM, BB, BB, GM, GM, A, A}, Wave.SAW, true, Wave.CHOIR,
                    LeadMode.STABS_2_4, 0.5, false, Beat.EVERY, false, Beat.SIXTEENTHS, true);
        };
    }

    /** A note summed into a looping buffer; a tail past the end wraps so the loop has no seam. */
    private static void addNote(float[] buf, Wave w, double freq, double start, double seconds, double gain) {
        int n = samples(seconds);
        int at = samples(start);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double f = freq;
            if (w == Wave.CHOIR) f *= 1 + 0.015 * Math.sin(TWO_PI * 5 * i / RATE);
            phase += f / RATE;
            buf[(at + i) % buf.length] += (float) (osc(w, phase) * envelope(i, n) * gain);
        }
    }

    private static void addPad(float[] buf, double freq, double start, double seconds, double gain) {
        int n = samples(seconds);
        int at = samples(start);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            phase += freq / RATE;
            double s = Math.sin(Math.PI * i / n);
            buf[(at + i) % buf.length] += (float) (osc(Wave.TRIANGLE, phase) * s * s * gain);
        }
    }

    private static void addBuffer(float[] buf, float[] sound, double start, double gain) {
        int at = samples(start);
        for (int i = 0; i < sound.length; i++) buf[(at + i) % buf.length] += (float) (sound[i] * gain);
    }

    public static short[] track(Audio.Track t) {
        var sp = spec(t);
        var rng = seeded(t.name());
        double beat = 60.0 / sp.bpm();
        int length = (int) Math.round(8 * 4 * beat * RATE);
        var buf = new float[length];
        var kick = tone(Wave.SINE, 90, 45, 0.14, 0);
        var hat = noise(rng, 0.02);

        for (int bar = 0; bar < sp.bars().length; bar++) {
            var chord = sp.bars()[bar];
            double barStart = bar * 4 * beat;
            double bassMidi = 36 + chord.pitchClass();
            int bassSteps = sp.bassEighths() ? 8 : 4;
            double bassLen = sp.bassEighths() ? beat / 2 : beat;
            for (int i = 0; i < bassSteps; i++) {
                addNote(buf, sp.bass(), hz(bassMidi), barStart + i * bassLen, bassLen, 0.9);
            }
            if (sp.pad()) {
                for (int tone : chord.tones()) {
                    addPad(buf, hz(60 + chord.pitchClass() + tone), barStart, 4 * beat, 0.18);
                }
            }
            switch (sp.leadMode()) {
                case ARP_EIGHTHS -> {
                    var pool = new int[6];
                    for (int i = 0; i < 6; i++) pool[i] = 60 + chord.pitchClass() + chord.tones()[i % 3] + 12 * (i / 3);
                    int idx = rng.nextInt(pool.length);
                    for (int i = 0; i < 8; i++) {
                        int step = new int[] {1, 1, -1, 2, -2}[rng.nextInt(5)];
                        idx = Math.floorMod(idx + step, pool.length);
                        if (rng.nextInt(6) == 0) continue;
                        addNote(buf, sp.lead(), hz(pool[idx]), barStart + i * beat / 2, beat / 2, sp.leadGain() * 0.6);
                    }
                }
                case STABS_2_4 -> {
                    for (int b : new int[] {1, 3}) {
                        for (int tone : new int[] {0, chord.fifth()}) {
                            addNote(buf, sp.lead(), hz(60 + chord.pitchClass() + tone), barStart + b * beat, beat * 0.5,
                                    sp.leadGain() * 0.5);
                        }
                    }
                }
            }
            if (sp.bells() && bar % 2 == 0) {
                addNote(buf, Wave.BELL, hz(72 + chord.pitchClass()), barStart, 2 * beat, 0.35);
            }
            for (int b = 0; b < 4; b++) {
                if (sp.kick() == Beat.EVERY) addBuffer(buf, kick, barStart + b * beat, 1.2);
            }
            if (sp.kickOnFourAnd()) addBuffer(buf, kick, barStart + 3.5 * beat, 1.0);
            switch (sp.hat()) {
                case NONE, EVERY -> {}
                case OFFBEATS -> {
                    for (int b = 0; b < 4; b++) addBuffer(buf, hat, barStart + (b + 0.5) * beat, 0.25);
                }
                case EIGHTHS -> {
                    for (int i = 0; i < 8; i++) addBuffer(buf, hat, barStart + i * beat / 2, 0.2);
                }
                case SIXTEENTHS -> {
                    for (int i = 0; i < 16; i++) addBuffer(buf, hat, barStart + i * beat / 4, 0.15);
                }
            }
        }
        return normalized(buf, 0.6);
    }
}
