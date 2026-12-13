package com.muzahid.stylishkb;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/** Keyboard colour themes, presets plus a custom theme whose
 *  colours the user picks in the app's settings screen. */
public class Themes {

    public static class Theme {
        public final String name;
        public final int bg, key, special, text, accent;
        public Theme(String name, int bg, int key, int special, int text, int accent) {
            this.name = name; this.bg = bg; this.key = key;
            this.special = special; this.text = text; this.accent = accent;
        }
    }

    private static int c(int r, int g, int b) { return Color.rgb(r, g, b); }

    public static final Theme[] PRESETS = {
        new Theme("বেগুনি", c(23,20,31), c(54,48,68), c(38,33,50),
            c(245,240,230), c(240,200,120)),
        new Theme("সবুজ-লাল", c(10,40,28), c(22,66,46), c(14,50,34),
            c(240,248,240), c(230,60,60)),
        new Theme("সমুদ্র", c(8,32,52), c(20,58,86), c(12,44,68),
            c(235,245,255), c(90,200,230)),
        new Theme("সূর্যাস্ত", c(46,20,26), c(84,40,44), c(64,28,34),
            c(255,240,230), c(255,150,70)),
        new Theme("গোলাপি", c(48,22,38), c(88,44,68), c(66,32,52),
            c(255,238,246), c(255,130,180)),
        new Theme("AMOLED", c(0,0,0), c(28,28,30), c(18,18,20),
            c(245,245,245), c(120,220,160)),
        new Theme("হালকা", c(232,232,238), c(255,255,255), c(210,212,222),
            c(30,30,40), c(90,80,200)),
        new Theme("কাগজ", c(244,236,220), c(255,250,238), c(226,214,192),
            c(60,48,36), c(180,90,40)),
    };

    /** Palette offered for each part of the custom theme. */
    public static final int[] PALETTE = {
        c(23,20,31), c(10,40,28), c(8,32,52), c(46,20,26), c(48,22,38),
        c(0,0,0), c(232,232,238), c(244,236,220), c(54,48,68), c(22,66,46),
        c(20,58,86), c(84,40,44), c(255,255,255), c(240,200,120),
        c(230,60,60), c(90,200,230), c(255,150,70), c(255,130,180),
        c(120,220,160), c(90,80,200), c(245,240,230), c(30,30,40),
    };

    public static Theme current(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences("kb", Context.MODE_PRIVATE);
        int idx = p.getInt("theme", 0);
        if (idx >= 0 && idx < PRESETS.length) return PRESETS[idx];
        Theme base = PRESETS[0];
        return new Theme("কাস্টম",
            p.getInt("custom_bg", base.bg),
            p.getInt("custom_key", base.key),
            p.getInt("custom_key", base.key),
            p.getInt("custom_text", base.text),
            p.getInt("custom_accent", base.accent));
    }

    public static void savePreset(Context ctx, int idx) {
        ctx.getSharedPreferences("kb", Context.MODE_PRIVATE).edit()
            .putInt("theme", idx).apply();
    }

    public static void saveCustom(Context ctx, String part, int colour) {
        ctx.getSharedPreferences("kb", Context.MODE_PRIVATE).edit()
            .putInt("theme", -1).putInt("custom_" + part, colour).apply();
    }
}
