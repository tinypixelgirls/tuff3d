package com.beerme.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/** Fart-o-Board: a soundboard of synthesized nonsense. */
final class SoundboardScreen extends Screen {
    private static final String[][] SOUNDS = {
        {"💨", "Toot", "fart1"}, {"💨", "Rippler", "fart2"}, {"💩", "Wet One", "fart3"},
        {"🐭", "Squeaker", "fart4"}, {"🍺", "Burp", "burp"}, {"🤮", "Mega Burp", "burp2"},
        {"📯", "Air Horn", "airhorn"}, {"🥁", "Ba Dum Tss", "rimshot"}, {"🎺", "Sad Trombone", "trombone"},
        {"🦗", "Crickets", "crickets"}, {"🌀", "Boing", "boing"}, {"💥", "Whip", "whip"},
        {"😱", "Scream", "scream"}, {"🎢", "Slide Whistle", "slide"}, {"😘", "Wolf Whistle", "wolf"},
        {"👏", "Applause", "applause"}, {"🥁", "Drum Roll", "drumroll"}, {"😨", "Dun Dun DUN", "dun"},
        {"💣", "Boom", "boom"}, {"🍾", "Pssht", "pssht"}, {"❌", "Wrong!", "buzz"},
    };
    private Shaker shaker;
    private boolean shakeMode;
    private String lastSound = "whip";
    private TextView shakeBtn;

    @Override View build() {
        shaker = new Shaker(act, new Shaker.Listener() {
            @Override public void onShake() { if (shakeMode) Sfx.play(lastSound); }
        });
        shaker.needed = 1;
        shaker.threshold = 16;
        ScrollView sv = new ScrollView(act);
        LinearLayout col = Ui.col(act);
        col.setPadding(Ui.dp(10), 0, Ui.dp(10), Ui.dp(20));
        sv.addView(col);
        LinearLayout top = Ui.row(act);
        top.addView(Ui.button(act, "🎲 Random Fart", 0xFF689F38, new View.OnClickListener() {
            @Override public void onClick(View v) { Sfx.playRandom("fart1", "fart2", "fart3", "fart4"); }
        }), Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        shakeBtn = Ui.button(act, "📳 Shake: OFF", 0xFF4E342E, new View.OnClickListener() {
            @Override public void onClick(View v) {
                shakeMode = !shakeMode;
                updateShake();
            }
        });
        top.addView(shakeBtn, Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        col.addView(top);
        TextView hint = Ui.text(act, "Shake mode: shake the phone to play the last sound you tapped.", 13, Ui.MUTED, false);
        hint.setPadding(Ui.dp(6), Ui.dp(2), Ui.dp(6), Ui.dp(8));
        col.addView(hint);
        int[] cols = {0xFF7CB342, 0xFF8D6E63, 0xFF5C6BC0, 0xFFEC407A, 0xFFFFA726, 0xFF26A69A, 0xFFAB47BC};
        LinearLayout row = null;
        for (int i = 0; i < SOUNDS.length; i++) {
            if (i % 3 == 0) {
                row = Ui.row(act);
                col.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(104), 0));
            }
            final String[] s = SOUNDS[i];
            LinearLayout t = Ui.col(act);
            t.setGravity(Gravity.CENTER);
            int c = cols[i % cols.length];
            t.setBackground(Ui.grad(c, Ui.darker(c, 0.55f), 18));
            t.setClickable(true);
            Ui.squish(t);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Sfx.play(s[2]);
                    lastSound = s[2];
                    v.animate().rotation(Ui.rnd.nextFloat() * 10 - 5).setDuration(100).start();
                    updateShake();
                }
            });
            TextView e = Ui.text(act, s[0], 30, Color.WHITE, false);
            e.setGravity(Gravity.CENTER);
            t.addView(e);
            TextView l = Ui.text(act, s[1], 13, Color.WHITE, true);
            l.setGravity(Gravity.CENTER);
            t.addView(l);
            row.addView(t, Ui.lpm(0, ViewGroup.LayoutParams.MATCH_PARENT, 1, 4));
        }
        if (Fx.isVolumeLow()) {
            TextView v = Ui.text(act, "🔈 Your volume is low. Turn it up for maximum chaos.", 14, Ui.AMBER, true);
            v.setGravity(Gravity.CENTER);
            v.setPadding(0, Ui.dp(12), 0, 0);
            col.addView(v);
        }
        return Ui.page(act, "💨 Fart-o-Board", 0xFF9CCC65, sv);
    }

    private void updateShake() {
        String name = lastSound;
        for (String[] s : SOUNDS) if (s[2].equals(lastSound)) name = s[1];
        shakeBtn.setText(shakeMode ? "📳 Shake: " + name : "📳 Shake: OFF");
    }

    @Override void onResume() { shaker.start(); }

    @Override void onPause() { shaker.stop(); }
}

