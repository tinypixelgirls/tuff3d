package com.beerme.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.SparseArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/** Spin the bottle: fling it with your finger or hit SPIN. */
final class BottleScreen extends Screen {
    private BottleView bottle;

    @Override View build() {
        bottle = new BottleView(act);
        FrameLayout f = new FrameLayout(act);
        f.addView(bottle);
        TextView spin = Ui.button(act, "🍾 SPIN!", 0xFF2E7D32, new View.OnClickListener() {
            @Override public void onClick(View v) { bottle.spin((Ui.rnd.nextBoolean() ? 1 : -1) * (14 + Ui.rnd.nextFloat() * 12)); }
        });
        FrameLayout.LayoutParams lp = Ui.frame(Ui.dp(200), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = Ui.dp(20);
        f.addView(spin, lp);
        return Ui.page(act, "🍾 Spin the Bottle", 0xFF66BB6A, f);
    }

    static final class BottleView extends View {
        private float angle, omega, lastA, dragVel, tickAcc;
        private long lastT, lastNs, lastTick;
        private boolean dragging, settled = true;
        private String result = "Put the phone in the middle.\nFling the bottle or hit SPIN!";
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(Ui.CREAM, 19, true);
        private final Paint label = Ui.textPaint(0xFF7A1F00, 14, true);
        private final Path path = new Path();
        private final RectF rf = new RectF();

        BottleView(Context c) { super(c); }

        void spin(float w) {
            omega = w;
            settled = false;
            result = "Spinning...";
            Sfx.play("whoosh");
        }

        private float cx() { return getWidth() / 2f; }

        private float cy() { return getHeight() * 0.46f; }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float a = (float) Math.atan2(e.getY() - cy(), e.getX() - cx());
            long now = System.nanoTime();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragging = true;
                    omega = 0;
                    lastA = a;
                    lastT = now;
                    dragVel = 0;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float da = a - lastA;
                    if (da > Math.PI) da -= 2 * Math.PI;
                    if (da < -Math.PI) da += 2 * Math.PI;
                    angle += da;
                    float dt = Math.max(1e-3f, (now - lastT) / 1e9f);
                    dragVel = dragVel * 0.5f + (da / dt) * 0.5f;
                    lastA = a;
                    lastT = now;
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    if (Math.abs(dragVel) > 3) spin(Math.signum(dragVel) * Math.min(40, Math.abs(dragVel) * 1.1f + 6));
                    else if (Math.abs(dragVel) < 0.5f && e.getActionMasked() == MotionEvent.ACTION_UP)
                        spin((Ui.rnd.nextBoolean() ? 1 : -1) * (14 + Ui.rnd.nextFloat() * 12));
                    return true;
            }
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (now - lastNs) / 1e9f);
            lastNs = now;
            if (!dragging && !settled) {
                float s = Math.signum(omega);
                omega *= (float) Math.exp(-0.45f * dt);
                omega -= s * 0.9f * dt;
                if (Math.signum(omega) != s || Math.abs(omega) < 0.12f) {
                    omega = 0;
                    settled = true;
                    result = "Whoever it points at\n" + Ui.pick(Content.BOTTLE);
                    Sfx.play("clink");
                    Fx.buzz(80);
                }
                angle += omega * dt;
                tickAcc += Math.abs(omega) * dt;
                if (tickAcc > Math.PI / 6) {
                    tickAcc = 0;
                    long ms = System.currentTimeMillis();
                    if (ms - lastTick > 45) { Sfx.play("tick", Math.min(1, 0.3f + Math.abs(omega) / 20), 1); lastTick = ms; }
                }
            }
            int w = getWidth(), h = getHeight();
            float cx = cx(), cy = cy(), R = Math.min(w, h) * 0.46f;
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new RadialGradient(cx, cy, R * 1.05f, new int[]{0xFF2E5E2A, 0xFF1C3D1A, 0xFF5D3A1A}, new float[]{0, 0.9f, 0.92f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R * 1.05f, p);
            p.setShader(null);
            p.setColor(0x22FFFFFF);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                c.drawCircle(cx + (float) Math.cos(a) * R * 0.9f, cy + (float) Math.sin(a) * R * 0.9f, Ui.dpf(4), p);
            }
            c.save();
            c.translate(cx, cy);
            c.rotate((float) Math.toDegrees(angle));
            drawBottle(c, R * 1.25f);
            c.restore();
            Ui.drawWrapped(c, result, cx, cy + R + Ui.dpf(48), w * 0.9f, tp);
            postInvalidateOnAnimation();
        }

        private void drawBottle(Canvas c, float L) {
            float bw = L * 0.13f, nw = L * 0.05f;
            path.reset();
            path.moveTo(-bw, L * 0.42f);
            path.lineTo(-bw, -L * 0.02f);
            path.cubicTo(-bw, -L * 0.14f, -nw, -L * 0.16f, -nw, -L * 0.26f);
            path.lineTo(-nw, -L * 0.42f);
            path.lineTo(nw, -L * 0.42f);
            path.lineTo(nw, -L * 0.26f);
            path.cubicTo(nw, -L * 0.16f, bw, -L * 0.14f, bw, -L * 0.02f);
            path.lineTo(bw, L * 0.42f);
            path.close();
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new LinearGradient(-bw, 0, bw, 0, new int[]{0xFF0E3B14, 0xFF2E8B3A, 0xFF135A1E, 0xFF0A2C0F}, new float[]{0, 0.3f, 0.7f, 1}, Shader.TileMode.CLAMP));
            p.setShadowLayer(0, 0, 0, 0);
            c.drawPath(path, p);
            p.setShader(null);
            p.setColor(0x55FFFFFF);
            rf.set(-bw * 0.7f, -L * 0.0f, -bw * 0.45f, L * 0.38f);
            c.drawRoundRect(rf, bw, bw, p);
            p.setColor(0xFFFFE9B0);
            rf.set(-bw, L * 0.08f, bw, L * 0.3f);
            c.drawRect(rf, p);
            p.setColor(0xFFC62828);
            c.drawRect(-bw, L * 0.08f, bw, L * 0.1f, p);
            c.drawRect(-bw, L * 0.28f, bw, L * 0.3f, p);
            c.save();
            c.rotate(90);
            label.setTextSize(bw * 0.75f);
            c.drawText("BEER", L * 0.19f, bw * 0.28f, label);
            c.restore();
            p.setColor(0xFFFFC107);
            rf.set(-nw * 1.25f, -L * 0.47f, nw * 1.25f, -L * 0.41f);
            c.drawRoundRect(rf, Ui.dpf(3), Ui.dpf(3), p);
            p.setColor(0xFFFF5252);
            path.reset();
            path.moveTo(0, -L * 0.56f);
            path.lineTo(-nw * 1.3f, -L * 0.49f);
            path.lineTo(nw * 1.3f, -L * 0.49f);
            path.close();
            c.drawPath(path, p);
        }
    }
}

