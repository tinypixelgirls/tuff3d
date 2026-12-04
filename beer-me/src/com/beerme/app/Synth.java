package com.beerme.app;

import java.util.Random;

/** Every sound in the app, synthesized from scratch (no audio files shipped). */
final class Synth {
    static final int VERSION = 3;
    static final int SR = Sfx.SR;
    static final double TAU = Math.PI * 2;

    static final String[] NAMES = {
        "glug1", "glug2", "glug3", "burp", "burp2", "pssht", "pour", "clink", "tick", "tock", "beep", "ding", "buzz",
        "scream", "boom", "fart1", "fart2", "fart3", "fart4", "airhorn", "rimshot", "trombone", "crickets", "boing",
        "whip", "slide", "wolf", "applause", "drumroll", "dun", "ring", "crack", "disco", "whoosh"
    };

    static float[] make(String n) {
        switch (n) {
            case "fart1": return fart(11, 0.55, 95, 0.2, 0, 700);
            case "fart2": return fart(22, 2.3, 72, 0.15, 0.25, 650);
            case "fart3": return fart(33, 1.1, 58, 0.3, 1.0, 600);
            case "fart4": return fart(44, 0.75, 270, 0.08, 0, 1800);
            case "burp": return burp(5, 1.0, 88);
            case "burp2": return burp(6, 2.1, 70);
            case "airhorn": return airhorn();
            case "rimshot": return rimshot();
            case "trombone": return trombone();
            case "crickets": return crickets();
            case "boing": return boing();
            case "whip": return whip();
            case "scream": return scream();
            case "slide": return slide();
            case "wolf": return wolf();
            case "applause": return applause();
            case "drumroll": return drumroll();
            case "glug1": return glug(170, 430, 0.85);
            case "glug2": return glug(135, 360, 1.0);
            case "glug3": return glug(205, 520, 0.8);
            case "clink": return clink();
            case "pssht": return pssht();
            case "pour": return pour();
            case "tick": return click(2200, 0.03);
            case "tock": return click(1300, 0.04);
            case "boom": return boom();
            case "ring": return ring();
            case "beep": return beep();
            case "ding": return ding();
            case "crack": return crack();
            case "disco": return disco();
            case "buzz": return buzz();
            case "dun": return dun();
            case "whoosh": return whoosh();
        }
        return new float[SR / 10];
    }

    // ------------------------------------------------------------------ helpers

    static float[] buf(double sec) { return new float[Math.max(1, (int) (sec * SR))]; }

    static double lpA(double fc) { return 1 - Math.exp(-TAU * Math.min(fc, SR * 0.45) / SR); }

    static double saw(double ph) { return 2 * (ph - Math.floor(ph)) - 1; }

    static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    static float[] norm(float[] b, double peak) {
        double m = 1e-9;
        for (float v : b) m = Math.max(m, Math.abs(v));
        float k = (float) (peak / m);
        for (int i = 0; i < b.length; i++) b[i] *= k;
        return b;
    }

    static void hp(float[] b, double fc) {
        double a = lpA(fc), lp = 0;
        for (int i = 0; i < b.length; i++) { lp += a * (b[i] - lp); b[i] = (float) (b[i] - lp); }
    }

    static void lp(float[] b, double fc) {
        double a = lpA(fc), lp = 0;
        for (int i = 0; i < b.length; i++) { lp += a * (b[i] - lp); b[i] = (float) lp; }
    }

    /** Fade the first and last few ms so nothing clicks. */
    static float[] edges(float[] b, double inSec, double outSec) {
        int ni = (int) (inSec * SR), no = (int) (outSec * SR);
        for (int i = 0; i < ni && i < b.length; i++) b[i] *= (float) i / ni;
        for (int i = 0; i < no && i < b.length; i++) b[b.length - 1 - i] *= (float) i / no;
        return b;
    }

    static final class Biquad {
        double b0, b1, b2, a1, a2, x1, x2, y1, y2;