/** Shake (or tap) the Magic 8-Beer for life advice. */
final class EightBallScreen extends Screen {
    private Shaker shaker;
    private BallView ball;

    @Override View build() {
        ball = new BallView(act);
        shaker = new Shaker(act, new Shaker.Listener() {
            @Override public void onShake() { ball.ask(); }
        });
        shaker.needed = 2;
        return Ui.page(act, "🎱 Magic 8-Beer", 0xFFB0BEC5, ball);
    }

    @Override void onResume() { shaker.start(); }

    @Override void onPause() { shaker.stop(); }

    static final class BallView extends View {
        private String answer = null;
        private long askedAt;
        private final Random rnd = new Random();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(0xFFFFFFFF, 15, true);
        private final Paint hint = Ui.textPaint(Ui.MUTED, 17, false);
        private final Path tri = new Path();

        BallView(Context c) {
            super(c);
            setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { ask(); }
            });
        }

        void ask() {
            if (System.currentTimeMillis() - askedAt < 900) return;
            askedAt = System.currentTimeMillis();
            answer = Ui.pick(Content.EIGHT_BALL);
            Sfx.play("whoosh");
            Fx.buzz(60);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float t = (System.currentTimeMillis() - askedAt) / 1000f;
            float cx = w / 2f, cy = h * 0.45f, R = Math.min(w, h) * 0.4f;
            float shake = answer != null && t < 0.7f ? Ui.dpf(12) * (0.7f - t) : 0;
            cx += (rnd.nextFloat() - 0.5f) * shake * 2;
            cy += (rnd.nextFloat() - 0.5f) * shake;
            // bottle-cap ridges
            p.setColor(0xFFB8860B);
            tri.reset();
            int teeth = 21;
            for (int i = 0; i <= teeth * 2; i++) {
                double a = i * Math.PI / teeth;
                float rr = i % 2 == 0 ? R * 1.09f : R * 1.0f;
                float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
                if (i == 0) tri.moveTo(x, y); else tri.lineTo(x, y);
            }
            tri.close();
            c.drawPath(tri, p);
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new RadialGradient(cx - R * 0.35f, cy - R * 0.4f, R * 1.5f, 0xFF4A4A55, 0xFF050507, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R, p);
            p.setShader(null);
            p.setColor(0x30FFFFFF);
            c.drawOval(new RectF(cx - R * 0.6f, cy - R * 0.85f, cx + R * 0.1f, cy - R * 0.45f), p);
            float wr = R * 0.5f;
            p.setColor(0xFF0A0A2A);
            c.drawCircle(cx, cy, wr, p);
            p.setColor(0xFF1A1A4A);
            c.drawCircle(cx, cy, wr * 0.93f, p);
            if (answer == null) {
                p.setColor(0xFFFFFFFF);
                c.drawCircle(cx, cy, wr * 0.62f, p);
                Paint e = Ui.textPaint(0xFF000000, 1, true);
                e.setTextSize(wr * 0.9f);
                c.drawText("8", cx, cy + wr * 0.32f, e);
                c.drawText("Ask a yes/no question,", w / 2f, h * 0.88f, hint);
                c.drawText("then shake the phone (or tap)", w / 2f, h * 0.88f + Ui.dpf(24), hint);
            } else {
                float a = Ui.clamp((t - 0.7f) / 0.8f, 0, 1);
                tri.reset();
                tri.moveTo(cx, cy + wr * 0.85f);
                tri.lineTo(cx - wr * 0.85f, cy - wr * 0.5f);
                tri.lineTo(cx + wr * 0.85f, cy - wr * 0.5f);
                tri.close();
                p.setColor(Color.argb((int) (255 * a), 30, 60, 200));
                c.drawPath(tri, p);
                tp.setAlpha((int) (255 * a));
                tp.setTextSize(wr * 0.13f);
                Ui.drawWrapped(c, answer.toUpperCase(), cx, cy - wr * 0.12f, wr * 0.95f, tp);
                if (t > 1.5f) c.drawText("Shake again for another answer", w / 2f, h * 0.9f, hint);
            }
            postInvalidateOnAnimation();
        }
    }
}

/** Fake thumbprint "breathalyzer". 100% fake, 100% scientific (no). */
final class DrunkMeterScreen extends Screen {
    @Override View build() { return Ui.page(act, "🍻 Drunk-o-Meter", 0xFF4DB6AC, new MeterView(act)); }