/** Everyone puts a finger on the screen; the phone picks a victim. */
final class FingerScreen extends Screen {
    @Override boolean fullscreen() { return true; }

    @Override View build() { return new FingerView(act); }

    static final class FingerView extends View {
        static final int[] COLORS = {0xFFFF5252, 0xFF40C4FF, 0xFF69F0AE, 0xFFFFD740, 0xFFE040FB, 0xFFFF6E40, 0xFF18FFFF, 0xFFB2FF59, 0xFFFF4081, 0xFF7C4DFF};
        private final SparseArray<float[]> fingers = new SparseArray<>();
        private final SparseArray<Integer> colors = new SparseArray<>();
        private int nextColor, winner = -1;
        private long stableSince, chosenAt, lastBeat;
        private String task = "";
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(0xFFFFFFFF, 24, true);
        private final Paint ts = Ui.textPaint(0xAAFFFFFF, 15, false);

        FingerView(Context c) { super(c); setBackgroundColor(0xFF0E0E14); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (winner >= 0) {
                if (a == MotionEvent.ACTION_UP) { fingers.clear(); colors.clear(); winner = -1; stableSince = 0; }
                else if (a == MotionEvent.ACTION_MOVE) update(e);
                return true;
            }
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex(), id = e.getPointerId(i);
                fingers.put(id, new float[]{e.getX(i), e.getY(i)});
                colors.put(id, COLORS[nextColor++ % COLORS.length]);
                stableSince = System.currentTimeMillis();
                Sfx.play("tock", 0.7f, 1 + fingers.size() * 0.08f);
            } else if (a == MotionEvent.ACTION_POINTER_UP || a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (a == MotionEvent.ACTION_CANCEL) fingers.clear();
                else fingers.remove(e.getPointerId(e.getActionIndex()));
                stableSince = System.currentTimeMillis();
            } else if (a == MotionEvent.ACTION_MOVE) update(e);
            return true;
        }

