package com.beerme.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;

/** The classic: a pint on screen that stays level as you tilt the phone, and drains when you tip it to your mouth. */
final class BeerScreen extends Screen {
    private BeerView beer;
    private Shaker shaker;
    private TextView typeBtn;

    @Override View build() {
        final MainActivity a = act;
        shaker = new Shaker(a, new Shaker.Listener() {
            @Override public void onShake() { beer.onShake(); }
        });
        beer = new BeerView(a, shaker, a.prefs());
        FrameLayout f = new FrameLayout(a);
        f.addView(beer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout bar = Ui.row(a);
        bar.setPadding(Ui.dp(8), 0, Ui.dp(8), Ui.dp(14));
        bar.addView(Ui.button(a, "🍺 Refill", Ui.AMBER, new View.OnClickListener() {
            @Override public void onClick(View v) { beer.refill(); }
        }), Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        typeBtn = Ui.button(a, "🎨 " + BeerView.TYPES[0].name, 0xFF5D4037, new View.OnClickListener() {
            @Override public void onClick(View v) {
                beer.nextType();
                typeBtn.setText("🎨 " + beer.type().name);
            }
        });
        typeBtn.setTextSize(15);
        bar.addView(typeBtn, Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f, 4));
        bar.addView(Ui.button(a, "🥂", 0xFF5D4037, new View.OnClickListener() {
            @Override public void onClick(View v) { beer.cheers(); }
        }), Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.6f, 4));
        f.addView(bar, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        typeBtn.setText("🎨 " + beer.type().name);
        return Ui.page(a, "🍺 Drink a Beer", Ui.AMBER, f);
    }

    @Override void onResume() { shaker.start(); }

    @Override void onPause() { shaker.stop(); beer.stopSounds(); }

    static final class BeerType {
        final String name;
        final int top, bottom, foam, foamShade, bubble;

        BeerType(String name, int top, int bottom, int foam, int foamShade, int bubble) {
            this.name = name; this.top = top; this.bottom = bottom; this.foam = foam; this.foamShade = foamShade; this.bubble = bubble;
        }
    }

    static final class BeerView extends View {
        static final BeerType[] TYPES = {
            new BeerType("Lager", 0xFFF9BC3A, 0xFFC9700A, 0xFFFFFCF2, 0xFFE9DCC2, 0xFFFFE9A8),
            new BeerType("Stout", 0xFF3E2010, 0xFF120804, 0xFFEEDDB8, 0xFFCDB286, 0xFF7A5435),
            new BeerType("IPA", 0xFFF2A646, 0xFFB65A10, 0xFFFFF8E8, 0xFFEAD8B8, 0xFFFFD69A),
            new BeerType("Red Ale", 0xFFC4502E, 0xFF6A170A, 0xFFFFF3E6, 0xFFE8D2BE, 0xFFF0A080),
            new BeerType("Wheat", 0xFFFADF85, 0xFFE2A93A, 0xFFFFFFF6, 0xFFEDE4CE, 0xFFFFF2C0),
            new BeerType("Root Beer", 0xFF4E2814, 0xFF1C0B04, 0xFFE6C49A, 0xFFC9A273, 0xFF8A5A38),
            new BeerType("Radioactive", 0xFFA6FF5C, 0xFF22A01A, 0xFFF0FFE4, 0xFFCDEBB8, 0xFFE0FFC0),
            new BeerType("Rosé", 0xFFFF9EB0, 0xFFD8506E, 0xFFFFF5F8, 0xFFF0D8DE, 0xFFFFD8E0),
        };

        private final Shaker sh;
        private final SharedPreferences prefs;
        private final Random rnd = new Random();
        private int typeIdx;
        private int beers;

        // glass geometry (inner liquid polygon TL, TR, BR, BL)
        private float W, H, gcx, gcy, glassH, glassTopW, baseH, thick;
        private final float[] px = new float[4], py = new float[4];
        private final float[] ox = new float[4], oy = new float[4];
        private final Path innerPath = new Path(), outerPath = new Path(), tmp = new Path(), tmp2 = new Path();
        private float innerArea, fullVol, vol, foam, foamMax, foamRest;

        // liquid state
        private float theta = (float) (Math.PI / 2), omega, wavePhase, waveAmp, d, nx, ny = 1;
        private boolean refilling, empty, hasDrunk;
        private float glugTimer, burpAnim, cheersAnim;
        private String burpText = "";
        private int pourStream;
        private long lastNs;

        // touch fallback (tilt by dragging when there's no accelerometer)
        private float manualTheta, touchX0;
        private long manualUntil;
        private boolean dragging;

        private static final int NB = 80, NP = 260, NF = 46, NC = 26;
        private final float[] bx = new float[NB], by = new float[NB], br = new float[NB];
        private final boolean[] bAlive = new boolean[NB];
        private final float[] qx = new float[NP], qy = new float[NP], qvx = new float[NP], qvy = new float[NP], ql = new float[NP], qr = new float[NP];
        private final boolean[] qFoam = new boolean[NP];
        private final float[] fs = new float[NF], fh = new float[NF], fr = new float[NF];
        private final float[] cdx = new float[NC], cdy = new float[NC], cdr = new float[NC];

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hud = Ui.textPaint(Ui.CREAM, 22, true);
        private final Paint hudSmall = Ui.textPaint(Ui.MUTED, 15, false);
        private final Paint big = Ui.textPaint(0xFFFFFFFF, 54, true);
        private final Paint bigStroke = Ui.textPaint(0xFF3B1E00, 54, true);
        private final float[] cxs = new float[12], cys = new float[12];
        private final RectF rf = new RectF();

        BeerView(Context c, Shaker shaker, SharedPreferences prefs) {
            super(c);
            sh = shaker;
            this.prefs = prefs;
            beers = prefs.getInt("beers", 0);
            typeIdx = prefs.getInt("beerType", 0) % TYPES.length;
            stroke.setStyle(Paint.Style.STROKE);
            bigStroke.setStyle(Paint.Style.STROKE);
            bigStroke.setStrokeWidth(Ui.dpf(7));
            bigStroke.setStrokeJoin(Paint.Join.ROUND);
            hud.setShadowLayer(Ui.dpf(4), 0, Ui.dpf(2), 0xFF000000);
            for (int i = 0; i < NF; i++) {
                fs[i] = rnd.nextFloat() * 2 - 1;
                fh[i] = 0.12f + rnd.nextFloat() * 0.8f;
                fr[i] = Ui.dpf(2f + rnd.nextFloat() * 4.5f);
            }
            refilling = true;   // start by pouring the first beer
        }

        BeerType type() { return TYPES[typeIdx]; }

        void nextType() {
            typeIdx = (typeIdx + 1) % TYPES.length;
            prefs.edit().putInt("beerType", typeIdx).apply();
            Sfx.play("pssht", 0.6f, 1.2f);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w; H = h;
            gcx = w / 2f;
            float top = h * 0.17f, bottom = h * 0.74f;
            glassH = bottom - top;
            glassTopW = Math.min(w * 0.66f, glassH * 0.78f);
            float botW = glassTopW * 0.74f;
            thick = Ui.dpf(6);
            baseH = Ui.dpf(18);
            px[0] = gcx - glassTopW / 2; py[0] = top;
            px[1] = gcx + glassTopW / 2; py[1] = top;
            px[2] = gcx + botW / 2; py[2] = bottom;
            px[3] = gcx - botW / 2; py[3] = bottom;
            gcy = (top + bottom) / 2;
            ox[0] = px[0] - thick; oy[0] = top;
            ox[1] = px[1] + thick; oy[1] = top;
            ox[2] = px[2] + thick; oy[2] = bottom + baseH;
            ox[3] = px[3] - thick; oy[3] = bottom + baseH;
            poly(innerPath, px, py);
            outerPath.reset();
            float rr = Ui.dpf(10);
            outerPath.moveTo(ox[0], oy[0]);
            outerPath.lineTo(ox[1], oy[1]);
            outerPath.lineTo(ox[2] + (ox[1] - ox[2]) * 0.02f, oy[2] - rr);
            outerPath.quadTo(ox[2], oy[2], ox[2] - rr, oy[2]);
            outerPath.lineTo(ox[3] + rr, oy[3]);
            outerPath.quadTo(ox[3], oy[3], ox[3] + (ox[0] - ox[3]) * 0.02f, oy[3] - rr);
            outerPath.close();
            innerArea = (glassTopW + botW) / 2 * glassH;
            fullVol = innerArea * 0.80f;
            foamMax = glassH * 0.11f;
            foamRest = glassH * 0.06f;
            vol = Math.min(vol, innerArea * 0.985f);
            for (int i = 0; i < NC; i++) {
                cdx[i] = Ui.lerp(px[3], px[2], rnd.nextFloat());
                cdy[i] = Ui.lerp(py[0] + glassH * 0.1f, py[2] - glassH * 0.05f, rnd.nextFloat());
                float t = (cdy[i] - py[0]) / glassH, l = Ui.lerp(px[0], px[3], t), r = Ui.lerp(px[1], px[2], t);
                cdx[i] = Ui.lerp(l + Ui.dpf(8), r - Ui.dpf(8), rnd.nextFloat());
                cdr[i] = Ui.dpf(1.5f + rnd.nextFloat() * 3f);
            }
        }

        private static void poly(Path path, float[] x, float[] y) {
            path.reset();
            path.moveTo(x[0], y[0]);
            for (int i = 1; i < x.length; i++) path.lineTo(x[i], y[i]);
            path.close();
        }

        /** Area of the glass below the surface line {p : p.n = dd} (i.e. where p.n >= dd). */
        private float clippedArea(float nx, float ny, float dd) {
            int n = 0;
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) & 3;
                float da = px[i] * nx + py[i] * ny - dd, db = px[j] * nx + py[j] * ny - dd;
                if (da >= 0) { cxs[n] = px[i]; cys[n] = py[i]; n++; }
                if ((da >= 0) != (db >= 0)) {
                    float t = da / (da - db);
                    cxs[n] = px[i] + (px[j] - px[i]) * t;
                    cys[n] = py[i] + (py[j] - py[i]) * t;
                    n++;
                }
            }
            float a = 0;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                a += cxs[i] * cys[j] - cxs[j] * cys[i];
            }
            return Math.abs(a) / 2;
        }

        private float solveSurface(float nx, float ny, float v) {
            float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                float k = px[i] * nx + py[i] * ny;
                lo = Math.min(lo, k);
                hi = Math.max(hi, k);
            }
            if (v <= 0) return hi;
            for (int it = 0; it < 28; it++) {
                float mid = (lo + hi) / 2;
                if (clippedArea(nx, ny, mid) > v) lo = mid; else hi = mid;
            }
            return (lo + hi) / 2;
        }

        private static float wrap(float a) {
            while (a > Math.PI) a -= (float) (Math.PI * 2);
            while (a < -Math.PI) a += (float) (Math.PI * 2);
            return a;
        }

        // ------------------------------------------------------------ events

        void onShake() {
            if (empty || vol < fullVol * 0.3f) {
                refill();
            } else {
                foam += foamMax * 1.6f;
                omega += (rnd.nextBoolean() ? 1 : -1) * 6;
                Sfx.play("pssht");
                Fx.buzz(150);
            }
        }

        void refill() {
            if (refilling || W == 0) return;
            if (vol >= fullVol * 0.97f) { Sfx.play("buzz", 0.5f, 1.3f); return; }
            empty = false;
            refilling = true;
            burpAnim = 0;
            Sfx.play("pssht", 0.8f, 1f);
            Sfx.stop(pourStream);
            pourStream = Sfx.play("pour", 0.9f, 1f);
        }

        void cheers() {
            Sfx.play("clink");
            cheersAnim = 1f;
            omega += (rnd.nextBoolean() ? 1 : -1) * 3;
            Fx.buzz(40);
            for (int i = 0; i < 12; i++) spawnBubble(true);
        }

        void stopSounds() { Sfx.stop(pourStream); pourStream = 0; }

        private void onEmpty() {
            empty = true;
            vol = 0;
            foam = 0;
            beers++;
            prefs.edit().putInt("beers", beers).apply();
            burpText = Ui.pick(Content.BURPS);
            burpAnim = 2.6f;
            Fx.buzz(250);
            postDelayed(new Runnable() {
                @Override public void run() { Sfx.playRandom("burp", "burp2"); Fx.pattern(new long[]{0, 120, 80, 300}, -1); }
            }, 350);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    touchX0 = e.getX();
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getX() - touchX0;
                    if (Math.abs(dx) > Ui.dpf(18)) dragging = true;
                    if (dragging) {
                        manualTheta = (float) (Math.PI / 2 - dx / W * 2.8);
                        manualUntil = System.currentTimeMillis() + 600;
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging) {
                        Sfx.play(rnd.nextBoolean() ? "glug1" : "glug3", 0.6f, 1.3f);
                        omega += (e.getX() < W / 2 ? -1 : 1) * 4;
                        for (int i = 0; i < 6; i++) spawnBubble(true);
                    }
                    dragging = false;
                    return true;
            }
            return super.onTouchEvent(e);
        }

        // ------------------------------------------------------------ simulation

        private void step(float dt) {
            float target = theta;
            if (dragging || System.currentTimeMillis() < manualUntil) target = manualTheta;
            else if (sh.hasData) {
                float tx = -sh.gx, ty = sh.gy;
                if (tx * tx + ty * ty > 1.4f) target = (float) Math.atan2(ty, tx);
            } else target = (float) (Math.PI / 2);
            float diff = wrap(target - theta);
            omega += (75 * diff - 8.5f * omega) * dt;
            theta = wrap(theta + omega * dt);
            nx = (float) Math.cos(theta);
            ny = (float) Math.sin(theta);
            float wt = Math.min(Ui.dpf(16), Math.abs(omega) * Ui.dpf(6));
            waveAmp += (wt - waveAmp) * Math.min(1, dt * 5);
            wavePhase += dt * (3f + Math.abs(omega) * 2);

            if (refilling) {
                vol += fullVol * 0.42f * dt;
                foam += (foamMax * 1.2f - foam) * dt * 1.6f;
                if (rnd.nextFloat() < dt * 40) spawnBubble(true);
                if (vol >= fullVol) { vol = fullVol; refilling = false; Sfx.stop(pourStream); pourStream = 0; }
            }
            vol = Math.min(vol, innerArea * 0.985f);
            d = solveSurface(nx, ny, vol);

            float rimL = px[0] * nx + py[0] * ny, rimR = px[1] * nx + py[1] * ny;
            int rim = rimL > rimR ? 0 : 1;
            float over = Math.max(rimL, rimR) - d;
            if (vol > 0 && over > 0 && !refilling && !empty) {
                // flow grows with how far past the rim the beer is, with a floor so the last sips don't crawl
                float rate = Math.max(0.09f, Math.min(0.34f, 0.25f * over / (glassH * 0.08f))) * fullVol;
                vol -= rate * dt;
                hasDrunk = true;
                foam = Math.max(0, foam - foamMax * 1.3f * dt);
                int drops = (int) (rate / fullVol * 900 * dt + rnd.nextFloat());
                for (int i = 0; i < drops; i++) spawnDrop(px[rim], py[rim], false, rate / fullVol);
                glugTimer -= dt;
                if (glugTimer <= 0) {
                    Sfx.playRandom("glug1", "glug2", "glug3");
                    glugTimer = 0.17f + rnd.nextFloat() * 0.12f + (0.34f - rate / fullVol) * 0.6f;
                }
                if (vol <= fullVol * 0.004f) onEmpty();
            }
            // too much foam for the head space: it spills over the rim
            float headroom = d - Math.max(rimL, rimR);
            if (vol > 0 && foam > headroom + Ui.dpf(4)) {
                float ex = foam - headroom;
                foam -= ex * dt * 0.9f;
                int n = (int) (ex / Ui.dpf(10) * 40 * dt + rnd.nextFloat() * 0.6f);
                for (int i = 0; i < n; i++) spawnDrop(rnd.nextBoolean() ? px[0] : px[1], py[0], true, 0.2f);
            }
            if (!refilling && foam > foamRest) foam -= (foam - foamRest) * dt * 0.12f;

            // bubbles
            if (vol > fullVol * 0.03f && rnd.nextFloat() < dt * 30) spawnBubble(false);
            for (int i = 0; i < NB; i++) {
                if (!bAlive[i]) continue;
                float sp = Ui.dpf(60) + br[i] * 25;
                bx[i] += -nx * sp * dt + (float) Math.sin(wavePhase * 3 + i) * Ui.dpf(8) * dt;
                by[i] += -ny * sp * dt;
                br[i] += dt * Ui.dpf(0.5f);
                if (bx[i] * nx + by[i] * ny < d + br[i] || !insideGlass(bx[i], by[i])) bAlive[i] = false;
            }
            // spilled droplets
            float g = Ui.dpf(2200);
            for (int i = 0; i < NP; i++) {
                if (ql[i] <= 0) continue;
                ql[i] -= dt;
                qvx[i] += nx * g * dt;
                qvy[i] += ny * g * dt;
                qx[i] += qvx[i] * dt;
                qy[i] += qvy[i] * dt;
                if (qx[i] < -50 || qx[i] > W + 50 || qy[i] < -50 || qy[i] > H + 50) ql[i] = 0;
            }
            if (burpAnim > 0) burpAnim -= dt;
            if (cheersAnim > 0) cheersAnim -= dt * 1.5f;
        }

        private boolean insideGlass(float x, float y) {
            if (y < py[0] || y > py[2]) return false;
            float t = (y - py[0]) / glassH;
            return x > Ui.lerp(px[0], px[3], t) && x < Ui.lerp(px[1], px[2], t);
        }

        private void spawnBubble(boolean anywhere) {
            for (int tries = 0; tries < 6; tries++) {
                float x = Ui.lerp(px[3], px[2], rnd.nextFloat());
                float y = anywhere ? Ui.lerp(py[0], py[2], rnd.nextFloat()) : Ui.lerp(py[2] - glassH * 0.25f, py[2], rnd.nextFloat());
                if (!insideGlass(x, y) || x * nx + y * ny < d + Ui.dpf(10)) continue;
                for (int i = 0; i < NB; i++) {
                    if (!bAlive[i]) {
                        bAlive[i] = true; bx[i] = x; by[i] = y; br[i] = Ui.dpf(1.2f + rnd.nextFloat() * 2.2f);
                        return;
                    }
                }
                return;
            }
        }

        private void spawnDrop(float x, float y, boolean isFoam, float strength) {
            for (int i = 0; i < NP; i++) {
                if (ql[i] > 0) continue;
                float ux = -ny, uy = nx, spread = (rnd.nextFloat() * 2 - 1) * Ui.dpf(isFoam ? 40 : 70);
                float sp = Ui.dpf(isFoam ? 40 : 160 + 500 * strength);
                ql[i] = 1.6f;
                qx[i] = x + (rnd.nextFloat() - 0.5f) * Ui.dpf(10);
                qy[i] = y + (rnd.nextFloat() - 0.5f) * Ui.dpf(10);
                qvx[i] = nx * sp + ux * spread;
                qvy[i] = ny * sp + uy * spread;
                qr[i] = Ui.dpf(isFoam ? 4 + rnd.nextFloat() * 6 : 2 + rnd.nextFloat() * 4);
                qFoam[i] = isFoam;
                return;
            }
        }

        // ------------------------------------------------------------ drawing

        private float wave(float s) {
            float k = (float) (Math.PI * 2 / (glassTopW * 0.9f));
            float a = waveAmp + Ui.dpf(1.3f);
            return a * (float) Math.sin(k * s + wavePhase) + a * 0.35f * (float) Math.sin(2.3f * k * s - wavePhase * 1.3f);
        }

        /** Builds a path along the surface line offset by h(s) "upward" (against gravity). */
        private void surfaceLine(Path path, float off, float extra, boolean bumpy, boolean reverse, boolean start) {
            float R = (float) Math.hypot(glassTopW, glassH) * 0.62f + Ui.dpf(30);
            float base = off - (gcx * nx + gcy * ny);
            float bxp = gcx + nx * base, byp = gcy + ny * base;
            float ux = -ny, uy = nx, step = Ui.dpf(5);
            int n = (int) (2 * R / step);
            for (int i = 0; i <= n; i++) {
                float s = reverse ? R - i * step : -R + i * step;
                float h = wave(s) + extra;
                if (bumpy) h += Ui.dpf(2.2f) * (float) Math.abs(Math.sin(s / Ui.dpf(9)) * Math.sin(s / Ui.dpf(23) + 1));
                float x = bxp + ux * s - nx * h, y = byp + uy * s - ny * h;
                if (i == 0 && start) path.moveTo(x, y); else path.lineTo(x, y);
            }
        }

        @Override protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (now - lastNs) / 1e9f);
            lastNs = now;
            if (W > 0) step(dt);
            BeerType t = type();

            // bar backdrop
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new LinearGradient(0, 0, 0, H, 0xFF2D1B0E, 0xFF100804, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            float counterY = py[2] + baseH - Ui.dpf(6);
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new LinearGradient(0, counterY, 0, H, 0xFF7A4520, 0xFF2E1608, Shader.TileMode.CLAMP));
            c.drawRect(0, counterY, W, H, p);
            p.setShader(null);
            p.setColor(0x33FFFFFF);
            c.drawRect(0, counterY, W, counterY + Ui.dpf(2), p);
            // coaster
            p.setColor(0xFFB71C1C);
            float cw = (ox[2] - ox[3]) * 0.8f;
            rf.set(gcx - cw, counterY - Ui.dpf(4), gcx + cw, counterY + Ui.dpf(20));
            c.drawOval(rf, p);
            stroke.setColor(0xAAFFFFFF);
            stroke.setStrokeWidth(Ui.dpf(2));
            rf.inset(Ui.dpf(6), Ui.dpf(3));
            c.drawOval(rf, stroke);

            // glass back
            p.setColor(0x16FFFFFF);
            c.drawPath(outerPath, p);

            // liquid + foam, clipped to the inside of the glass
            c.save();
            c.clipPath(innerPath);
            if (vol > 0) {
                tmp.reset();
                surfaceLine(tmp, d, 0, false, false, true);
                float R = (float) Math.hypot(glassTopW, glassH) * 1.5f;
                float base = d - (gcx * nx + gcy * ny);
                float bxp = gcx + nx * base, byp = gcy + ny * base;
                tmp.lineTo(bxp + -ny * R + nx * R * 2, byp + nx * R + ny * R * 2);
                tmp.lineTo(bxp + ny * R + nx * R * 2, byp - nx * R + ny * R * 2);
                tmp.close();
                p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                p.setShader(new LinearGradient(bxp, byp, bxp + nx * glassH, byp + ny * glassH, t.top, t.bottom, Shader.TileMode.CLAMP));
                c.drawPath(tmp, p);
                p.setShader(null);

                p.setColor(Ui.withAlpha(t.bubble, 170));
                for (int i = 0; i < NB; i++) if (bAlive[i]) c.drawCircle(bx[i], by[i], br[i], p);

                float fd = foam * Math.min(1, vol / (fullVol * 0.08f));
                if (fd > Ui.dpf(1)) {
                    tmp2.reset();
                    surfaceLine(tmp2, d, fd, true, false, true);
                    surfaceLine(tmp2, d, -Ui.dpf(1), false, true, false);
                    tmp2.close();
                    p.setColor(t.foam);
                    c.drawPath(tmp2, p);
                    if (fd > Ui.dpf(5)) {
                        stroke.setColor(t.foamShade);
                        stroke.setStrokeWidth(Ui.dpf(1.2f));
                        float R2 = (float) Math.hypot(glassTopW, glassH) * 0.62f;
                        for (int i = 0; i < NF; i++) {
                            float s = fs[i] * R2, h = wave(s) + fh[i] * fd;
                            float r = Math.min(fr[i], fd * 0.3f);
                            c.drawCircle(bxp - ny * s - nx * h, byp + nx * s - ny * h, r, stroke);
                        }
                    }
                }
            }
            // pour stream from the tap above
            if (refilling && ny > 0.3f) {
                float sx = gcx, sy = Ui.dpf(38);
                float tlen = d - (sx * nx + sy * ny);
                stroke.setStrokeWidth(Ui.dpf(13));
                stroke.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                stroke.setShader(new LinearGradient(sx - Ui.dpf(7), 0, sx + Ui.dpf(7), 0, t.top, t.bottom, Shader.TileMode.MIRROR));
                c.drawLine(sx, sy, sx + nx * tlen, sy + ny * tlen, stroke);
                stroke.setShader(null);
            }
            c.restore();

            if (refilling && ny > 0.3f) {
                stroke.setStrokeWidth(Ui.dpf(13));
                stroke.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                stroke.setShader(new LinearGradient(gcx - Ui.dpf(7), 0, gcx + Ui.dpf(7), 0, t.top, t.bottom, Shader.TileMode.MIRROR));
                float end = py[0] + Ui.dpf(2);
                float sy0 = Ui.dpf(38);
                c.drawLine(gcx, sy0, gcx + (nx / ny) * (end - sy0), end, stroke);
                stroke.setShader(null);
            }

            // glass front: outline, base, shine, rim, condensation
            stroke.setStrokeWidth(Ui.dpf(2.5f));
            stroke.setColor(0x99FFFFFF);
            c.drawPath(outerPath, stroke);
            stroke.setStrokeWidth(Ui.dpf(1));
            stroke.setColor(0x44FFFFFF);
            c.drawPath(innerPath, stroke);
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new LinearGradient(0, py[2], 0, oy[2], 0x55FFFFFF, 0x22FFFFFF, Shader.TileMode.CLAMP));
            tmp.reset();
            tmp.moveTo(px[3], py[2]);
            tmp.lineTo(px[2], py[2]);
            tmp.lineTo(ox[2] - Ui.dpf(6), oy[2] - Ui.dpf(2));
            tmp.lineTo(ox[3] + Ui.dpf(6), oy[3] - Ui.dpf(2));
            tmp.close();
            c.drawPath(tmp, p);
            p.setShader(null);
            shine(c, 0.09f, 0.07f, 0x30FFFFFF);
            shine(c, 0.19f, 0.025f, 0x50FFFFFF);
            shine(c, 0.88f, 0.03f, 0x22FFFFFF);
            stroke.setStrokeWidth(Ui.dpf(2));
            stroke.setColor(0x88FFFFFF);
            rf.set(ox[0], oy[0] - Ui.dpf(7), ox[1], oy[0] + Ui.dpf(7));
            c.drawOval(rf, stroke);
            p.setColor(0x40FFFFFF);
            for (int i = 0; i < NC; i++) {
                rf.set(cdx[i] - cdr[i] * 0.8f, cdy[i] - cdr[i], cdx[i] + cdr[i] * 0.8f, cdy[i] + cdr[i]);
                c.drawOval(rf, p);
            }

            // spilled beer / foam
            for (int i = 0; i < NP; i++) {
                if (ql[i] <= 0) continue;
                p.setColor(qFoam[i] ? t.foam : Ui.withAlpha(t.top, 230));
                c.drawCircle(qx[i], qy[i], qr[i], p);
            }

            // HUD
            // beer tap (the pour comes out of it)
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new LinearGradient(gcx - Ui.dpf(16), 0, gcx + Ui.dpf(16), 0, 0xFF9E9E9E, 0xFFEEEEEE, Shader.TileMode.MIRROR));
            rf.set(gcx - Ui.dpf(16), -Ui.dpf(10), gcx + Ui.dpf(16), Ui.dpf(26));
            c.drawRoundRect(rf, Ui.dpf(6), Ui.dpf(6), p);
            rf.set(gcx - Ui.dpf(9), Ui.dpf(20), gcx + Ui.dpf(9), Ui.dpf(40));
            c.drawRoundRect(rf, Ui.dpf(4), Ui.dpf(4), p);
            p.setShader(null);
            p.setColor(refilling ? 0xFF43A047 : 0xFF5D4037);
            rf.set(gcx + Ui.dpf(14), Ui.dpf(2), gcx + Ui.dpf(44), Ui.dpf(12));
            c.drawRoundRect(rf, Ui.dpf(5), Ui.dpf(5), p);
            hud.setTextAlign(Paint.Align.LEFT);
            hudSmall.setTextAlign(Paint.Align.LEFT);
            c.drawText("🍺 × " + beers, Ui.dpf(16), Ui.dpf(30), hud);
            c.drawText(Content.rank(beers), Ui.dpf(16), Ui.dpf(52), hudSmall);
            hudSmall.setTextAlign(Paint.Align.CENTER);
            String hint = null;
            if (empty && burpAnim <= 0) hint = "Shake your phone (or hit Refill) for another!";
            else if (!hasDrunk && !refilling && vol > 0) hint = sh.available() ? "Tip the phone to your mouth to drink!" : "Drag sideways to tilt the glass!";
            if (hint != null) c.drawText(hint, W / 2, py[2] + baseH + Ui.dpf(44), hudSmall);
            if (burpAnim > 0) {
                float a = Math.min(1, burpAnim / 0.4f);
                float age = 2.6f - burpAnim;
                float sc = age < 0.35f ? Ui.lerp(0.2f, 1.15f, age / 0.35f) : 1 + 0.04f * (float) Math.sin(age * 20);
                c.save();
                c.translate(W / 2, gcy);
                c.rotate(-8 + 6 * (float) Math.sin(age * 9));
                c.scale(sc, sc);
                big.setAlpha((int) (255 * a));
                bigStroke.setAlpha((int) (255 * a));
                float maxW = W * 0.85f;
                float tw = big.measureText(burpText);
                float k = tw > maxW ? maxW / tw : 1;
                c.scale(k, k);
                c.drawText(burpText, 0, 0, bigStroke);
                c.drawText(burpText, 0, 0, big);
                c.restore();
            }
            if (cheersAnim > 0) {
                big.setAlpha((int) (255 * Math.min(1, cheersAnim)));
                c.drawText("CHEERS! 🍻", W / 2, py[0] - Ui.dpf(14), big);
                big.setAlpha(255);
            }
            postInvalidateOnAnimation();
        }

        private void shine(Canvas c, float at, float width, int color) {
            tmp.reset();
            float t0 = 0.06f, t1 = 0.92f;
            float x0 = Ui.lerp(px[0], px[1], at), x1 = Ui.lerp(px[3], px[2], at);
            float w0 = glassTopW * width, w1 = (px[2] - px[3]) * width;
            float ya = Ui.lerp(py[0], py[2], t0), yb = Ui.lerp(py[0], py[2], t1);
            float xa = Ui.lerp(x0, x1, t0), xb = Ui.lerp(x0, x1, t1);
            float wa = Ui.lerp(w0, w1, t0), wb = Ui.lerp(w0, w1, t1);
            tmp.moveTo(xa, ya);
            tmp.lineTo(xa + wa, ya);
            tmp.lineTo(xb + wb, yb);
            tmp.lineTo(xb, yb);
            tmp.close();
            p.setColor(color);
            c.drawPath(tmp, p);
        }
    }
}