    static final class MeterView extends View {
        private int state; // 0 idle, 1 scanning, 2 result
        private long scanStart, lastBeep;
        private int percent;
        private String tier = "", line = "", nag = "";
        private final ArrayList<String> symptoms = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(Ui.CREAM, 20, true);
        private final Paint ts = Ui.textPaint(Ui.MUTED, 15, false);
        private final Paint big = Ui.textPaint(0xFF64FFDA, 64, true);
        private final RectF r = new RectF();

        MeterView(Context c) {
            super(c);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
        }

        private boolean onPad(float x, float y) {
            float cx = getWidth() / 2f, cy = getHeight() * 0.42f, s = Math.min(getWidth(), getHeight()) * 0.25f;
            return Math.abs(x - cx) < s * 1.2f && Math.abs(y - cy) < s * 1.4f;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                if (state == 2) { state = 0; nag = ""; return true; }
                if (onPad(e.getX(), e.getY())) {
                    state = 1;
                    scanStart = System.currentTimeMillis();
                    nag = "";
                }
            } else if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) && state == 1) {
                state = 0;
                nag = "Keep holding! Can't even hold still, huh? 🥴";
                Sfx.play("buzz", 0.6f, 1);
            }
            return true;
        }

        private void finish() {
            state = 2;
            Random r = new Random();
            percent = r.nextInt(100);
            if (r.nextInt(12) == 0) percent = 100 + r.nextInt(99);
            int idx = Math.min(Content.DRUNK_TIERS.length - 1, percent * Content.DRUNK_TIERS.length / 100);
            tier = Content.DRUNK_TIERS[idx][0];
            line = percent >= 100 ? "ERROR: subject is now 100% beer. Seek water immediately." : Content.DRUNK_TIERS[idx][1];
            symptoms.clear();
            ArrayList<String> pool = new ArrayList<>();
            Collections.addAll(pool, Content.DRUNK_SYMPTOMS);
            Collections.shuffle(pool);
            symptoms.addAll(pool.subList(0, 3));
            Sfx.play(percent > 60 ? "trombone" : "ding");
            Fx.buzz(200);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            long now = System.currentTimeMillis();
            float cx = w / 2f, cy = h * 0.42f, s = Math.min(w, h) * 0.25f;
            if (state == 1) {
                float prog = (now - scanStart) / 3200f;
                if (now - lastBeep > 280) { lastBeep = now; Sfx.play("beep", 0.6f, 1 + prog * 0.5f); }
                if (prog >= 1) finish();
            }
            if (state != 2) {
                r.set(cx - s, cy - s * 1.25f, cx + s, cy + s * 1.25f);
                p.setColor(0xFF10221F);
                c.drawRoundRect(r, s * 0.3f, s * 0.3f, p);
                stroke.setStrokeWidth(Ui.dpf(3));
                stroke.setColor(state == 1 ? 0xFF64FFDA : 0xFF2E7D6E);
                c.drawRoundRect(r, s * 0.3f, s * 0.3f, stroke);
                // fingerprint
                stroke.setStrokeWidth(Ui.dpf(2.5f));
                Random fr = new Random(42);
                for (int i = 1; i < 10; i++) {
                    float rr = s * 0.09f * i;
                    RectF o = new RectF(cx - rr * 0.8f, cy - rr, cx + rr * 0.8f, cy + rr);
                    float startA = 200 + fr.nextInt(60), sweep = 200 + fr.nextInt(100);
                    stroke.setColor(state == 1 ? 0xFF64FFDA : 0xFF4DB6AC);
                    c.drawArc(o, startA, sweep, false, stroke);
                }
                if (state == 1) {
                    float prog = (now - scanStart) / 3200f;
                    float y = cy - s * 1.2f + (float) (0.5 - 0.5 * Math.cos(prog * Math.PI * 4)) * s * 2.4f;
                    p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
                    p.setShader(new LinearGradient(0, y - Ui.dpf(20), 0, y + Ui.dpf(4), 0x0064FFDA, 0xCC64FFDA, Shader.TileMode.CLAMP));
                    c.drawRect(cx - s, y - Ui.dpf(20), cx + s, y + Ui.dpf(3), p);
                    p.setShader(null);
                    c.drawText("Analyzing blood-beer levels... " + (int) (prog * 100) + "%", cx, cy + s * 1.25f + Ui.dpf(40), tp);
                } else {
                    c.drawText("Hold your thumb on the scanner", cx, cy + s * 1.25f + Ui.dpf(40), tp);
                    c.drawText(nag, cx, cy + s * 1.25f + Ui.dpf(66), ts);
                }
            } else {
                float age = Math.min(1, (now - scanStart - 3200) / 900f);
                int shownPct = (int) (percent * age);
                big.setColor(percent > 60 ? 0xFFFF5252 : (percent > 30 ? 0xFFFFD740 : 0xFF64FFDA));
                c.drawText(shownPct + "%", cx, h * 0.24f, big);
                c.drawText("DRUNK", cx, h * 0.24f + Ui.dpf(30), ts);
                tp.setTextSize(Ui.dpf(26));
                c.drawText(tier, cx, h * 0.38f, tp);
                tp.setTextSize(Ui.dpf(20));
                Ui.drawWrapped(c, line, cx, h * 0.47f, w * 0.85f, ts);
                float y = h * 0.58f;
                for (String sy : symptoms) {
                    c.drawText("• " + sy, cx, y, ts);
                    y += Ui.dpf(26);
                }
                c.drawText("Tap to scan the next victim", cx, h * 0.86f, tp);
                Paint d = Ui.textPaint(0x88BFA98A, 11, false);
                c.drawText("100% fake. Not a real breathalyzer. Never drink and drive.", cx, h * 0.93f, d);
            }
            postInvalidateOnAnimation();
        }
    }
}