        private void update(MotionEvent e) {
            for (int i = 0; i < e.getPointerCount(); i++) {
                float[] f = fingers.get(e.getPointerId(i));
                if (f != null) { f[0] = e.getX(i); f[1] = e.getY(i); }
            }
        }

        @Override protected void onDraw(Canvas c) {
            long now = System.currentTimeMillis();
            int w = getWidth(), h = getHeight();
            float R = Ui.dpf(48);
            if (winner < 0 && fingers.size() >= 2) {
                long held = now - stableSince;
                if (held > 3000) {
                    winner = fingers.keyAt(Ui.rnd.nextInt(fingers.size()));
                    chosenAt = now;
                    task = Ui.pick(Content.FINGER);
                    Sfx.play("ding");
                    Fx.buzz(300);
                } else if (now - lastBeat > 500 - held / 10) {
                    lastBeat = now;
                    Sfx.play("tick", 0.8f, 1 + held / 3000f);
                }
            }
            if (winner >= 0) {
                float[] f = fingers.get(winner);
                Integer col = colors.get(winner);
                if (f != null && col != null) {
                    float grow = Math.min(1, (now - chosenAt) / 600f);
                    p.setColor(col);
                    c.drawCircle(f[0], f[1], R + grow * (float) Math.hypot(w, h), p);
                    p.setColor(0xFF000000);
                    c.drawCircle(f[0], f[1], R * 0.8f, p);
                    p.setColor(col);
                    c.drawCircle(f[0], f[1], R * 0.6f, p);
                    if (grow >= 1) {
                        tp.setColor(Ui.isLight(col) ? 0xFF111111 : 0xFFFFFFFF);
                        Ui.drawWrapped(c, "YOU " + task, w / 2f, f[1] > h / 2 ? h * 0.25f : h * 0.75f, w * 0.85f, tp);
                        tp.setColor(0xFFFFFFFF);
                    }
                }
            } else {
                for (int i = 0; i < fingers.size(); i++) {
                    float[] f = fingers.valueAt(i);
                    int col = colors.get(fingers.keyAt(i), 0xFFFFFFFF);
                    float pulse = 1 + 0.12f * (float) Math.sin(now / 120.0 + i);
                    p.setColor(Ui.withAlpha(col, 90));
                    c.drawCircle(f[0], f[1], R * 1.5f * pulse, p);
                    p.setColor(col);
                    c.drawCircle(f[0], f[1], R * pulse, p);
                }
                if (fingers.size() < 2) {
                    c.drawText("👆 Finger Roulette", w / 2f, h * 0.4f, tp);
                    c.drawText("Everyone put a finger on the screen", w / 2f, h * 0.4f + Ui.dpf(34), ts);
                    c.drawText("and hold still. The phone picks a victim.", w / 2f, h * 0.4f + Ui.dpf(56), ts);
                    c.drawText("(Back button to exit)", w / 2f, h - Ui.dpf(40), ts);
                } else {
                    long left = 3000 - (now - stableSince);
                    c.drawText(left > 2000 ? "3..." : left > 1000 ? "2..." : "1...", w / 2f, Ui.dpf(60), tp);
                }
            }
            postInvalidateOnAnimation();
        }
    }
}

/** A ticking bomb you pass around. It goes off at a random moment. */
final class BombScreen extends Screen {
    private BombView bomb;

    @Override View build() {
        bomb = new BombView(act);
        return Ui.page(act, "💣 Hot Potato Bomb", 0xFFFF7043, bomb);
    }

    @Override void onPause() { bomb.state = 0; }

