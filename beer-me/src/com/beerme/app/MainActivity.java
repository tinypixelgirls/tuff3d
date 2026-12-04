package com.beerme.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

import java.util.ArrayList;

public class MainActivity extends Activity {
    final ArrayList<Screen> stack = new ArrayList<>();
    final Handler handler = new Handler();
    private FrameLayout root;
    private boolean resumed;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Ui.init(this);
        Sfx.init(getApplicationContext());
        Fx.init(getApplicationContext());
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        push(new HomeScreen());
    }

    SharedPreferences prefs() { return getSharedPreferences("beerme", MODE_PRIVATE); }

    Screen top() { return stack.isEmpty() ? null : stack.get(stack.size() - 1); }

    void push(Screen s) {
        Screen t = top();
        if (t != null && resumed) t.onPause();
        s.act = this;
        stack.add(s);
        s.view = s.build();
        show(s);
        if (resumed) s.onResume();
    }

    void pop() { popMany(1); }

    void popMany(int n) {
        for (int i = 0; i < n && stack.size() > 1; i++) {
            Screen t = top();
            if (resumed && i == 0) t.onPause();
            t.onDestroy();
            stack.remove(stack.size() - 1);
        }
        Screen t = top();
        show(t);
        if (resumed) t.onResume();
    }

    /** Swap the top screen for another (used by the prank flows). */
    void replace(Screen s) {
        Screen t = top();
        if (resumed) t.onPause();
        t.onDestroy();
        stack.remove(stack.size() - 1);
        stack.add(s);
        s.act = this;
        s.view = s.build();
        show(s);
        if (resumed) s.onResume();
    }

    private void show(Screen s) {
        root.removeAllViews();
        if (s.view.getParent() != null) ((ViewGroup) s.view.getParent()).removeView(s.view);
        root.addView(s.view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        applyFullscreen();
    }

    @SuppressWarnings("deprecation")
    void applyFullscreen() {
        Screen t = top();
        View d = getWindow().getDecorView();
        if (t != null && t.fullscreen()) {
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } else {
            d.setSystemUiVisibility(0);
        }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyFullscreen();
    }

    @Override public void onBackPressed() {
        Screen t = top();
        if (t != null && t.onBack()) return;
        if (stack.size() > 1) pop();
        else super.onBackPressed();
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        Screen t = top();
        if (t != null) t.onResume();
        applyFullscreen();
    }

    @Override protected void onPause() {
        resumed = false;
        Screen t = top();
        if (t != null) t.onPause();
        Fx.torch(false);
        Fx.stopBuzz();
        super.onPause();
    }

    @Override protected void onDestroy() {
        for (int i = stack.size() - 1; i >= 0; i--) stack.get(i).onDestroy();
        stack.clear();
        handler.removeCallbacksAndMessages(null);
        Fx.restoreVolume();
        super.onDestroy();
    }
}