/** Pick a caller and a delay for the fake call. */
final class FakeCallSetupScreen extends Screen {
    private int caller = 0, delay = 10;
    private final ArrayList<TextView> callerBtns = new ArrayList<>(), delayBtns = new ArrayList<>();
    private static final int[] DELAYS = {0, 10, 30, 60};

    @Override View build() {
        ScrollView sv = new ScrollView(act);
        LinearLayout col = Ui.col(act);
        col.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(20));
        sv.addView(col);
        TextView intro = Ui.text(act, "Stuck in an awkward conversation? Schedule a fake incoming call and make your escape. 🏃", 15, Ui.CREAM, false);
        intro.setPadding(Ui.dp(4), 0, Ui.dp(4), Ui.dp(12));
        col.addView(intro);
        col.addView(Ui.text(act, "WHO'S CALLING?", 14, Ui.MUTED, true));
        LinearLayout row = null;
        for (int i = 0; i < Content.CALLERS.length; i++) {
            if (i % 2 == 0) { row = Ui.row(act); col.addView(row); }
            final int k = i;
            TextView b = Ui.button(act, Content.CALLERS[i], 0xFF37474F, new View.OnClickListener() {
                @Override public void onClick(View v) { caller = k; refresh(); }
            });
            b.setTextSize(15);
            callerBtns.add(b);
            row.addView(b, Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        }
        TextView dl = Ui.text(act, "WHEN?", 14, Ui.MUTED, true);
        dl.setPadding(0, Ui.dp(16), 0, 0);
        col.addView(dl);
        LinearLayout drow = Ui.row(act);
        for (final int d : DELAYS) {
            TextView b = Ui.button(act, d == 0 ? "Now" : d + "s", 0xFF37474F, new View.OnClickListener() {
                @Override public void onClick(View v) { delay = d; refresh(); }
            });
            b.setTextSize(15);
            delayBtns.add(b);
            drow.addView(b, Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        }
        col.addView(drow);
        TextView go = Ui.button(act, "📞 Schedule the call", Ui.GREEN, new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new FakeCallScreen(Content.CALLERS[caller], delay)); }
        });
        LinearLayout.LayoutParams gp = Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(64), 0, 4);
        gp.topMargin = Ui.dp(24);
        col.addView(go, gp);
        TextView tip = Ui.text(act, "Tip: with a delay, the screen goes black until the call 'arrives'. Put the phone in your pocket and wait.", 13, Ui.MUTED, false);
        tip.setPadding(Ui.dp(4), Ui.dp(12), Ui.dp(4), 0);
        col.addView(tip);
        refresh();
        return Ui.page(act, "📞 Fake Call", 0xFF64B5F6, sv);
    }

    private void refresh() {
        for (int i = 0; i < callerBtns.size(); i++) callerBtns.get(i).setBackground(Ui.round(i == caller ? 0xFF1E88E5 : 0xFF37474F, 16));
        for (int i = 0; i < delayBtns.size(); i++) delayBtns.get(i).setBackground(Ui.round(DELAYS[i] == delay ? 0xFF1E88E5 : 0xFF37474F, 16));
    }
}