    static final class BombView extends View {
        int state; // 0 idle, 1 burning, 2 boom
        private float elapsed, fuseAt, nextTick, flash, boomAge;
        private long lastNs;
        private String punishment = "";
        private final Random rnd = new Random();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(Ui.CREAM, 24, true);
        private final Paint ts = Ui.textPaint(Ui.MUTED, 16, false);
        private final Path path = new Path();
        private static final int NP = 120;
        private final float[] sx = new float[NP], sy = new float[NP], svx = new float[NP], svy = new float[NP], sl = new float[NP];
        private final int[] sc = new int[NP];

        BombView(Context c) { super(c); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
            if (state == 0) {
                state = 1;
                elapsed = 0;
                fuseAt = 12 + rnd.nextFloat() * 33;
                nextTick = 0;
                Sfx.play("pssht", 0.7f, 0.8f);
            } else if (state == 2 && boomAge > 1.2f) {
                state = 0;
            }
            return true;
        }

        private void burst(float x, float y, int n, float speed, int[] cols) {
            for (int k = 0; k < n; k++) {
                for (int i = 0; i < NP; i++) {
                    if (sl[i] > 0) continue;
                    double a = rnd.nextDouble() * Math.PI * 2;
                    float s = speed * (0.3f + rnd.nextFloat());
                    sx[i] = x; sy[i] = y;
                    svx[i] = (float) Math.cos(a) * s;
                    svy[i] = (float) Math.sin(a) * s;
                    sl[i] = 0.3f + rnd.nextFloat() * 0.9f;
                    sc[i] = cols[rnd.nextInt(cols.length)];
                    break;
                }
            }
        }

        @Override protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (now - lastNs) / 1e9f);
            lastNs = now;
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h * 0.5f, R = Math.min(w, h) * 0.24f;
            float fuseFrac = state == 1 ? Math.max(0.08f, 1 - elapsed / 50f) : (state == 0 ? 1 : 0);
            float fx = cx + R * 0.45f, fy = cy - R * 0.95f;
            float tipX = fx + R * 0.55f * fuseFrac, tipY = fy - R * 0.55f * fuseFrac + (float) Math.sin(fuseFrac * 9) * R * 0.08f;

            if (state == 1) {
                elapsed += dt;
                nextTick -= dt;
                if (nextTick <= 0) {
                    Sfx.play("tick", 1, 1);
                    nextTick = Math.max(0.16f, 0.8f - elapsed * 0.02f);
                    if (elapsed > 15) Fx.buzz(30);
                }
                burst(tipX, tipY, 2, Ui.dpf(160), new int[]{0xFFFFEB3B, 0xFFFF9800, 0xFFFFFFFF});
                if (elapsed >= fuseAt) {
                    state = 2;
                    boomAge = 0;
                    flash = 1;
                    punishment = Ui.pick(Content.BOMB);
                    Sfx.play("boom");
                    Fx.pattern(new long[]{0, 700, 100, 300}, -1);
                    burst(cx, cy, NP, Ui.dpf(900), new int[]{0xFFFFEB3B, 0xFFFF9800, 0xFFFF3D00, 0xFF795548, 0xFFFFFFFF});
                }
            }
            if (state == 2) boomAge += dt;

            float danger = state == 1 ? Math.min(1, elapsed / 40f) : 0;
            float pulse = state == 1 ? (float) (0.5 + 0.5 * Math.sin(elapsed * (4 + elapsed * 0.4))) : 0;
            c.drawColor(Color.rgb((int) (21 + 90 * danger * pulse), 16, 11));

