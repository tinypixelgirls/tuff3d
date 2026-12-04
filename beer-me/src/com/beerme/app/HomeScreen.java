package com.beerme.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class HomeScreen extends Screen {
    private TextView tagline;

    private interface Maker { Screen make(); }

    @Override View build() {
        final MainActivity a = act;
        ScrollView sv = new ScrollView(a);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout col = Ui.col(a);
        col.setPadding(Ui.dp(12), Ui.dp(20), Ui.dp(12), Ui.dp(28));
        sv.addView(col);

        TextView title = Ui.text(a, "🍺 BEER ME! 🍺", 40, Ui.AMBER, true);
        title.setGravity(Gravity.CENTER);
        title.setShadowLayer(Ui.dpf(6), 0, Ui.dpf(3), 0xFF6B3A00);
        title.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Sfx.playRandom("burp", "burp2");
                v.animate().rotationBy(360).setDuration(500).start();
                tagline.setText(Ui.pick(Content.TAGLINES));
            }
        });
        col.addView(title);
        tagline = Ui.text(a, Ui.pick(Content.TAGLINES), 15, Ui.MUTED, false);
        tagline.setGravity(Gravity.CENTER);
        tagline.setPadding(0, Ui.dp(4), 0, Ui.dp(16));
        col.addView(tagline);

        col.addView(tile("🍺", "DRINK A BEER", "Tilt your phone to chug. Shake for a refill.", 0xFFFFB300, 0xFFE65100, true, new Maker() {
            public Screen make() { return new BeerScreen(); }
        }));
        col.addView(tile("😱", "JUMPSCARE", "Ruin a friendship in one tap.", 0xFFD50000, 0xFF420000, true, new Maker() {
            public Screen make() { return new ScareMenuScreen(); }
        }));

        section(col, "🎉 PARTY GAMES");
        grid(col, new Object[][]{
            {"🍾", "Spin the Bottle", 0xFF2E7D32, (Maker) new Maker() { public Screen make() { return new BottleScreen(); } }},
            {"👆", "Finger Roulette", 0xFF6A1B9A, (Maker) new Maker() { public Screen make() { return new FingerScreen(); } }},
            {"💣", "Hot Potato Bomb", 0xFFBF360C, (Maker) new Maker() { public Screen make() { return new BombScreen(); } }},
            {"👑", "King's Cup", 0xFFB8860B, (Maker) new Maker() { public Screen make() { return new KingsScreen(); } }},
            {"🙊", "Never Have I Ever", 0xFF00838F, (Maker) new Maker() { public Screen make() {
                return new DeckScreen("🙊 Never Have I Ever", 0xFF00ACC1, new String[]{"Next"}, new String[][]{Content.NEVER},
                        "If you HAVE done it, drink! 🍺", null, null); } }},
            {"😈", "Truth or Dare", 0xFFC2185B, (Maker) new Maker() { public Screen make() {
                return new DeckScreen("😈 Truth or Dare", 0xFFEC407A, new String[]{"TRUTH", "DARE"}, new String[][]{Content.TRUTHS, Content.DARES},
                        "Refuse? Then you drink. 🍺", null, null); } }},
            {"🤔", "Would You Rather", 0xFF283593, (Maker) new Maker() { public Screen make() {
                return new DeckScreen("🤔 Would You Rather", 0xFF5C6BC0, new String[]{"Next"}, new String[][]{Content.WOULD},
                        "Everyone picks. The minority drinks!", null, null); } }},
            {"👉", "Most Likely To", 0xFF4E342E, (Maker) new Maker() { public Screen make() {
                return new DeckScreen("👉 Most Likely To", 0xFF8D6E63, new String[]{"Next"}, new String[][]{Content.LIKELY},
                        "3, 2, 1... everyone point! Drink once per finger pointing at you.", null, null); } }},
        });

        section(col, "🤪 SILLY CRAP");
        grid(col, new Object[][]{
            {"💨", "Fart-o-Board", 0xFF558B2F, (Maker) new Maker() { public Screen make() { return new SoundboardScreen(); } }},
            {"🎱", "Magic 8-Beer", 0xFF37474F, (Maker) new Maker() { public Screen make() { return new EightBallScreen(); } }},
            {"😂", "Joke Machine", 0xFFF9A825, (Maker) new Maker() { public Screen make() {
                return new DeckScreen("😂 Joke Machine", 0xFFFFCA28, new String[]{"Dad Joke", "Bar Joke", "Pickup Line"},
                        new String[][]{Content.DAD_JOKES, Content.BAR_JOKES, Content.PICKUP}, "Groan responsibly.", "🥁 Ba Dum Tss", "rimshot"); } }},
            {"🔥", "Roasts & Toasts", 0xFFD84315, (Maker) new Maker() { public Screen make() {
                return new DeckScreen("🔥 Roasts & Toasts", 0xFFFF7043, new String[]{"🔥 ROAST", "🥂 TOAST"},
                        new String[][]{Content.ROASTS, Content.TOASTS}, "Point the phone at a friend and read it out loud.", "🥂 Clink!", "clink"); } }},
            {"🍻", "Drunk-o-Meter", 0xFF00695C, (Maker) new Maker() { public Screen make() { return new DrunkMeterScreen(); } }},
            {"📞", "Fake Call", 0xFF1565C0, (Maker) new Maker() { public Screen make() { return new FakeCallSetupScreen(); } }},
            {"🕺", "Disco Mode", 0xFFAD1457, (Maker) new Maker() { public Screen make() { return new DiscoScreen(); } }},
            {"📱", "Cracked Screen", 0xFF455A64, (Maker) new Maker() { public Screen make() { return new CrackSetupScreen(); } }},
        });

        TextView foot = Ui.text(a, "Drink responsibly. Never drink and drive.\nThis app contains 0.0% alcohol and 100% nonsense.\nBeer Me! v1.0", 12, 0xFF7A6A55, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(24), 0, 0);
        col.addView(foot);
        return sv;
    }

    @Override void onResume() {
        if (tagline != null) tagline.setText(Ui.pick(Content.TAGLINES));
    }

    private void section(LinearLayout col, String name) {
        TextView t = Ui.text(act, name, 15, Ui.MUTED, true);
        t.setPadding(Ui.dp(6), Ui.dp(18), 0, Ui.dp(4));
        t.setLetterSpacing(0.1f);
        col.addView(t);
    }

    private void grid(LinearLayout col, Object[][] items) {
        LinearLayout row = null;
        for (int i = 0; i < items.length; i++) {
            if (i % 2 == 0) {
                row = Ui.row(act);
                col.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(118), 0));
            }
            int c = (Integer) items[i][2];
            row.addView(tile((String) items[i][0], (String) items[i][1], null, Ui.darker(c, 1.0f), Ui.darker(c, 0.55f), false, (Maker) items[i][3]),
                    Ui.lpm(0, ViewGroup.LayoutParams.MATCH_PARENT, 1, 5));
        }
        if (items.length % 2 == 1 && row != null) row.addView(new View(act), Ui.lpm(0, 1, 1, 5));
    }

    private View tile(String emoji, String title, String sub, int c1, int c2, boolean big, final Maker m) {
        LinearLayout t = Ui.col(act);
        t.setGravity(big ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        t.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(10));
        t.setBackground(Ui.grad(c1, c2, 22));
        t.setElevation(Ui.dpf(4));
        t.setClickable(true);
        Ui.squish(t);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Sfx.play("tock", 0.6f, 1f);
                act.push(m.make());
            }
        });
        if (big) {
            LinearLayout r = Ui.row(act);
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView e = Ui.text(act, emoji, 48, Color.WHITE, false);
            r.addView(e);
            LinearLayout tx = Ui.col(act);
            tx.setPadding(Ui.dp(14), 0, 0, 0);
            tx.addView(Ui.text(act, title, 26, Color.WHITE, true));
            TextView s = Ui.text(act, sub, 14, 0xEEFFFFFF, false);
            tx.addView(s);
            r.addView(tx, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            t.addView(r);
            LinearLayout.LayoutParams p = Ui.lpm(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(112), 0, 5);
            t.setLayoutParams(p);
        } else {
            TextView e = Ui.text(act, emoji, 40, Color.WHITE, false);
            e.setGravity(Gravity.CENTER);
            t.addView(e);
            TextView tt = Ui.text(act, title, 16, Color.WHITE, true);
            tt.setGravity(Gravity.CENTER);
            t.addView(tt);
        }
        return t;
    }
}