/** The incoming call itself. */
final class FakeCallScreen extends Screen {
    private final String who;
    private final int delay;
    private int ringStream, lineIdx, seconds;
    private boolean ringing, answered;
    private FrameLayout root;
    private TextView status, subtitle;
    private final Runnable startRing = new Runnable() {
        @Override public void run() { ring(); }
    };
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            seconds++;
            status.setText(String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60));
            String[] script = Content.callScript(who);
            if (seconds % 4 == 1 && lineIdx < script.length) subtitle.setText("“" + script[lineIdx++] + "”");
            act.handler.postDelayed(this, 1000);
        }
    };

    FakeCallScreen(String who, int delay) {
        this.who = who;
        this.delay = delay;
    }

    @Override boolean fullscreen() { return true; }

    @Override View build() {
        root = new FrameLayout(act);
        root.setBackgroundColor(Color.BLACK);
        if (delay > 0) {
            TextView t = Ui.text(act, "Call arriving in " + delay + "s.\nScreen stays dark. Act natural. 😎", 13, 0xFF222222, false);
            t.setGravity(Gravity.CENTER);
            root.addView(t, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        }
        return root;
    }

    private void ring() {
        ringing = true;
        root.removeAllViews();
        root.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF1B3A5C, 0xFF0B1622, 0xFF000000}));
        LinearLayout col = Ui.col(act);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(20), Ui.dp(70), Ui.dp(20), Ui.dp(50));
        status = Ui.text(act, "Incoming call", 17, 0xCCFFFFFF, false);
        col.addView(status);
        TextView name = Ui.text(act, who, 38, Color.WHITE, false);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, Ui.dp(12), 0, Ui.dp(4));
        col.addView(name);
        col.addView(Ui.text(act, "Mobile", 16, 0x99FFFFFF, false));
        TextView avatar = Ui.text(act, who.substring(0, 1).toUpperCase(Locale.US), 54, Color.WHITE, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(Ui.round(0xFF5C6BC0, 80));
        LinearLayout.LayoutParams ap = Ui.lp(Ui.dp(130), Ui.dp(130), 0);
        ap.topMargin = Ui.dp(40);
        col.addView(avatar, ap);
        subtitle = Ui.text(act, "", 18, 0xDDFFFFFF, false);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, Ui.dp(30), 0, 0);
        col.addView(subtitle, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout btns = Ui.row(act);
        btns.setGravity(Gravity.CENTER);
        final TextView decline = round("✕", Ui.RED, new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        final TextView accept = round("📞", Ui.GREEN, null);
        accept.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                answer();
                accept.setVisibility(View.GONE);
                decline.setText("✆");
            }
        });
        btns.addView(decline, Ui.lpm(Ui.dp(76), Ui.dp(76), 0, 30));
        btns.addView(accept, Ui.lpm(Ui.dp(76), Ui.dp(76), 0, 30));
        bounce(accept).run();
        col.addView(btns);
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ringStream = Sfx.play("ring", 1f, 1f, -1);
        Fx.pattern(new long[]{0, 900, 1100}, 0);
    }

    /** Gently bobs the answer button while ringing (timer-driven, so it's safe with system animations turned off). */
    private Runnable bounce(final View v) {
        return new Runnable() {
            boolean up;

            @Override public void run() {
                if (answered || !ringing) return;
                up = !up;
                v.animate().translationY(up ? -Ui.dpf(10) : 0).setDuration(450).start();
                act.handler.postDelayed(this, 500);
            }
        };
    }

    private TextView round(String s, int color, View.OnClickListener l) {
        TextView t = Ui.text(act, s, 30, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(color, 40));
        t.setClickable(true);
        if (l != null) t.setOnClickListener(l);
        return t;
    }

    private void answer() {
        answered = true;
        Sfx.stop(ringStream);
        ringStream = 0;
        Fx.stopBuzz();
        seconds = 0;
        status.setText("00:00");
        act.handler.postDelayed(tick, 1000);
    }

    @Override void onResume() {
        if (!ringing) act.handler.postDelayed(startRing, delay * 1000L + 300);
        else if (!answered) {
            ringStream = Sfx.play("ring", 1f, 1f, -1);
            Fx.pattern(new long[]{0, 900, 1100}, 0);
        }
    }

    @Override void onPause() {
        act.handler.removeCallbacks(startRing);
        Sfx.stop(ringStream);
        Fx.stopBuzz();
    }

    @Override void onDestroy() {
        ringing = false;
        act.handler.removeCallbacks(tick);
    }
}

/** Party lights, a beat, and an optional flashlight strobe. */
final class DiscoScreen extends Screen {
    private int stream;
    private boolean music = true, strobe;
    private DiscoView disco;
    private TextView musicBtn, strobeBtn;