            float shake = state == 1 ? Ui.dpf(1 + 5 * danger) : (state == 2 && boomAge < 0.6f ? Ui.dpf(25) * (0.6f - boomAge) : 0);
            c.save();
            c.translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake);
            if (state != 2) {
                // fuse
                stroke.setStyle(Paint.Style.STROKE);
                stroke.setStrokeCap(Paint.Cap.ROUND);
                stroke.setStrokeWidth(Ui.dpf(6));
                stroke.setColor(0xFFD7B98E);
                path.reset();
                path.moveTo(fx, fy);
                path.quadTo((fx + tipX) / 2 + R * 0.15f, (fy + tipY) / 2, tipX, tipY);
                c.drawPath(path, stroke);
                // bomb body
                p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                p.setShader(new RadialGradient(cx - R * 0.35f, cy - R * 0.35f, R * 1.4f, 0xFF5A5A66, 0xFF0A0A0E, Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, R, p);
                p.setShader(null);
                p.setColor(0xFF2A2A32);
                c.save();
                c.rotate(35, fx, fy);
                c.drawRoundRect(new RectF(fx - R * 0.2f, fy - R * 0.12f, fx + R * 0.2f, fy + R * 0.18f), Ui.dpf(4), Ui.dpf(4), p);
                c.restore();
                p.setColor(0x66FFFFFF);
                c.drawCircle(cx - R * 0.4f, cy - R * 0.4f, R * 0.14f, p);
                // face
                p.setColor(0xFFFFFFFF);
                float eyeY = cy - R * 0.05f;
                c.drawCircle(cx - R * 0.3f, eyeY, R * 0.14f, p);
                c.drawCircle(cx + R * 0.3f, eyeY, R * 0.14f, p);
                p.setColor(0xFF000000);
                float look = state == 1 ? (float) Math.sin(elapsed * 6) * R * 0.05f : 0;
                c.drawCircle(cx - R * 0.3f + look, eyeY, R * 0.07f, p);
                c.drawCircle(cx + R * 0.3f + look, eyeY, R * 0.07f, p);
                stroke.setColor(0xFFFFFFFF);
                stroke.setStrokeWidth(Ui.dpf(4));
                RectF m = new RectF(cx - R * 0.3f, cy + R * 0.1f, cx + R * 0.3f, cy + R * 0.5f);
                if (state == 1 && danger > 0.4f) c.drawOval(new RectF(cx - R * 0.12f, cy + R * 0.25f, cx + R * 0.12f, cy + R * 0.5f), stroke);
                else c.drawArc(m, 20, 140, false, stroke);
            }
            c.restore();

            for (int i = 0; i < NP; i++) {
                if (sl[i] <= 0) continue;
                sl[i] -= dt;
                svy[i] += Ui.dpf(500) * dt;
                sx[i] += svx[i] * dt;
                sy[i] += svy[i] * dt;
                p.setColor(sc[i]);
                p.setAlpha((int) (255 * Math.min(1, sl[i] * 2)));
                c.drawCircle(sx[i], sy[i], Ui.dpf(state == 2 ? 6 : 2.5f), p);
            }
            p.setAlpha(255);

            if (state == 0) {
                c.drawText("Tap to light the fuse,", cx, h * 0.12f, tp);
                c.drawText("then PASS THE PHONE!", cx, h * 0.12f + Ui.dpf(32), tp);
                c.drawText("Whoever's holding it when it blows... loses.", cx, h * 0.88f, ts);
            } else if (state == 1) {
                tp.setTextSize(Ui.dpf(30 + 6 * pulse));
                c.drawText("PASS IT! PASS IT!", cx + (rnd.nextFloat() - 0.5f) * shake, h * 0.14f, tp);
                tp.setTextSize(Ui.dpf(24));
            } else {
                c.drawText("💥 BOOM! 💥", cx, h * 0.4f, tp);
                Ui.drawWrapped(c, punishment, cx, h * 0.52f, w * 0.85f, tp);
                if (boomAge > 1.2f) c.drawText("Tap to play again", cx, h * 0.88f, ts);
            }
            if (flash > 0) {
                p.setColor(Color.argb((int) (255 * flash), 255, 240, 200));
                c.drawRect(0, 0, w, h, p);
                flash = Math.max(0, flash - dt * 2.5f);
            }
            postInvalidateOnAnimation();
        }
    }
}

/** King's Cup: a shuffled deck with the classic rules. */
final class KingsScreen extends Screen {
    private final ArrayList<Integer> deck = new ArrayList<>();
    private int kings;
    private CardView card;
    private TextView rule, desc, status;

