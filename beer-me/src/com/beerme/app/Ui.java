package com.beerme.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Random;

/** Tiny programmatic UI kit: everything is built in code, no XML layouts. */
final class Ui {
    static float density = 1;
    static final Random rnd = new Random();

    static final int BG = 0xFF15100B;
    static final int CARD = 0xFF2A1F14;
    static final int AMBER = 0xFFFFB300;
    static final int CREAM = 0xFFFFF4DC;
    static final int MUTED = 0xFFBFA98A;
    static final int RED = 0xFFE53935;
    static final int GREEN = 0xFF43A047;

    static void init(Context c) { density = c.getResources().getDisplayMetrics().density; }

    static int dp(float v) { return Math.round(v * density); }

    static float dpf(float v) { return v * density; }

    static <T> T pick(T[] arr) { return arr[rnd.nextInt(arr.length)]; }

    static GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dpf(radiusDp));
        return g;
    }

    static GradientDrawable grad(int c1, int c2, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dpf(radiusDp));
        return g;
    }

    static int darker(int c, float f) {
        return Color.argb(Color.alpha(c), (int) (Color.red(c) * f), (int) (Color.green(c) * f), (int) (Color.blue(c) * f));
    }

    static int withAlpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** A chunky rounded button with a ripple and a little squish when pressed. */
    static TextView button(Context c, String label, int color, final View.OnClickListener l) {
        final TextView b = text(c, label, 17, isLight(color) ? 0xFF1A1208 : Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(12), dp(14), dp(12));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), round(color, 16), null));
        b.setClickable(true);
        squish(b);
        b.setOnClickListener(l);
        return b;
    }

    static void squish(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).start();
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                return false;
            }
        });
    }

    static boolean isLight(int c) {
        return (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000 > 150;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    static LinearLayout.LayoutParams lpm(int w, int h, float weight, int marginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        int m = dp(marginDp);
        p.setMargins(m, m, m, m);
        return p;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Standard page: a header with a back arrow and a title, then the content filling the rest. */
    static LinearLayout page(final MainActivity a, String title, int accent, View content) {
        LinearLayout root = col(a);
        root.setBackgroundColor(BG);
        LinearLayout head = row(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8), dp(10), dp(16), dp(6));
        TextView back = text(a, "‹", 34, CREAM, true);
        back.setGravity(Gravity.CENTER);
        back.setPadding(dp(14), 0, dp(14), dp(4));
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), null, new ColorDrawable(Color.WHITE)));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.onBackPressed(); }
        });
        head.addView(back);
        TextView t = text(a, title, 22, accent, true);
        t.setSingleLine(true);
        head.addView(t, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(head);
        root.addView(content, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        return root;
    }

    static FrameLayout.LayoutParams frame(int w, int h, int gravity) {
        return new FrameLayout.LayoutParams(w, h, gravity);
    }

    /** Draws text word-wrapped to maxW, centered on (cx, cy). Returns the total height. */
    static float drawWrapped(Canvas c, String s, float cx, float cy, float maxW, Paint p) {
        ArrayList<String> lines = wrap(s, maxW, p);
        Paint.FontMetrics fm = p.getFontMetrics();
        float lh = (fm.descent - fm.ascent) * 1.08f;
        float total = lh * lines.size();
        float y = cy - total / 2 - fm.ascent;
        Paint.Align old = p.getTextAlign();
        p.setTextAlign(Paint.Align.CENTER);
        for (String line : lines) {
            c.drawText(line, cx, y, p);
            y += lh;
        }
        p.setTextAlign(old);
        return total;
    }

    static ArrayList<String> wrap(String s, float maxW, Paint p) {
        ArrayList<String> out = new ArrayList<>();
        for (String para : s.split("\n")) {
            String[] words = para.split(" ");
            StringBuilder line = new StringBuilder();
            for (String w : words) {
                String test = line.length() == 0 ? w : line + " " + w;
                if (p.measureText(test) > maxW && line.length() > 0) {
                    out.add(line.toString());
                    line = new StringBuilder(w);
                } else {
                    line = new StringBuilder(test);
                }
            }
            out.add(line.toString());
        }
        return out;
    }

    static Paint paint(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    static Paint textPaint(int color, float sp, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTextSize(sp * density);
        if (bold) p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        return p;
    }

    static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    static float clamp(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
}