    @Override boolean fullscreen() { return true; }

    @Override View build() {
        FrameLayout f = new FrameLayout(act);
        disco = new DiscoView(act, this);
        f.addView(disco);
        LinearLayout row = Ui.row(act);
        row.setPadding(Ui.dp(8), 0, Ui.dp(8), Ui.dp(20));
        musicBtn = Ui.button(act, "🎵 Music: ON", 0x66000000, new View.OnClickListener() {
            @Override public void onClick(View v) {
                music = !music;
                musicBtn.setText(music ? "🎵 Music: ON" : "🎵 Music: OFF");
                if (music) startMusic(); else { Sfx.stop(stream); stream = 0; }
            }
        });
        row.addView(musicBtn, Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        strobeBtn = Ui.button(act, "🔦 Strobe: OFF", 0x66000000, new View.OnClickListener() {
            @Override public void onClick(View v) {
                strobe = !strobe;
                strobeBtn.setText(strobe ? "🔦 Strobe: ON" : "🔦 Strobe: OFF");
                if (!strobe) Fx.torch(false);
            }
        });
        if (Fx.hasTorch()) row.addView(strobeBtn, Ui.lpm(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        f.addView(row, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        return f;
    }

    private void startMusic() {
        Sfx.stop(stream);
        stream = Sfx.play("disco", 0.9f, 1f, -1);
        disco.t0 = System.nanoTime();
    }

    @Override void onResume() {
        if (music) {
            startMusic();
            // the sound may still be generating on the very first launch; retry once
            if (stream == 0) act.handler.postDelayed(new Runnable() {
                @Override public void run() { if (music && stream == 0 && act.top() == DiscoScreen.this) startMusic(); }
            }, 1500);
        }
    }

    @Override void onPause() {
        Sfx.stop(stream);
        stream = 0;
        Fx.torch(false);
    }

    static final class DiscoView extends View {
        long t0 = System.nanoTime();
        private final DiscoScreen s;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = Ui.textPaint(0xFFFFFFFF, 44, true);
        private final Path beam = new Path();
        private int lastBeat = -1;
        private final Random rnd = new Random();
        private static final String[] WORDS = {"DANCE!", "PARTY!", "🍺🍺🍺", "WOOO!", "DRINK!", "SHOTS?", "CHEERS!", "🕺💃", "LET'S GO!"};
        private String word = "DANCE!";

        DiscoView(Context c, DiscoScreen s) { super(c); this.s = s; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float t = (System.nanoTime() - t0) / 1e9f, beatLen = 60f / 128;
            int beat = (int) (t / beatLen);
            float ph = (t % beatLen) / beatLen, pulse = (float) Math.exp(-ph * 5);
            if (beat != lastBeat) {
                lastBeat = beat;
                if (beat % 4 == 0) word = WORDS[rnd.nextInt(WORDS.length)];
            }
            if (s.strobe) Fx.torch(ph < 0.25f);
            float hue = (t * 40) % 360;
            c.drawColor(Color.HSVToColor(new float[]{hue, 0.9f, 0.15f + 0.35f * pulse}));
            float cx = w / 2f, cy = h * 0.18f;
            for (int i = 0; i < 8; i++) {
                double a = t * 0.8 + i * Math.PI / 4;
                float len = Math.max(w, h) * 1.2f, spread = 0.09f;
                beam.reset();
                beam.moveTo(cx, cy);
                beam.lineTo(cx + (float) Math.cos(a - spread) * len, cy + (float) Math.sin(a - spread) * len);
                beam.lineTo(cx + (float) Math.cos(a + spread) * len, cy + (float) Math.sin(a + spread) * len);
                beam.close();
                p.setColor(Color.HSVToColor(70 + (int) (60 * pulse), new float[]{(hue + i * 45) % 360, 0.8f, 1f}));
                c.drawPath(beam, p);
            }
            // mirror ball
            float R = Math.min(w, h) * 0.13f;
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new RadialGradient(cx - R * 0.3f, cy - R * 0.3f, R * 1.4f, 0xFFFFFFFF, 0xFF555566, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R, p);
            p.setShader(null);
            float tile = R / 4;
            for (float y = cy - R; y < cy + R; y += tile) {
                for (float x = cx - R; x < cx + R; x += tile) {
                    if (Math.hypot(x + tile / 2 - cx, y + tile / 2 - cy) > R - tile * 0.3f) continue;
                    float sparkle = (float) Math.sin(t * 6 + x * 0.05 + y * 0.07);
                    p.setColor(sparkle > 0.8f ? 0xFFFFFFFF : (sparkle > 0 ? 0x88FFFFFF : 0x44000000));
                    c.drawRect(x + 1, y + 1, x + tile - 1, y + tile - 1, p);
                }
            }
            p.setColor(0xFFAAAAAA);
            c.drawRect(cx - 2, 0, cx + 2, cy - R, p);
            // floor tiles
            float ty = h * 0.62f, tw = w / 5f, th = (h - ty) / 4;
            for (int r = 0; r < 4; r++) for (int k = 0; k < 5; k++) {
                boolean lit = ((r + k + beat) % 3) == 0;
                p.setColor(lit ? Color.HSVToColor(new float[]{(hue + (r * 5 + k) * 30) % 360, 0.8f, 0.5f + 0.5f * pulse}) : 0xFF111111);
                c.drawRect(k * tw + 2, ty + r * th + 2, (k + 1) * tw - 2, ty + (r + 1) * th - 2, p);
            }
            float sc = 1 + 0.25f * pulse;
            c.save();
            c.translate(w / 2f, h * 0.48f);
            c.scale(sc, sc);
            c.rotate((float) Math.sin(t * 2) * 8);
            tp.setColor(Color.HSVToColor(new float[]{(hue + 180) % 360, 0.5f, 1f}));
            c.drawText(word, 0, 0, tp);
            c.restore();
            Paint warn = Ui.textPaint(0x88FFFFFF, 11, false);
            c.drawText("⚠ Flashing lights. Back button to exit.", w / 2f, Ui.dpf(20), warn);
            postInvalidateOnAnimation();
        }
    }
}

/** Instructions for the cracked-screen prank. */
final class CrackSetupScreen extends Screen {
    @Override View build() {
        LinearLayout col = Ui.col(act);
        col.setPadding(Ui.dp(20), Ui.dp(10), Ui.dp(20), Ui.dp(20));
        TextView e = Ui.text(act, "📱💥", 64, Color.WHITE, false);
        e.setGravity(Gravity.CENTER);
        col.addView(e);
        TextView t = Ui.text(act, "How to ruin someone's day:\n\n1. Tap START. A fake lock screen appears.\n2. Hand the phone to a friend (or 'drop' it on the couch).\n3. Any tap or a hard shake cracks the screen, with sound.\n4. Watch their face. 😈\n\nPress the back button to exit.", 17, Ui.CREAM, false);
        t.setPadding(0, Ui.dp(10), 0, Ui.dp(24));
        col.addView(t);
        col.addView(Ui.button(act, "START", 0xFF546E7A, new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new CrackScreen()); }
        }), Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(64), 0));
        return Ui.page(act, "📱 Cracked Screen", 0xFF90A4AE, col);
    }
}

