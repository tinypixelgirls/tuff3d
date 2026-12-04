package com.beerme.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Random;

/** The jumpscare menu. */
final class ScareMenuScreen extends Screen {
    @Override View build() {
        final MainActivity a = act;
        ScrollView sv = new ScrollView(a);
        LinearLayout col = Ui.col(a);
        col.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), Ui.dp(24));
        sv.addView(col);

        TextView big = Ui.button(a, "DO NOT PRESS", Ui.RED, new View.OnClickListener() {
            @Override public void onClick(View v) { a.push(new ScareScreen(1)); }
        });
        big.setTextSize(30);
        big.setBackground(Ui.grad(0xFFFF1744, 0xFF7F0000, 200));
        big.setElevation(Ui.dpf(10));
        LinearLayout.LayoutParams bp = Ui.lpm(Ui.dp(230), Ui.dp(230), 0, 12);
        bp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(big, bp);
        TextView sub = Ui.text(a, "Seriously. Don't.", 14, Ui.MUTED, false);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub);

        header(col, "🎭 SNEAKY PRANKS (hand the phone to a friend)");
        col.addView(Ui.button(a, "🐶 Cute Puppy Pics", 0xFFF8BBD0, new View.OnClickListener() {
            @Override public void onClick(View v) { a.push(new FakeLoadingScreen()); }
        }), Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 5));
        col.addView(Ui.button(a, "🧘 Zen Relaxation Exercise", 0xFF80CBC4, new View.OnClickListener() {
            @Override public void onClick(View v) { a.push(new ZenTrapScreen()); }
        }), Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 5));
        col.addView(Ui.button(a, "🌀 The Impossible Maze", 0xFF90CAF9, new View.OnClickListener() {
            @Override public void onClick(View v) { a.push(new MazeScreen()); }
        }), Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 5));
        TextView tip = Ui.text(a, "Puppy: shows a 'loading' screen, then BOO.\nZen: calm breathing exercise... for about 10 seconds.\nMaze: guide the dot without touching the walls. Level 3 is... special.", 13, Ui.MUTED, false);
        tip.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), 0);
        col.addView(tip);

        header(col, "⚙️ EVIL SETTINGS");
        col.addView(toggle("🔊 Crank volume to MAX during scares", "scareMaxVol"));
        col.addView(toggle("📳 Vibrate", "scareVibe"));
        col.addView(toggle("🔦 Flashlight strobe", "scareFlash"));
        return Ui.page(a, "😱 Jumpscare", 0xFFFF5252, sv);
    }

    private void header(LinearLayout col, String s) {
        TextView t = Ui.text(act, s, 14, Ui.MUTED, true);
        t.setPadding(Ui.dp(6), Ui.dp(24), 0, Ui.dp(6));
        col.addView(t);
    }

    private View toggle(String label, final String key) {
        Switch s = new Switch(act);
        s.setText(label);
        s.setTextColor(Ui.CREAM);
        s.setTextSize(15);
        s.setPadding(Ui.dp(6), Ui.dp(10), Ui.dp(6), Ui.dp(10));
        s.setChecked(act.prefs().getBoolean(key, true));
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                act.prefs().edit().putBoolean(key, on).apply();
            }
        });
        return s;
    }
}

/** The scare itself: a full-screen horror face, a scream and a strobe. */
final class ScareScreen extends Screen {
    private final int popCount;
    private int stream;
    private final Runnable[] strobe = new Runnable[1];

    /** popCount: how many screens to close when the victim taps out (the scare plus any trap screen under it). */
    ScareScreen(int popCount) { this.popCount = popCount; }

    @Override boolean fullscreen() { return true; }