    @Override View build() {
        LinearLayout col = Ui.col(act);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(16), 0, Ui.dp(16), Ui.dp(16));
        status = Ui.text(act, "", 15, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        col.addView(status);
        card = new CardView(act);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { draw(); }
        });
        col.addView(card, Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1, 8));
        rule = Ui.text(act, "Tap the deck to draw", 28, Ui.AMBER, true);
        rule.setGravity(Gravity.CENTER);
        col.addView(rule);
        desc = Ui.text(act, "Put a big empty cup in the middle: the King's Cup. 👑", 17, Ui.CREAM, false);
        desc.setGravity(Gravity.CENTER);
        desc.setMinLines(3);
        desc.setPadding(0, Ui.dp(6), 0, Ui.dp(10));
        col.addView(desc);
        col.addView(Ui.button(act, "🔄 New Deck", 0xFF5D4037, new View.OnClickListener() {
            @Override public void onClick(View v) { shuffle(); }
        }), Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0));
        shuffle();
        return Ui.page(act, "👑 King's Cup", 0xFFFFD54F, col);
    }

    private void shuffle() {
        deck.clear();
        for (int i = 0; i < 52; i++) deck.add(i);
        Collections.shuffle(deck);
        kings = 0;
        card.show(-1);
        rule.setText("Tap the deck to draw");
        desc.setText("Put a big empty cup in the middle: the King's Cup. 👑");
        status.setText("52 cards left · Kings: 0/4");
        Sfx.play("whoosh");
    }

    private void draw() {
        if (deck.isEmpty()) { shuffle(); return; }
        int c = deck.remove(deck.size() - 1);
        int rank = c % 13;
        card.show(c);
        Sfx.play("whoosh", 0.7f, 1.3f);
        String[] r = Content.KINGS[rank];
        if (rank == 12) {
            kings++;
            if (kings == 4) {
                rule.setText("👑 LAST KING! 👑");
                desc.setText("You drew the 4th King. DRINK THE ENTIRE KING'S CUP. Good luck. 🍺💀");
                Sfx.play("dun");
                Fx.buzz(400);
            } else {
                rule.setText(r[0]);
                desc.setText(r[1] + " (" + (4 - kings) + " Kings left)");
                Sfx.play("ding");
            }
        } else {
            rule.setText(r[0]);
            desc.setText(r[1]);
        }
        status.setText(deck.size() + " cards left · Kings: " + kings + "/4");
    }

    static final class CardView extends View {
        private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
        private static final String[] SUITS = {"♠", "♥", "♦", "♣"};
        private int card = -1, prev = -1;
        private long flipStart;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(0xFF000000, 30, true);
        private final RectF r = new RectF();

        CardView(Context c) { super(c); }

        void show(int c) {
            prev = card;
            card = c;
            flipStart = System.currentTimeMillis();
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float ch = Math.min(h * 0.95f, w * 0.62f * 1.4f), cw = ch / 1.4f;
            float t = Math.min(1, (System.currentTimeMillis() - flipStart) / 350f);
            float sx = Math.abs((float) Math.cos(t * Math.PI));
            int shown = t < 0.5f ? prev : card;
            c.save();
            c.translate(w / 2f, h / 2f);
            c.scale(Math.max(0.02f, sx), 1);
            r.set(-cw / 2, -ch / 2, cw / 2, ch / 2);
            if (shown < 0) {
                p.setColor(0xFFB71C1C);
                c.drawRoundRect(r, Ui.dpf(16), Ui.dpf(16), p);
                p.setColor(0x33FFFFFF);
                for (float y = -ch / 2 + Ui.dpf(14); y < ch / 2 - Ui.dpf(10); y += Ui.dpf(14))
                    for (float x = -cw / 2 + Ui.dpf(14); x < cw / 2 - Ui.dpf(10); x += Ui.dpf(14))
                        c.drawCircle(x, y, Ui.dpf(4), p);
                tp.setColor(0xFFFFFFFF);
                tp.setTextSize(cw * 0.3f);
                c.drawText("🍺", 0, cw * 0.1f, tp);
            } else {
                p.setColor(0xFFFFFDF7);
                c.drawRoundRect(r, Ui.dpf(16), Ui.dpf(16), p);
                int suit = shown / 13, rank = shown % 13;
                tp.setColor(suit == 1 || suit == 2 ? 0xFFD32F2F : 0xFF111111);
                tp.setTextSize(cw * 0.16f);
                c.drawText(RANKS[rank], -cw / 2 + cw * 0.13f, -ch / 2 + cw * 0.2f, tp);
                c.drawText(SUITS[suit], -cw / 2 + cw * 0.13f, -ch / 2 + cw * 0.36f, tp);
                c.save();
                c.rotate(180);
                c.drawText(RANKS[rank], -cw / 2 + cw * 0.13f, -ch / 2 + cw * 0.2f, tp);
                c.drawText(SUITS[suit], -cw / 2 + cw * 0.13f, -ch / 2 + cw * 0.36f, tp);
                c.restore();
                tp.setTextSize(cw * (rank == 12 ? 0.42f : 0.5f));
                c.drawText(rank == 12 ? "👑" : SUITS[suit], 0, cw * 0.17f, tp);
            }
            c.restore();
            if (t < 1) postInvalidateOnAnimation();
        }
    }
}