final class CrackScreen extends Screen {
    private Shaker shaker;
    private CrackView cv;

    @Override boolean fullscreen() { return true; }

    @Override View build() {
        cv = new CrackView(act);
        shaker = new Shaker(act, new Shaker.Listener() {
            @Override public void onShake() {
                cv.crack(cv.getWidth() * (0.2f + Ui.rnd.nextFloat() * 0.6f), cv.getHeight() * (0.2f + Ui.rnd.nextFloat() * 0.6f));
            }
        });
        shaker.needed = 1;
        shaker.threshold = 18;
        return cv;
    }

    @Override void onResume() { shaker.start(); }

    @Override void onPause() { shaker.stop(); }

    static final class CrackView extends View {
        private Bitmap cracks;
        private Canvas cc;
        private final Random rnd = new Random();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dark = new Paint(Paint.ANTI_ALIAS_FLAG), light = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint clock = Ui.textPaint(0xFFFFFFFF, 76, false);
        private final Paint date = Ui.textPaint(0xDDFFFFFF, 17, false);

        CrackView(Context c) {
            super(c);
            dark.setStyle(Paint.Style.STROKE);
            dark.setColor(0x99000000);
            dark.setStrokeWidth(Ui.dpf(2.6f));
            dark.setStrokeCap(Paint.Cap.ROUND);
            light.setStyle(Paint.Style.STROKE);
            light.setColor(0xE6FFFFFF);
            light.setStrokeWidth(Ui.dpf(1.1f));
            light.setStrokeCap(Paint.Cap.ROUND);
            clock.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w > 0 && h > 0) {
                cracks = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                cc = new Canvas(cracks);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) crack(e.getX(), e.getY());
            return true;
        }