    @Override View build() {
        View v = new FaceView(act);
        v.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                if (((FaceView) view).age() > 1.2f) act.popMany(popCount);
            }
        });
        return v;
    }

    @Override boolean onBack() {
        act.popMany(popCount);
        return true;
    }

    @Override void onResume() {
        boolean maxVol = act.prefs().getBoolean("scareMaxVol", true);
        if (maxVol) Fx.maxVolume();
        stream = Sfx.play("scream", 1f, 1f);
        if (act.prefs().getBoolean("scareVibe", true)) Fx.pattern(new long[]{0, 600, 80, 400, 80, 900}, -1);
        if (act.prefs().getBoolean("scareFlash", true) && Fx.hasTorch()) {
            final long t0 = System.currentTimeMillis();
            strobe[0] = new Runnable() {
                boolean on;

                @Override public void run() {
                    on = !on;
                    Fx.torch(on);
                    if (System.currentTimeMillis() - t0 < 1600) act.handler.postDelayed(this, 70);
                    else Fx.torch(false);
                }
            };
            act.handler.post(strobe[0]);
        }
    }

    @Override void onPause() {
        if (strobe[0] != null) act.handler.removeCallbacks(strobe[0]);
        Fx.torch(false);
        Fx.stopBuzz();
        Sfx.stop(stream);
        act.handler.postDelayed(new Runnable() {
            @Override public void run() { Fx.restoreVolume(); }
        }, 200);
    }

    /** Procedurally painted creepy face with glitches. */
    static final class FaceView extends View {
        private Bitmap face;
        private final long start = System.nanoTime();
        private final Random rnd = new Random();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = Ui.textPaint(0xFFFFFFFF, 30, true);
        private final Rect src = new Rect(), dst = new Rect();

        FaceView(Context c) {
            super(c);
            setBackgroundColor(Color.BLACK);
        }

        float age() { return (System.nanoTime() - start) / 1e9f; }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w > 0 && h > 0) face = paintFace(w, h);
        }

        @Override protected void onDraw(Canvas c) {
            float t = age();
            int w = getWidth(), h = getHeight();
            boolean flash = t < 0.6f && ((int) (t * 16)) % 2 == 0;
            c.drawColor(flash ? 0xFFB00000 : Color.BLACK);
            if (face != null) {
                float zoom = t < 0.12f ? Ui.lerp(0.55f, 1.18f, t / 0.12f) : 1.12f + 0.03f * (float) Math.sin(t * 30);
                float shake = t < 1.5f ? Ui.dpf(14) * (1.5f - t) : Ui.dpf(2);
                c.save();
                c.translate(w / 2f + (rnd.nextFloat() - 0.5f) * shake, h / 2f + (rnd.nextFloat() - 0.5f) * shake);
                c.scale(zoom, zoom);
                c.translate(-w / 2f, -h / 2f);
                c.drawBitmap(face, 0, 0, null);
                // glitch slices
                int slices = t < 1.0f ? 6 : (rnd.nextFloat() < 0.15f ? 3 : 0);
                for (int i = 0; i < slices; i++) {
                    int y = rnd.nextInt(h), sh = Ui.dp(4) + rnd.nextInt(Ui.dp(30));
                    int off = (int) ((rnd.nextFloat() - 0.5f) * Ui.dpf(60));
                    src.set(0, y, w, Math.min(h, y + sh));
                    dst.set(off, y, w + off, Math.min(h, y + sh));
                    c.drawBitmap(face, src, dst, null);
                }
                c.restore();
            }
            // static noise
            p.setColor(0x55FFFFFF);
            int n = t < 1 ? 900 : 300;
            for (int i = 0; i < n; i++) {
                float x = rnd.nextInt(w), y = rnd.nextInt(h), s = Ui.dpf(1 + rnd.nextInt(3));
                c.drawRect(x, y, x + s, y + s, p);
            }
            if (t > 2.6f) {
                txt.setAlpha((int) (255 * Math.min(1, (t - 2.6f) / 0.5f)));
                c.drawText("GOTCHA 😂", w / 2f, h - Ui.dpf(90), txt);
                Paint s = Ui.textPaint(0xAAFFFFFF, 14, false);
                c.drawText("tap to escape", w / 2f, h - Ui.dpf(60), s);
            }
            postInvalidateOnAnimation();
        }

        private Bitmap paintFace(int w, int h) {
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            Random r = new Random(1313);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float cx = w / 2f, cy = h * 0.48f, S = Math.min(w, h * 0.7f);
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new RadialGradient(cx, cy, Math.max(w, h) * 0.7f, 0xFF3A0000, 0xFF000000, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            // head
            float hw = S * 0.46f, hh = S * 0.68f;
            RectF head = new RectF(cx - hw, cy - hh, cx + hw, cy + hh * 0.95f);
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new RadialGradient(cx, cy - hh * 0.2f, hh * 1.1f, new int[]{0xFFD9D6C4, 0xFF9A988A, 0xFF3C3A34}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
            Path hp = new Path();
            hp.moveTo(cx, head.top);
            hp.cubicTo(cx + hw * 1.15f, head.top, cx + hw * 1.05f, cy + hh * 0.35f, cx + hw * 0.45f, head.bottom);
            hp.quadTo(cx, head.bottom + hh * 0.12f, cx - hw * 0.45f, head.bottom);
            hp.cubicTo(cx - hw * 1.05f, cy + hh * 0.35f, cx - hw * 1.15f, head.top, cx, head.top);
            c.drawPath(hp, p);
            p.setShader(null);
            // veins / cracks
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int k = 0; k < 26; k++) {
                float x = cx + (r.nextFloat() - 0.5f) * hw * 1.6f, y = cy + (r.nextFloat() - 0.6f) * hh * 1.5f;
                p.setColor(r.nextBoolean() ? 0x804A0A0A : 0x70202020);
                p.setStrokeWidth(Ui.dpf(0.8f + r.nextFloat() * 1.5f));
                float a = r.nextFloat() * 6.28f;
                for (int sgm = 0; sgm < 6; sgm++) {
                    float l = Ui.dpf(8 + r.nextFloat() * 18);
                    a += (r.nextFloat() - 0.5f) * 1.2f;
                    float nx = x + (float) Math.cos(a) * l, ny = y + (float) Math.sin(a) * l;
                    c.drawLine(x, y, nx, ny, p);
                    x = nx; y = ny;
                }
            }
            p.setStyle(Paint.Style.FILL);
            // eye sockets + eyes
            for (int side = -1; side <= 1; side += 2) {
                float ex = cx + side * hw * 0.42f, ey = cy - hh * 0.2f;
                p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                p.setShader(new RadialGradient(ex, ey, hw * 0.48f, 0xFF000000, 0x00000000, Shader.TileMode.CLAMP));
                c.drawCircle(ex, ey, hw * 0.48f, p);
                p.setShader(null);
                c.save();
                c.rotate(side * -14, ex, ey);
                p.setColor(0xFF050000);
                c.drawOval(new RectF(ex - hw * 0.26f, ey - hh * 0.13f, ex + hw * 0.26f, ey + hh * 0.15f), p);
                c.restore();
                // drip
                p.setColor(0xEE080000);
                for (int k = 0; k < 3; k++) {
                    float dx = ex + (r.nextFloat() - 0.5f) * hw * 0.3f, len = hh * (0.15f + r.nextFloat() * 0.35f);
                    c.drawRoundRect(new RectF(dx - Ui.dpf(3), ey, dx + Ui.dpf(3), ey + len), Ui.dpf(3), Ui.dpf(3), p);
                }
                // glowing pupils
                p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                p.setShader(new RadialGradient(ex, ey + hh * 0.02f, hw * 0.08f, new int[]{0xFFFFFFFF, 0xFFFF1010, 0x00FF0000}, new float[]{0, 0.35f, 1}, Shader.TileMode.CLAMP));
                c.drawCircle(ex, ey + hh * 0.02f, hw * 0.08f, p);
                p.setShader(null);
            }
            // nose slits
            p.setColor(0xFF1A0E0E);
            c.drawOval(new RectF(cx - hw * 0.12f, cy + hh * 0.05f, cx - hw * 0.03f, cy + hh * 0.13f), p);
            c.drawOval(new RectF(cx + hw * 0.03f, cy + hh * 0.05f, cx + hw * 0.12f, cy + hh * 0.13f), p);
            // gaping mouth
            RectF mouth = new RectF(cx - hw * 0.42f, cy + hh * 0.2f, cx + hw * 0.42f, cy + hh * 0.85f);
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new RadialGradient(cx, mouth.centerY(), mouth.height() * 0.6f, new int[]{0xFF000000, 0xFF2A0000, 0xFF5A0505}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
            c.drawOval(mouth, p);
            p.setShader(null);
            // teeth
            p.setColor(0xFFE0D7A8);
            int teeth = 9;
            for (int k = 0; k < teeth; k++) {
                float t0 = (k + 0.5f) / teeth;
                float x = Ui.lerp(mouth.left + mouth.width() * 0.12f, mouth.right - mouth.width() * 0.12f, t0);
                float ang = (float) Math.acos(Ui.clamp((x - cx) / (mouth.width() / 2), -1, 1));
                float yTop = mouth.centerY() - (float) Math.sin(ang) * mouth.height() / 2;
                float yBot = mouth.centerY() + (float) Math.sin(ang) * mouth.height() / 2;
                float tw = mouth.width() / teeth * 0.45f, tl = mouth.height() * (0.12f + r.nextFloat() * 0.12f);
                Path tp = new Path();
                tp.moveTo(x - tw, yTop - Ui.dpf(2));
                tp.lineTo(x + tw, yTop - Ui.dpf(2));
                tp.lineTo(x + (r.nextFloat() - 0.5f) * tw, yTop + tl);
                tp.close();
                c.drawPath(tp, p);
                tp.reset();
                tp.moveTo(x - tw, yBot + Ui.dpf(2));
                tp.lineTo(x + tw, yBot + Ui.dpf(2));
                tp.lineTo(x + (r.nextFloat() - 0.5f) * tw, yBot - tl * 0.8f);
                tp.close();
                c.drawPath(tp, p);
            }
            // vignette
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new RadialGradient(cx, cy, Math.max(w, h) * 0.62f, new int[]{0x00000000, 0x00000000, 0xEE000000}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            return b;
        }
    }
}

/** "Loading cute puppies..." then BOO. */
final class FakeLoadingScreen extends Screen {
    private final Runnable boo = new Runnable() {
        @Override public void run() { act.replace(new ScareScreen(1)); }
    };

    @Override View build() {
        LinearLayout col = Ui.col(act);
        col.setGravity(Gravity.CENTER);
        col.setBackgroundColor(0xFFFFF0F5);
        TextView e = Ui.text(act, "🐶🐕🐩", 64, Color.BLACK, false);
        e.setGravity(Gravity.CENTER);
        col.addView(e);
        TextView t = Ui.text(act, "Loading the cutest puppy\nin the world...", 24, 0xFFAD1457, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(20), 0, Ui.dp(20));
        col.addView(t);
        android.widget.ProgressBar pb = new android.widget.ProgressBar(act);
        col.addView(pb);
        TextView s = Ui.text(act, "Look closely, it's really small! 🔍", 16, 0xFF880E4F, false);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, Ui.dp(20), 0, 0);
        col.addView(s);
        return col;
    }

    @Override void onResume() { act.handler.postDelayed(boo, 3500 + Ui.rnd.nextInt(2500)); }

    @Override void onPause() { act.handler.removeCallbacks(boo); }
}

