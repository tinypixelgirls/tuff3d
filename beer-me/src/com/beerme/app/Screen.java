package com.beerme.app;

import android.view.View;

/** One page of the app. MainActivity keeps a stack of these. */
abstract class Screen {
    MainActivity act;
    View view;

    abstract View build();

    void onResume() { }

    void onPause() { }

    void onDestroy() { }

    /** Hide the status and navigation bars while this screen is up. */
    boolean fullscreen() { return false; }

    /** Return true to swallow the back button. */
    boolean onBack() { return false; }
}