        void crack(float x, float y) {
            if (cc == null) return;
            Sfx.play("crack");
            Fx.buzz(90);
            int rays = 9 + rnd.nextInt(7);
            float diag = (float) Math.hypot(getWidth(), getHeight());
            ArrayList<ArrayList<float[]>> rayPts = new ArrayList<>();
            for (int i = 0; i < rays; i++) {
                float a = (float) (i * Math.PI * 2 / rays + (rnd.nextFloat() - 0.5f) * 0.5f);
                ArrayList<float[]> pts = new ArrayList<>();
                pts.add(new float[]{x, y});
                float cx = x, cy = y, len = diag * (0.25f + rnd.nextFloat() * 0.6f), went = 0;
                while (went < len) {
                    float seg = Ui.dpf(14 + rnd.nextInt(40));
                    a += (rnd.nextFloat() - 0.5f) * 0.45f;
                    float nx = cx + (float) Math.cos(a) * seg, ny = cy + (float) Math.sin(a) * seg;
                    line(cx, cy, nx, ny);
                    if (rnd.nextFloat() < 0.18f) branch(nx, ny, a + (rnd.nextBoolean() ? 1 : -1) * (0.5f + rnd.nextFloat() * 0.6f), seg * 4, 1);
                    cx = nx; cy = ny; went += seg;
                    pts.add(new float[]{cx, cy});
                }
                rayPts.add(pts);
            }
            // spider-web rings
            for (int ring = 1; ring <= 3; ring++) {
                for (int i = 0; i < rays; i++) {
                    ArrayList<float[]> A = rayPts.get(i), B = rayPts.get((i + 1) % rays);
                    int ia = Math.min(A.size() - 1, ring * 2 + rnd.nextInt(2)), ib = Math.min(B.size() - 1, ring * 2 + rnd.nextInt(2));
                    if (rnd.nextFloat() < 0.75f) line(A.get(ia)[0], A.get(ia)[1], B.get(ib)[0], B.get(ib)[1]);
                }
            }
            // shattered impact point
            p.setColor(0x55FFFFFF);
            for (int i = 0; i < 14; i++) {
                Path shard = new Path();
                float r0 = Ui.dpf(3 + rnd.nextInt(16));
                double a0 = rnd.nextDouble() * Math.PI * 2;
                shard.moveTo(x, y);
                shard.lineTo(x + (float) Math.cos(a0) * r0, y + (float) Math.sin(a0) * r0);
                shard.lineTo(x + (float) Math.cos(a0 + 0.6) * r0 * 0.8f, y + (float) Math.sin(a0 + 0.6) * r0 * 0.8f);
                shard.close();
                cc.drawPath(shard, p);
            }
            p.setColor(0xCCFFFFFF);
            cc.drawCircle(x, y, Ui.dpf(3), p);
            invalidate();
        }

        private void branch(float x, float y, float a, float len, int depth) {
            float went = 0;
            while (went < len) {
                float seg = Ui.dpf(10 + rnd.nextInt(25));
                a += (rnd.nextFloat() - 0.5f) * 0.6f;
                float nx = x + (float) Math.cos(a) * seg, ny = y + (float) Math.sin(a) * seg;
                line(x, y, nx, ny);
                if (depth < 2 && rnd.nextFloat() < 0.12f) branch(nx, ny, a + (rnd.nextBoolean() ? 0.8f : -0.8f), len * 0.5f, depth + 1);
                x = nx; y = ny; went += seg;
            }
        }

        private void line(float x0, float y0, float x1, float y1) {
            cc.drawLine(x0 + 1, y0 + 1, x1 + 1, y1 + 1, dark);
            cc.drawLine(x0, y0, x1, y1, light);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            p.setColor(0xFFFFFFFF); // a shader is modulated by the paint's alpha
            p.setShader(new LinearGradient(0, 0, w, h, new int[]{0xFF283593, 0xFF6A1B9A, 0xFFE65100}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            p.setColor(0x22FFFFFF);
            c.drawCircle(w * 0.2f, h * 0.7f, w * 0.4f, p);
            c.drawCircle(w * 0.9f, h * 0.3f, w * 0.3f, p);
            Date now = new Date();
            c.drawText(new SimpleDateFormat("H:mm", Locale.getDefault()).format(now), w / 2f, h * 0.24f, clock);
            c.drawText(new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now), w / 2f, h * 0.24f + Ui.dpf(34), date);
            c.drawText("🔒", w / 2f, h * 0.9f, date);
            if (cracks != null) c.drawBitmap(cracks, 0, 0, null);
            postInvalidateDelayed(1000);
        }
    }
}
