package com.beerme.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;

/** Generates the synthesized sounds once (cached as WAVs), then plays them through a SoundPool. */
final class Sfx {
    static final int SR = 22050;
    private static SoundPool pool;
    private static final HashMap<String, Integer> ids = new HashMap<>();
    private static final HashSet<Integer> loaded = new HashSet<>();
    private static final Random rnd = new Random();

    static synchronized void init(Context ctx) {
        if (pool != null) return;
        AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        pool = new SoundPool.Builder().setMaxStreams(16).setAudioAttributes(aa).build();
        pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            @Override public void onLoadComplete(SoundPool sp, int id, int status) {
                if (status == 0) synchronized (loaded) { loaded.add(id); }
            }
        });
        final File dir = new File(ctx.getCacheDir(), "sfx" + Synth.VERSION);
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
                for (String name : Synth.NAMES) {
                    try {
                        File f = new File(dir, name + ".wav");
                        if (!f.exists() || f.length() < 64) writeWav(f, Synth.make(name));
                        int id = pool.load(f.getAbsolutePath(), 1);
                        synchronized (ids) { ids.put(name, id); }
                    } catch (Throwable e) {
                        Log.e("BeerMe", "sound " + name, e);
                    }
                }
            }
        }, "sfx-gen");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        t.start();
    }

    static int play(String name) { return play(name, 1f, 1f, 0); }

    static int play(String name, float vol, float rate) { return play(name, vol, rate, 0); }

    /** loop: 0 = once, -1 = forever. Returns a stream id for stop(), or 0. */
    static int play(String name, float vol, float rate, int loop) {
        if (pool == null) return 0;
        Integer id;
        synchronized (ids) { id = ids.get(name); }
        if (id == null) return 0;
        synchronized (loaded) { if (!loaded.contains(id)) return 0; }
        return pool.play(id, vol, vol, 1, loop, Math.max(0.5f, Math.min(2f, rate)));
    }

    static void playRandom(String... names) { play(names[rnd.nextInt(names.length)], 1f, 0.9f + rnd.nextFloat() * 0.2f); }

    static void stop(int stream) { if (pool != null && stream != 0) pool.stop(stream); }

    static void stopAllLoops(int... streams) { for (int s : streams) stop(s); }

    private static void writeWav(File f, float[] s) throws IOException {
        File tmp = new File(f.getPath() + ".tmp");
        OutputStream o = new BufferedOutputStream(new FileOutputStream(tmp));
        try {
            int dataLen = s.length * 2;
            o.write(new byte[]{'R', 'I', 'F', 'F'});
            le32(o, 36 + dataLen);
            o.write(new byte[]{'W', 'A', 'V', 'E', 'f', 'm', 't', ' '});
            le32(o, 16);
            le16(o, 1);
            le16(o, 1);
            le32(o, SR);
            le32(o, SR * 2);
            le16(o, 2);
            le16(o, 16);
            o.write(new byte[]{'d', 'a', 't', 'a'});
            le32(o, dataLen);
            for (float v : s) {
                int x = (int) (Math.max(-1f, Math.min(1f, v)) * 32767);
                le16(o, x);
            }
        } finally {
            o.close();
        }
        if (!tmp.renameTo(f)) throw new IOException("rename failed");
    }

    private static void le16(OutputStream o, int v) throws IOException { o.write(v & 255); o.write((v >> 8) & 255); }

    private static void le32(OutputStream o, int v) throws IOException { le16(o, v); le16(o, v >> 16); }
}