        Biquad bandpass(double f, double q) {
            double w = TAU * Math.min(f, SR * 0.45) / SR, al = Math.sin(w) / (2 * q), a0 = 1 + al;
            b0 = al / a0; b1 = 0; b2 = -al / a0; a1 = -2 * Math.cos(w) / a0; a2 = (1 - al) / a0;
            return this;
        }

        Biquad lowpass(double f, double q) {
            double w = TAU * Math.min(f, SR * 0.45) / SR, al = Math.sin(w) / (2 * q), c = Math.cos(w), a0 = 1 + al;
            b0 = (1 - c) / 2 / a0; b1 = (1 - c) / a0; b2 = b0; a1 = -2 * c / a0; a2 = (1 - al) / a0;
            return this;
        }

        Biquad highpass(double f, double q) {
            double w = TAU * Math.min(f, SR * 0.45) / SR, al = Math.sin(w) / (2 * q), c = Math.cos(w), a0 = 1 + al;
            b0 = (1 + c) / 2 / a0; b1 = -(1 + c) / a0; b2 = b0; a1 = -2 * c / a0; a2 = (1 - al) / a0;
            return this;
        }

        double run(double x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            return y;
        }
    }

    // ------------------------------------------------------------------ body noises

    static float[] fart(long seed, double dur, double f0, double pw, double wet, double cutoff) {
        float[] b = buf(dur);
        Random r = new Random(seed);
        double ph = 0, walk = 0, l1 = 0, l2 = 0, a = lpA(cutoff);
        double flutterF = 8 + r.nextDouble() * 9;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR, u = t / dur;
            walk += r.nextGaussian() * 0.004 - walk * 0.002;
            double f = f0 * (1 + 0.18 * Math.sin(TAU * 1.7 * t + seed) + walk * 2) * (1.1 - 0.35 * u);
            ph += f / SR;
            ph -= Math.floor(ph);
            double x = ph < pw ? 1.0 : -pw / (1 - pw);
            x += (r.nextDouble() * 2 - 1) * 0.25;
            if (wet > 0 && r.nextDouble() < wet * 0.0015) x += (r.nextDouble() * 2 - 1) * 7;
            l1 += a * (x - l1);
            l2 += a * (l1 - l2);
            double flutter = 0.55 + 0.45 * Math.sin(TAU * flutterF * t + 2 * Math.sin(TAU * 1.3 * t));
            double env = Math.min(1, t / 0.015) * Math.min(1, (dur - t) / 0.06) * (0.7 + 0.3 * (1 - u));
            b[i] = (float) (l2 * env * flutter);
        }
        return norm(b, 0.95);
    }

    static float[] burp(long seed, double dur, double f0) {
        float[] b = buf(dur);
        Random r = new Random(seed);
        Biquad fa = new Biquad(), fb = new Biquad(), lo = new Biquad().lowpass(2600, 0.7);
        double ph = 0, walk = 0, rough = 1;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR, u = t / dur;
            if ((i & 63) == 0) {
                fa.bandpass(380 + 300 * Math.sin(Math.PI * clamp01(u * 1.4)), 3.5);
                fb.bandpass(900 + 250 * u, 4);
            }
            walk += r.nextGaussian() * 0.003 - walk * 0.003;
            double f = f0 * (1 + 0.22 * Math.sin(TAU * 3.1 * t) + walk * 3) * (1 - 0.25 * u);
            ph += f / SR;
            if (ph >= 1) { ph -= 1; rough = 0.55 + 0.45 * r.nextDouble(); }
            double g = ph < 0.12 ? Math.sin(Math.PI * ph / 0.12) - 0.08 : -0.08;
            double x = g * rough + (r.nextDouble() * 2 - 1) * 0.12;
            double y = fa.run(x) + 0.6 * fb.run(x) + 0.12 * x;
            double env = Math.min(1, t / 0.04) * (u < 0.7 ? 1 : (1 - u) / 0.3);
            b[i] = (float) lo.run(y * env);
        }
        return norm(b, 0.95);
    }

    // ------------------------------------------------------------------ beer noises

    static float[] glug(double f0, double f1, double dur) {
        float[] b = buf(0.22 * dur);
        Random r = new Random((long) f0);
        double ph = 0;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            double f = f0 + (f1 - f0) * (1 - Math.exp(-t / 0.04));
            ph += f / SR;
            double env = Math.min(1, t / 0.004) * Math.exp(-t / 0.06);
            double click = (r.nextDouble() * 2 - 1) * Math.exp(-t / 0.003) * 0.4;
            b[i] = (float) ((Math.sin(TAU * ph) + 0.3 * Math.sin(2 * TAU * ph)) * env + click);
        }
        lp(b, 2500);
        return norm(b, 0.9);
    }

    static float[] clink() {
        float[] b = buf(1.4);
        double[] fr = {2350, 3150, 4720, 6100, 7900};
        double[] am = {1, 0.6, 0.45, 0.25, 0.15};
        double[] dc = {0.5, 0.35, 0.25, 0.18, 0.1};
        Random r = new Random(7);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR, x = 0;
            for (int k = 0; k < fr.length; k++) x += am[k] * Math.sin(TAU * fr[k] * t) * Math.exp(-t / dc[k]);
            x += (r.nextDouble() * 2 - 1) * Math.exp(-t / 0.002);
            b[i] = (float) x;
        }
        return norm(edges(b, 0, 0.05), 0.8);
    }

    static float[] pssht() {
        float[] b = buf(1.0);
        Random r = new Random(9);
        Biquad h = new Biquad().highpass(2500, 0.7);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            double x = (r.nextDouble() * 2 - 1) * Math.min(1, t / 0.01) * Math.exp(-t / 0.22);
            if (r.nextDouble() < 0.02 * Math.exp(-t / 0.4)) x += (r.nextDouble() * 2 - 1) * 0.8;
            b[i] = (float) h.run(x);
        }
        return norm(edges(b, 0, 0.05), 0.9);
    }

    static float[] pour() {
        double dur = 2.6;
        float[] b = buf(dur);
        Random r = new Random(10);
        double l = 0, a = lpA(900);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            l += a * ((r.nextDouble() * 2 - 1) - l);
            double env = Math.min(1, t / 0.1) * Math.min(1, (dur - t) / 0.3);
            b[i] = (float) (l * 0.7 * env);
        }
        for (double t = 0.05; t < dur - 0.2; t += 0.04 + r.nextDouble() * 0.07) {
            float[] g = glug(160 + r.nextDouble() * 200, 450 + r.nextDouble() * 300, 0.5);
            add(b, g, t, 0.25 + r.nextDouble() * 0.2);
        }
        return norm(b, 0.8);
    }

    // ------------------------------------------------------------------ UI blips

    static float[] click(double f, double dur) {
        float[] b = buf(dur);
        Random r = new Random(3);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            b[i] = (float) (Math.sin(TAU * f * t) * Math.exp(-t / 0.004) + (r.nextDouble() * 2 - 1) * Math.exp(-t / 0.0015) * 0.5);
        }
        return norm(b, 0.9);
    }

    static float[] beep() {
        float[] b = buf(0.09);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            b[i] = (float) (Math.sin(TAU * 1320 * t) + 0.3 * Math.sin(TAU * 2640 * t));
        }
        return norm(edges(b, 0.005, 0.02), 0.7);
    }

    static float[] ding() {
        float[] b = buf(1.4);
        double[] notes = {1046.5, 1318.5, 1568, 2093};
        for (int n = 0; n < notes.length; n++) {
            float[] o = buf(1.1);
            for (int i = 0; i < o.length; i++) {
                double t = (double) i / SR;
                o[i] = (float) ((Math.sin(TAU * notes[n] * t) + 0.35 * Math.sin(TAU * notes[n] * 2.76 * t)) * Math.exp(-t / 0.3) * Math.min(1, t / 0.003));
            }
            add(b, o, n * 0.08, 1);
        }
        return norm(b, 0.85);
    }

    static float[] buzz() {
        float[] b = buf(0.55);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            double x = saw(110 * t) + saw(117 * t) + (((55 * t) % 1) < 0.5 ? 0.6 : -0.6);
            b[i] = (float) Math.tanh(1.5 * x);
        }
        lp(b, 2500);
        return norm(edges(b, 0.005, 0.05), 0.8);
    }

    // ------------------------------------------------------------------ party noises

    static float[] airhorn() {
        float[] b = buf(1.55);
        double[][] seg = {{0, 0.16}, {0.22, 0.38}, {0.46, 1.5}};
        double[] fr = {349.23, 440, 523.25, 698.46};
        double[] det = {0.003, -0.004, 0.002, -0.002};
        double[] ph = new double[fr.length];
        Biquad lo = new Biquad().lowpass(3800, 0.8);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR, env = 0, tt = 0;
            for (double[] s : seg) {
                if (t >= s[0] && t < s[1]) {
                    tt = t - s[0];
                    env = Math.min(1, tt / 0.01) * Math.min(1, (s[1] - t) / 0.03);
                }
            }
            double bend = 0.94 + 0.06 * Math.min(1, tt / 0.06), x = 0;
            for (int k = 0; k < fr.length; k++) {
                ph[k] += fr[k] * bend * (1 + det[k]) / SR;
                x += saw(ph[k]) * (k == 3 ? 0.5 : 1);
            }
            b[i] = (float) lo.run(Math.tanh(2.5 * x * 0.35) * env);
        }
        return norm(b, 0.95);
    }

    static void snare(float[] b, double at, double g, Random r) {
        int s = (int) (at * SR);
        for (int j = 0; j < SR / 4 && s + j < b.length; j++) {
            double t = (double) j / SR;
            double x = 0.75 * (r.nextDouble() * 2 - 1) * Math.exp(-t / 0.05) + 0.5 * Math.sin(TAU * 185 * t) * Math.exp(-t / 0.04);
            b[s + j] += (float) (g * x);
        }
    }

    static void cymbal(float[] b, double at, double g, double decay, Random r) {
        int s = (int) (at * SR);
        double[] fr = {410.6, 608.8, 739.2, 1045.4, 1080, 1600};
        Biquad h = new Biquad().highpass(5000, 0.7), h2 = new Biquad().highpass(4000, 0.7);
        for (int j = 0; s + j < b.length && j < decay * 4 * SR; j++) {
            double t = (double) j / SR, m = 0;
            for (double f : fr) m += ((f * t) % 1) < 0.5 ? 1 : -1;
            double x = m * 0.25 + (r.nextDouble() * 2 - 1);
            b[s + j] += (float) (g * h2.run(h.run(x)) * Math.exp(-t / decay));
        }
    }

    static float[] rimshot() {
        float[] b = buf(1.7);
        Random r = new Random(4);
        snare(b, 0, 0.8, r);
        int s = (int) (0.16 * SR);
        double ph = 0;
        for (int j = 0; j < SR / 2 && s + j < b.length; j++) {
            double t = (double) j / SR;
            ph += 120 * (1 + 0.6 * Math.exp(-t / 0.03)) / SR;
            b[s + j] += (float) (0.9 * Math.sin(TAU * ph) * Math.exp(-t / 0.15));
        }
        snare(b, 0.32, 1.0, r);
        cymbal(b, 0.32, 1.6, 0.45, r);
        return norm(edges(b, 0, 0.05), 0.95);
    }

    static float[] trombone() {
        double[][] notes = {{293.66, 0, 0.42}, {277.18, 0.45, 0.42}, {261.63, 0.9, 0.42}, {246.94, 1.35, 1.6}};
        float[] b = buf(3.05);
        for (int n = 0; n < notes.length; n++) {
            double f0 = notes[n][0], nd = notes[n][2];
            boolean last = n == notes.length - 1;
            Biquad lo = new Biquad();
            double p1 = 0, p2 = 0;
            float[] o = buf(nd);
            for (int i = 0; i < o.length; i++) {
                double t = (double) i / SR;
                double vib = last ? 1 + 0.025 * Math.min(1, t / 0.4) * Math.sin(TAU * 5.5 * t) : 1;
                double wah = last ? 0.6 + 0.4 * Math.sin(TAU * 5.5 * t - 1) * Math.min(1, t / 0.3) : Math.pow(Math.sin(Math.PI * Math.min(1, t / nd)), 0.8);
                if ((i & 31) == 0) lo.lowpass(300 + 1500 * Math.max(0.05, wah), 3);
                p1 += f0 * vib / SR;
                p2 += f0 * vib * 1.004 / SR;
                double env = Math.min(1, t / 0.03) * Math.min(1, (nd - t) / (last ? 0.35 : 0.05));
                o[i] = (float) (lo.run(saw(p1) + saw(p2)) * env);
            }
            add(b, o, notes[n][1], 1);
        }
        return norm(b, 0.9);
    }

    static float[] crickets() {
        float[] b = buf(3.0);
        Random r = new Random(12);
        for (int c = 0; c < 2; c++) {
            double f = c == 0 ? 4300 : 4750, g = c == 0 ? 1 : 0.6;
            for (double s = 0.05 + c * 0.27; s < 2.8; s += 0.58 + c * 0.07 + r.nextDouble() * 0.05) {
                for (int p = 0; p < 3; p++) {
                    double ps = s + p * 0.045, d = 0.028;
                    int st = (int) (ps * SR);
                    for (int j = 0; j < d * SR && st + j < b.length; j++) {
                        double t = (double) j / SR, env = Math.sin(Math.PI * t / d);
                        b[st + j] += (float) (g * env * (Math.sin(TAU * f * t) + 0.2 * Math.sin(TAU * 2 * f * t)));
                    }
                }
            }
        }
        return norm(b, 0.6);
    }

    static float[] boing() {
        float[] b = buf(0.95);
        double ph = 0;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            double f = 150 * (1 + 0.55 * Math.exp(-t * 3) * Math.sin(TAU * 12 * t)) + 60 * t;
            ph += f / SR;
            b[i] = (float) ((Math.sin(TAU * ph) + 0.4 * Math.sin(2 * TAU * ph) + 0.15 * Math.sin(3 * TAU * ph)) * Math.exp(-t * 3.5) * Math.min(1, t / 0.005));
        }
        return norm(edges(b, 0, 0.05), 0.9);
    }

    static float[] whip() {
        float[] b = buf(0.45);
        Random r = new Random(13);
        Biquad bp = new Biquad();
        double tc = 0.28;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR, x;
            if (t < tc) {
                if ((i & 31) == 0) bp.bandpass(300 + 3500 * Math.pow(t / tc, 2), 1.5);
                x = bp.run(r.nextDouble() * 2 - 1) * Math.pow(t / tc, 2) * 0.6;
            } else {
                double tt = t - tc;
                x = (r.nextDouble() * 2 - 1) * Math.exp(-tt / 0.008) * 1.5 + Math.sin(TAU * 2500 * tt) * Math.exp(-tt / 0.004);
            }
            b[i] = (float) x;
        }
        hp(b, 900);
        return norm(edges(b, 0, 0.03), 0.95);
    }

    static float[] scream() {
        double dur = 2.4;
        float[] b = buf(dur);
        Random r = new Random(666);
        double[] cl = {98, 103.8, 138.6, 146.8, 207.7, 220, 311};
        double[] cp = new double[cl.length];
        double boomL = 0, ba = lpA(300), p1 = 0, p2 = 0, p3 = 0, walk = 0;
        Biquad f1 = new Biquad().bandpass(1100, 3), f2 = new Biquad().bandpass(2700, 4), f3 = new Biquad().bandpass(3600, 5);
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            double st = 0;
            for (int k = 0; k < cl.length; k++) { cp[k] += cl[k] / SR; st += saw(cp[k]); }
            st *= Math.exp(-t / 0.7) * Math.min(1, t / 0.004) / cl.length;
            boomL += ba * ((r.nextDouble() * 2 - 1) - boomL);
            double boom = boomL * Math.exp(-t / 0.4) * 3;
            double sc = 0, ts = t - 0.05;
            if (ts > 0) {
                walk += r.nextGaussian() * 0.01 - walk * 0.002;
                double f = 1050 + 300 * Math.sin(TAU * 0.4 * ts) + 150 * walk;
                if (ts > 1.9) f *= 1 - (ts - 1.9) * 0.4;
                double vib = 1 + 0.07 * Math.sin(TAU * 7.5 * ts) + 0.02 * Math.sin(TAU * 13 * ts);
                p1 += f * vib / SR; p2 += f * vib * 1.5 / SR; p3 += f * vib * 0.5 / SR;
                double src = saw(p1) + 0.6 * saw(p2) + 0.5 * saw(p3) + (r.nextDouble() * 2 - 1) * 0.6;
                double y = f1.run(src) + 0.7 * f2.run(src) + 0.4 * f3.run(src);
                double env = Math.min(1, ts / 0.03) * (ts > 1.9 ? Math.max(0, (2.35 - ts) / 0.45) : 1);
                sc = Math.tanh(3 * y) * env;
            }
            b[i] = (float) Math.tanh(1.5 * (0.9 * st + 0.8 * boom + 0.9 * sc));
        }
        return norm(edges(b, 0, 0.05), 0.98);
    }

    static float[] slide() {
        double dur = 1.15;
        float[] b = buf(dur);
        Random r = new Random(14);
        double ph = 0;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            double f = t < 0.5 ? 450 * Math.pow(4, t / 0.5) : 1800 * Math.pow(450.0 / 1800, Math.min(1, (t - 0.5) / 0.6));
            ph += f / SR;
            b[i] = (float) (Math.sin(TAU * ph) + (r.nextDouble() * 2 - 1) * 0.05);
        }
        return norm(edges(b, 0.03, 0.08), 0.8);
    }

    static float[] wolf() {
        float[] b = buf(1.35);
        Random r = new Random(15);
        double ph = 0;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR, f = 0, env = 0;
            if (t < 0.38) {
                double q = t / 0.38;
                f = 900 + 1700 * Math.pow(q, 1.5);
                env = Math.pow(Math.sin(Math.PI * q), 0.5);
            } else if (t >= 0.5 && t < 1.25) {
                double q = (t - 0.5) / 0.75;
                f = q < 0.45 ? 900 + 1900 * Math.pow(q / 0.45, 1.2) : 2800 - 2100 * Math.pow((q - 0.45) / 0.55, 1.3);
                env = Math.pow(Math.sin(Math.PI * q), 0.4);
            }
            ph += f / SR;
            b[i] = (float) ((Math.sin(TAU * ph) + (r.nextDouble() * 2 - 1) * 0.04) * env);
        }
        return norm(b, 0.8);
    }

    static float[] applause() {
        double dur = 3.3;
        float[] b = buf(dur);
        Random r = new Random(16);
        for (int k = 0; k < 190; k++) {
            double at = r.nextDouble() * 3.0, amp = 0.4 + 0.6 * r.nextDouble();
            amp *= Math.min(1, at / 0.4) * (at > 2.2 ? Math.max(0, 1 - (at - 2.2) / 0.9) : 1);
            int s = (int) (at * SR);
            for (int j = 0; j < 0.03 * SR && s + j < b.length; j++) {
                double t = (double) j / SR;
                b[s + j] += (float) ((r.nextDouble() * 2 - 1) * Math.exp(-t / 0.006) * amp);
            }
        }
        Biquad bp = new Biquad().bandpass(1800, 0.8);
        for (int i = 0; i < b.length; i++) b[i] = (float) (bp.run(b[i]) + b[i] * 0.25);
        return norm(b, 0.85);
    }

    static float[] drumroll() {
        float[] b = buf(3.7);
        Random r = new Random(17);
        double t = 0;
        int n = 0;
        while (t < 2.2) {
            double g = (0.3 + 0.7 * t / 2.2) * (n++ % 2 == 0 ? 1 : 0.75);
            int s = (int) (t * SR);
            for (int j = 0; j < 0.06 * SR && s + j < b.length; j++) {
                double tt = (double) j / SR;
                b[s + j] += (float) (g * ((r.nextDouble() * 2 - 1) * 0.8 + 0.3 * Math.sin(TAU * 200 * tt)) * Math.exp(-tt / 0.025));
            }
            t += 0.07 - 0.035 * (t / 2.2);
        }
        snare(b, 2.25, 1.3, r);
        cymbal(b, 2.25, 2.2, 0.5, r);
        return norm(edges(b, 0, 0.05), 0.95);
    }

    static float[] dun() {
        double[][] notes = {{196, 0, 0.22}, {196, 0.3, 0.22}, {155.56, 0.62, 1.7}};
        float[] b = buf(2.5);
        for (double[] nt : notes) {
            double f0 = nt[0], nd = nt[2];
            boolean last = nd > 1;
            Biquad lo = new Biquad();
            float[] o = buf(nd);
            for (int i = 0; i < o.length; i++) {
                double t = (double) i / SR;
                if ((i & 31) == 0) lo.lowpass(400 + 1600 * Math.exp(-t / (last ? 0.6 : 0.15)), 1.2);
                double trem = last ? 1 - 0.25 * (0.5 + 0.5 * Math.sin(TAU * 6 * t)) * Math.min(1, t / 0.5) : 1;
                double x = saw(f0 * t) + 0.5 * saw(2.003 * f0 * t) + 0.8 * saw(0.5 * f0 * t) + 0.4 * saw(1.498 * f0 * t);
                double env = Math.min(1, t / 0.015) * Math.min(1, (nd - t) / (last ? 0.5 : 0.04)) * trem;
                o[i] = (float) (lo.run(x) * env);
            }
            add(b, o, nt[1], 1);
        }
        return norm(b, 0.95);
    }

    static float[] boom() {
        double dur = 2.6;
        float[] b = buf(dur);
        Random r = new Random(18);
        double l1 = 0, l2 = 0, ph = 0;
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            double a = lpA(3000 * Math.exp(-t / 0.15) + 80);
            double n = r.nextDouble() * 2 - 1;
            l1 += a * (n - l1);
            l2 += a * (l1 - l2);
            ph += (30 + 60 * Math.exp(-t / 0.1)) / SR;
            double sub = Math.sin(TAU * ph) * Math.exp(-t / 0.5);
            double crackle = n * Math.exp(-t / 0.02);
            double env = Math.min(1, t / 0.002) * Math.exp(-t / 0.7);
            b[i] = (float) Math.tanh(2.2 * (l2 * 2.5 * env + sub * 0.9 + crackle * 0.5));
        }
        return norm(edges(b, 0, 0.1), 0.98);
    }

    static float[] ring() {
        float[] b = buf(4.0);
        double[][] seg = {{0, 0.9}, {1.1, 2.0}};
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR;
            for (double[] s : seg) {
                if (t >= s[0] && t < s[1]) {
                    double tt = t - s[0];
                    double f = ((int) (tt * 18)) % 2 == 0 ? 1046.5 : 1318.5;
                    double env = Math.min(1, tt / 0.01) * Math.min(1, (s[1] - t) / 0.02);
                    b[i] = (float) ((Math.sin(TAU * f * t) + 0.3 * Math.sin(TAU * 2 * f * t)) * env);
                }
            }
        }
        return norm(b, 0.85);
    }

    static float[] crack() {
        float[] b = buf(0.75);
        Random r = new Random(19);
        for (int i = 0; i < 0.02 * SR; i++) {
            double t = (double) i / SR;
            b[i] += (float) ((r.nextDouble() * 2 - 1) * Math.exp(-t / 0.004) * 1.3);
        }
        for (int k = 0; k < 80; k++) {
            double at = 0.35 * Math.pow(r.nextDouble(), 2), f = 2000 + r.nextDouble() * 7000, amp = 0.3 + 0.7 * r.nextDouble();
            int s = (int) (at * SR);
            for (int j = 0; j < 0.03 * SR && s + j < b.length; j++) {
                double t = (double) j / SR;
                b[s + j] += (float) (amp * Math.sin(TAU * f * t) * Math.exp(-t / 0.006));
            }
        }
        for (int k = 0; k < 12; k++) {
            double at = 0.05 + r.nextDouble() * 0.55, f = 3000 + r.nextDouble() * 5000;
            int s = (int) (at * SR);
            for (int j = 0; j < 0.15 * SR && s + j < b.length; j++) {
                double t = (double) j / SR;
                b[s + j] += (float) (0.3 * Math.sin(TAU * f * t) * Math.exp(-t / 0.05));
            }
        }
        hp(b, 800);
        return norm(edges(b, 0, 0.05), 0.95);
    }

    static float[] whoosh() {
        double dur = 0.5;
        float[] b = buf(dur);
        Random r = new Random(20);
        Biquad bp = new Biquad();
        for (int i = 0; i < b.length; i++) {
            double t = (double) i / SR, q = t / dur;
            if ((i & 31) == 0) bp.bandpass(q < 0.5 ? 400 + 4200 * q : 2500 - 3800 * (q - 0.5), 1.2);
            b[i] = (float) (bp.run(r.nextDouble() * 2 - 1) * Math.sin(Math.PI * q));
        }
        return norm(b, 0.85);
    }

    /** One bar of four-on-the-floor at 128 bpm; loops seamlessly. */
    static float[] disco() {
        double beat = 60.0 / 128;
        float[] b = buf(beat * 4);
        Random r = new Random(21);
        for (int k = 0; k < 4; k++) {
            double at = k * beat;
            float[] kick = buf(0.4);
            double ph = 0;
            for (int i = 0; i < kick.length; i++) {
                double t = (double) i / SR;
                ph += (48 + 110 * Math.exp(-t / 0.03)) / SR;
                kick[i] = (float) (Math.sin(TAU * ph) * Math.exp(-t / 0.18) + (r.nextDouble() * 2 - 1) * Math.exp(-t / 0.002) * 0.3);
            }
            addWrap(b, kick, at, 1.0);
            float[] hat = buf(0.08);
            for (int i = 0; i < hat.length; i++) hat[i] = (float) ((r.nextDouble() * 2 - 1) * Math.exp(-i / (0.025 * SR)));
            hp(hat, 6000);
            addWrap(b, hat, at + beat / 2, 0.5);
            addWrap(b, hat, at + beat / 4, 0.15);
            addWrap(b, hat, at + beat * 3 / 4, 0.15);
            if (k % 2 == 1) {
                float[] clap = buf(0.15);
                Biquad bp = new Biquad().bandpass(1500, 0.9);
                for (int i = 0; i < clap.length; i++) {
                    double t = (double) i / SR;
                    double e = Math.exp(-t / 0.05) + (t < 0.02 ? Math.exp(-((t * 1000) % 7) / 1.5) : 0);
                    clap[i] = (float) bp.run((r.nextDouble() * 2 - 1) * e);
                }
                addWrap(b, clap, at, 0.8);
            }
            double[] bass = {55, 55, 65.41, 49};
            float[] bs = buf(beat * 0.45);
            Biquad lo = new Biquad().lowpass(600, 1.5);
            for (int i = 0; i < bs.length; i++) {
                double t = (double) i / SR;
                bs[i] = (float) (lo.run(saw(bass[k] * t) + saw(bass[k] * 2.005 * t) * 0.5) * Math.min(1, t / 0.005) * Math.exp(-t / 0.15));
            }
            addWrap(b, bs, at + beat / 2, 0.55);
        }
        return norm(b, 0.9);
    }

    static void add(float[] dst, float[] src, double atSec, double g) {
        int s = (int) (atSec * SR);
        for (int i = 0; i < src.length && s + i < dst.length; i++) if (s + i >= 0) dst[s + i] += (float) (src[i] * g);
    }

    static void addWrap(float[] dst, float[] src, double atSec, double g) {
        int s = (int) (atSec * SR);
        for (int i = 0; i < src.length; i++) dst[(s + i) % dst.length] += (float) (src[i] * g);
    }
}
