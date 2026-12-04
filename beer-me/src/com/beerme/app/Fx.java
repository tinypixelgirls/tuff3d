package com.beerme.app;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Vibrator;

/** Vibration, flashlight and volume tricks. Everything fails quietly on phones that can't do it. */
final class Fx {
    private static Vibrator vib;
    private static CameraManager cam;
    private static String torchId;
    private static AudioManager am;
    private static boolean torchOn;
    private static int savedVolume = -1;

    static void init(Context c) {
        try { vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable ignored) { }
        try { am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE); } catch (Throwable ignored) { }
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                cam = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
                for (String id : cam.getCameraIdList()) {
                    CameraCharacteristics ch = cam.getCameraCharacteristics(id);
                    Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
                    if (Boolean.TRUE.equals(flash) && (torchId == null || (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK))) torchId = id;
                }
            } catch (Throwable ignored) { }
        }
    }

    @SuppressWarnings("deprecation")
    static void buzz(long ms) {
        try { if (vib != null) vib.vibrate(ms); } catch (Throwable ignored) { }
    }

    @SuppressWarnings("deprecation")
    static void pattern(long[] p, int repeat) {
        try { if (vib != null) vib.vibrate(p, repeat); } catch (Throwable ignored) { }
    }

    static void stopBuzz() {
        try { if (vib != null) vib.cancel(); } catch (Throwable ignored) { }
    }

    static boolean hasTorch() { return torchId != null; }

    static void torch(boolean on) {
        if (torchId == null || on == torchOn || Build.VERSION.SDK_INT < 23) return;
        try { cam.setTorchMode(torchId, on); torchOn = on; } catch (Throwable ignored) { }
    }

    /** Crank media volume to the max (for maximum jumpscare). restoreVolume() puts it back. */
    static void maxVolume() {
        if (am == null) return;
        try {
            if (savedVolume < 0) savedVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
        } catch (Throwable ignored) { }
    }

    static void restoreVolume() {
        if (am == null || savedVolume < 0) return;
        try { am.setStreamVolume(AudioManager.STREAM_MUSIC, savedVolume, 0); } catch (Throwable ignored) { }
        savedVolume = -1;
    }

    static boolean isVolumeLow() {
        if (am == null) return false;
        try {
            return am.getStreamVolume(AudioManager.STREAM_MUSIC) < am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) / 4;
        } catch (Throwable t) { return false; }
    }
}