/** A calm breathing exercise. It is not a calm breathing exercise. */
final class ZenTrapScreen extends Screen {
    private final Runnable boo = new Runnable() {
        @Override public void run() { act.push(new ScareScreen(2)); }
    };

    @Override boolean fullscreen() { return true; }

    @Override View build() {
        return new View(act) {
            final long t0 = System.nanoTime();
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            final Paint tp = Ui.textPaint(0xFFFFFFFF, 22, false);
            final Paint ts = Ui.textPaint(0xAAFFFFFF, 15, false);

            @Override protected void onDraw(Canvas c) {
                float t = (System.nanoTime() - t0) / 1e9f, w = getWidth(), h = getHeight();
                float hue = 180 + 30 * (float) Math.sin(t * 0.3);
                int c1 = Color.HSVToColor(new float[]{hue, 0.45f, 0.55f}), c2 = Color.HSVToColor(new float[]{hue + 40, 0.5f, 0.25f});
                p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                p.setShader(new LinearGradient(0, 0, 0, h, c1, c2, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, p);
                p.setShader(null);
                float breath = 0.5f + 0.5f * (float) Math.sin(t * Math.PI * 2 / 8);
                p.setColor(0x33FFFFFF);
                c.drawCircle(w / 2, h / 2, Ui.dpf(60) + breath * Ui.dpf(70), p);
                p.setColor(0x55FFFFFF);
                c.drawCircle(w / 2, h / 2, Ui.dpf(40) + breath * Ui.dpf(40), p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(w / 2, h / 2, Ui.dpf(5), p);
                c.drawText(((int) (t / 4)) % 2 == 0 ? "Breathe in..." : "Breathe out...", w / 2, h * 0.2f, tp);
                c.drawText("Stare at the dot. Relax. Get closer.", w / 2, h * 0.8f, ts);
                c.drawText("Turn the volume up for calming sounds 🎵", w / 2, h * 0.8f + Ui.dpf(24), ts);
                postInvalidateOnAnimation();
            }
        };
    }

    @Override void onResume() { act.handler.postDelayed(boo, 8000 + Ui.rnd.nextInt(6000)); }

    @Override void onPause() { act.handler.removeCallbacks(boo); }
}

/** Steady-hand maze. Levels 1 and 2 are honest. Level 3 is a trap. */
final class MazeScreen extends Screen {
    @Override boolean fullscreen() { return true; }

    @Override View build() { return new MazeView(act, this); }

    static final class MazeView extends View {
        static final float[][][] LEVELS = {
            {{0.15f, 0.85f}, {0.15f, 0.55f}, {0.5f, 0.55f}, {0.5f, 0.28f}, {0.85f, 0.28f}},
            {{0.12f, 0.88f}, {0.88f, 0.88f}, {0.88f, 0.7f}, {0.12f, 0.7f}, {0.12f, 0.5f}, {0.88f, 0.5f}, {0.88f, 0.32f}, {0.3f, 0.32f}, {0.3f, 0.16f}, {0.85f, 0.16f}},
            {{0.1f, 0.9f}, {0.5f, 0.9f}, {0.5f, 0.78f}, {0.9f, 0.78f}, {0.9f, 0.64f}, {0.15f, 0.64f}, {0.15f, 0.5f}, {0.7f, 0.5f}, {0.7f, 0.38f}, {0.25f, 0.38f}, {0.25f, 0.24f}, {0.9f, 0.24f}, {0.9f, 0.12f}, {0.5f, 0.12f}},
        };
        static final float[] WIDTH = {0.13f, 0.075f, 0.04f};

        private final MazeScreen screen;
        private int level;
        private boolean tracing, scared;
        private float bxp, byp;
        private String msg = "Put your finger on the green dot";
        private float flash;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint path = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(0xFFFFFFFF, 20, true);
        private final Paint ts = Ui.textPaint(0xBBFFFFFF, 14, false);
        private final Path pth = new Path();

        MazeView(Context c, MazeScreen s) {
            super(c);
            screen = s;
        }

        private float px(float[] pt) { return pt[0] * getWidth(); }

        private float py(float[] pt) { return Ui.lerp(getHeight() * 0.12f, getHeight() * 0.95f, pt[1]); }

        private float hw() { return WIDTH[level] * getWidth() / 2; }

        /** Distance from (x,y) to the maze path, plus how far along the path the nearest point is (segment index + t). */
        private float[] near(float x, float y) {
            float[][] L = LEVELS[level];
            float best = Float.MAX_VALUE, along = 0;
            for (int i = 0; i < L.length - 1; i++) {
                float ax = px(L[i]), ay = py(L[i]), bx = px(L[i + 1]), by = py(L[i + 1]);
                float dx = bx - ax, dy = by - ay, l2 = dx * dx + dy * dy;
                float t = l2 == 0 ? 0 : Ui.clamp(((x - ax) * dx + (y - ay) * dy) / l2, 0, 1);
                float qx = ax + dx * t - x, qy = ay + dy * t - y, dd = (float) Math.sqrt(qx * qx + qy * qy);
                if (dd < best) { best = dd; along = i + t; }
            }
            return new float[]{best, along};
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (scared) return true;
            float[][] L = LEVELS[level];
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    float dx = x - px(L[0]), dy = y - py(L[0]);
                    if (Math.hypot(dx, dy) < Math.max(hw() * 1.6f, Ui.dpf(22))) {
                        tracing = true;
                        msg = "Don't touch the walls...";
                        Sfx.play("tick");
                    }
                    bxp = x; byp = y;
                    return true;
                }
                case MotionEvent.ACTION_MOVE:
                    if (!tracing) return true;
                    bxp = x; byp = y;
                    float[] n = near(x, y);
                    if (n[0] > hw()) {
                        tracing = false;
                        flash = 1;
                        msg = "Oops! Back to the green dot";
                        Sfx.play("buzz");
                        Fx.buzz(120);
                    } else if (level == 2 && n[1] > 6.4f) {
                        scared = true;
                        screen.act.push(new ScareScreen(2));
                    } else {
                        float[] end = L[L.length - 1];
                        if (Math.hypot(x - px(end), y - py(end)) < Math.max(hw(), Ui.dpf(14))) {
                            tracing = false;
                            level++;
                            Sfx.play("ding");
                            msg = level == 2 ? "Final level! Total concentration. Get close to the screen." : "Nice! Level " + (level + 1) + ", it gets narrower";
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (tracing) { tracing = false; msg = "Keep your finger down! Back to the green dot"; }
                    return true;
            }
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            c.drawColor(flash > 0 ? Color.rgb((int) (120 * flash), 0, 0) : 0xFF0D1B2A);
            if (flash > 0) flash = Math.max(0, flash - 0.05f);
            float[][] L = LEVELS[level];
            pth.reset();
            pth.moveTo(px(L[0]), py(L[0]));
            for (int i = 1; i < L.length; i++) pth.lineTo(px(L[i]), py(L[i]));
            path.setStyle(Paint.Style.STROKE);
            path.setStrokeJoin(Paint.Join.ROUND);
            path.setStrokeCap(Paint.Cap.ROUND);
            path.setColor(0xFF4FC3F7);
            path.setStrokeWidth(hw() * 2 + Ui.dpf(4));
            c.drawPath(pth, path);
            path.setColor(0xFFE1F5FE);
            path.setStrokeWidth(hw() * 2);
            c.drawPath(pth, path);
            p.setColor(0xFF43A047);
            c.drawCircle(px(L[0]), py(L[0]), Math.max(hw(), Ui.dpf(10)), p);
            p.setColor(0xFFE53935);
            float[] end = L[L.length - 1];
            float s = Math.max(hw(), Ui.dpf(10));
            c.drawRect(px(end) - s, py(end) - s, px(end) + s, py(end) + s, p);
            if (tracing) {
                p.setColor(0xFF1565C0);
                c.drawCircle(bxp, byp, Math.max(hw() * 0.6f, Ui.dpf(5)), p);
            }
            c.drawText("LEVEL " + (level + 1) + " / 3", w / 2f, Ui.dpf(40), tp);
            c.drawText(msg, w / 2f, Ui.dpf(66), ts);
            postInvalidateOnAnimation();
        }
    }
}