/** A generic "tap for the next card" game: Never Have I Ever, Truth or Dare, jokes, roasts... */
final class DeckScreen extends Screen {
    private final String title, footer, extraLabel, extraSound;
    private final int accent;
    private final String[] cats;
    private final String[][] lists;
    private final ArrayList<ArrayList<String>> bags = new ArrayList<>();
    private TextView card, catLabel;
    private int lastCat;

    DeckScreen(String title, int accent, String[] cats, String[][] lists, String footer, String extraLabel, String extraSound) {
        this.title = title;
        this.accent = accent;
        this.cats = cats;
        this.lists = lists;
        this.footer = footer;
        this.extraLabel = extraLabel;
        this.extraSound = extraSound;
        for (int i = 0; i < lists.length; i++) bags.add(new ArrayList<String>());
    }

    private String next(int cat) {
        ArrayList<String> bag = bags.get(cat);
        if (bag.isEmpty()) {
            Collections.addAll(bag, lists[cat]);
            Collections.shuffle(bag);
        }
        return bag.remove(bag.size() - 1);
    }

    @Override View build() {
        LinearLayout col = Ui.col(act);
        col.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(16));
        LinearLayout cardBox = Ui.col(act);
        cardBox.setGravity(Gravity.CENTER);
        cardBox.setBackground(Ui.grad(Ui.darker(accent, 0.9f), Ui.darker(accent, 0.45f), 28));
        cardBox.setElevation(Ui.dpf(8));
        cardBox.setPadding(Ui.dp(24), Ui.dp(24), Ui.dp(24), Ui.dp(24));
        catLabel = Ui.text(act, "", 15, 0xCCFFFFFF, true);
        catLabel.setGravity(Gravity.CENTER);
        catLabel.setLetterSpacing(0.15f);
        cardBox.addView(catLabel);
        card = Ui.text(act, "Tap a button to start!", 27, Color.WHITE, true);
        card.setGravity(Gravity.CENTER);
        card.setPadding(0, Ui.dp(12), 0, Ui.dp(12));
        cardBox.addView(card);
        cardBox.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { deal(lastCat); }
        });
        col.addView(cardBox, Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1, 4));
        TextView f = Ui.text(act, footer, 14, Ui.MUTED, false);
        f.setGravity(Gravity.CENTER);
        f.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        col.addView(f);
        LinearLayout row = Ui.row(act);
        for (int i = 0; i < cats.length; i++) {
            final int k = i;
            TextView b = Ui.button(act, cats[i], i == 0 ? accent : Ui.darker(accent, 0.7f), new View.OnClickListener() {
                @Override public void onClick(View v) { deal(k); }
            });
            if (cats.length > 2) b.setTextSize(14);
            row.addView(b, Ui.lpm(0, Ui.dp(64), 1, 4));
        }
        col.addView(row);
        if (extraLabel != null) {
            col.addView(Ui.button(act, extraLabel, 0xFF3E2C1C, new View.OnClickListener() {
                @Override public void onClick(View v) { Sfx.play(extraSound); }
            }), Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));
        }
        deal(0);
        return Ui.page(act, title, accent, col);
    }

    private void deal(int cat) {
        lastCat = cat;
        final String s = next(cat);
        catLabel.setText(cats.length > 1 ? cats[cat].toUpperCase() : "");
        card.animate().cancel();
        card.setAlpha(0f);
        card.setScaleX(0.85f);
        card.setScaleY(0.85f);
        card.setText(s);
        card.setTextSize(s.length() > 110 ? 21 : (s.length() > 70 ? 24 : 27));
        card.animate().alpha(1).scaleX(1).scaleY(1).setDuration(220).start();
        Sfx.play("whoosh", 0.5f, 1.4f);
    }
}
