package com.muzahid.stylishkb;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Setup screen + theme settings (presets and custom colours). */
public class MainActivity extends Activity {

    private Typeface sabbir;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView heading(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(19);
        t.setTextColor(Color.rgb(240, 200, 120));
        t.setTypeface(sabbir);
        t.setPadding(0, dp(20), 0, dp(8));
        return t;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(4), 0, dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sabbir = Typeface.createFromAsset(getAssets(), "fonts/sabbir.ttf");
        Typeface greatVibes = Typeface.createFromAsset(
            getAssets(), "fonts/greatvibes.ttf");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(23, 20, 31));
        root.setPadding(dp(22), dp(22), dp(22), dp(30));

        TextView title = new TextView(this);
        title.setText("Stylish Keyboard");
        title.setTypeface(greatVibes);
        title.setTextSize(42);
        title.setTextColor(Color.rgb(240, 200, 120));
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView bn = new TextView(this);
        bn.setText("বাংলা থ্রিলার গল্প");
        bn.setTypeface(sabbir);
        bn.setTextSize(28);
        bn.setTextColor(Color.rgb(245, 240, 230));
        bn.setGravity(Gravity.CENTER);
        root.addView(bn);

        TextView info = new TextView(this);
        info.setText("\n১. নিচের বাটনে কীবোর্ডটা চালু করো\n"
            + "২. তারপর কীবোর্ড বেছে নাও\n"
            + "৩. স্পেসবারে বাঁয়ে/ডানে স্লাইড করলে প্রভাত ⇄ English ⇄ ফনেটিক বদলাবে\n"
            + "৪. ইংরেজি স্টাইলিশ ইউনিকোড অক্ষরে যাবে — ওপাশেও স্টাইলেই দেখাবে\n"
            + "৫. বাংলা লিখে ‘ছবি পাঠাও’ চাপলে সরলতা ফন্টের ছবি হয়ে যাবে\n"
            + "৬. X/C/V লং-প্রেসে কাট/কপি/পেস্ট, উপরের সারিতে ইমোজি, "
            + "ক্লিপবোর্ড, চিহ্ন আর থিম\n");
        info.setTextSize(15);
        info.setTextColor(Color.rgb(245, 240, 230));
        root.addView(info);

        Button enable = button("কীবোর্ড চালু করো (Settings)");
        enable.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        root.addView(enable);

        Button pick = button("কীবোর্ড বেছে নাও");
        pick.setOnClickListener(v -> {
            InputMethodManager imm =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        root.addView(pick);

        EditText test = new EditText(this);
        test.setHint("এখানে টাইপ করে টেস্ট করো…");
        test.setTextColor(Color.rgb(245, 240, 230));
        test.setHintTextColor(Color.rgb(160, 150, 170));
        root.addView(test);

        root.addView(heading("থিম বেছে নাও"));
        for (int i = 0; i < Themes.PRESETS.length; i++) {
            final int idx = i;
            Themes.Theme t = Themes.PRESETS[i];
            Button b = button(t.name);
            b.setTypeface(sabbir);
            b.setTextColor(t.text);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(t.key);
            bg.setCornerRadius(dp(10));
            bg.setStroke(dp(2), t.accent);
            b.setBackground(bg);
            b.setOnClickListener(v -> {
                Themes.savePreset(this, idx);
                Toast.makeText(this, "থিম: " + t.name, Toast.LENGTH_SHORT).show();
            });
            root.addView(b);
        }

        root.addView(heading("কাস্টম থিম — নিজের রঙ বেছে নাও"));
        String[][] parts = {
            {"bg", "পেছনের রঙ (background)"},
            {"key", "কী-এর রঙ"},
            {"text", "অক্ষরের রঙ"},
            {"accent", "সোনালি/অ্যাকসেন্ট রঙ"},
        };
        for (String[] part : parts) {
            TextView label = new TextView(this);
            label.setText(part[1]);
            label.setTextColor(Color.rgb(245, 240, 230));
            label.setTypeface(sabbir);
            label.setPadding(0, dp(12), 0, dp(4));
            root.addView(label);

            LinearLayout grid = new LinearLayout(this);
            grid.setOrientation(LinearLayout.VERTICAL);
            int perRow = 8;
            for (int r = 0; r * perRow < Themes.PALETTE.length; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (int c = 0; c < perRow
                        && r * perRow + c < Themes.PALETTE.length; c++) {
                    final int colour = Themes.PALETTE[r * perRow + c];
                    Button swatch = new Button(this);
                    swatch.setText("");
                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(colour);
                    bg.setCornerRadius(dp(8));
                    bg.setStroke(dp(1), Color.rgb(120, 115, 135));
                    swatch.setBackground(bg);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, dp(40), 1f);
                    lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                    swatch.setLayoutParams(lp);
                    swatch.setOnClickListener(v -> {
                        Themes.saveCustom(this, part[0], colour);
                        Toast.makeText(this, "কাস্টম থিম সেভ হলো",
                            Toast.LENGTH_SHORT).show();
                    });
                    row.addView(swatch);
                }
                grid.addView(row);
            }
            root.addView(grid);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }
}
