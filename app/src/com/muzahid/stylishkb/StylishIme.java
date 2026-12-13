package com.muzahid.stylishkb;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputContentInfo;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** Stylish Keyboard IME.
 *
 *  One canvas-drawn view for the whole keyboard (no per-key widgets), which
 *  is what makes it fast: a tap only redraws, layouts are rebuilt only when
 *  the mode/panel/theme changes.
 *
 *  Modes (slide on the spacebar to switch): Probhat Bengali, English with
 *  Unicode stylish styles, phonetic Bengali. */
public class StylishIme extends InputMethodService {

    static final int MODE_PROBHAT = 0, MODE_ENGLISH = 1, MODE_PHONETIC = 2;
    private static final int PANEL_NONE = 0, PANEL_EMOJI = 1,
        PANEL_THEMES = 2, PANEL_SYMBOLS = 3;
    private static final String[] MODE_NAMES = {"প্রভাত", "English", "ফনেটিক"};

    private int mode = MODE_PROBHAT;
    private int panel = PANEL_NONE;
    private int style = 1;
    private boolean caps = false;
    private boolean bnShift = false;
    private final StringBuilder phoneticBuffer = new StringBuilder();
    private Themes.Theme theme;
    private Typeface sabbir, greatVibes;
    private KbView kbView;

    // Probhat layout: each key is {normal, shifted}.
    private static final String[][][] BN_ROWS = {
        {{"১","!"},{"২","@"},{"৩","#"},{"৪","৳"},{"৫","%"},{"৬","^"},
         {"৭","ঞ"},{"৮","ৎ"},{"৯","("},{"০",")"}},
        {{"দ","ধ"},{"ূ","ঊ"},{"ী","ঈ"},{"র","ড়"},{"ট","ঠ"},{"এ","ঐ"},
         {"ু","উ"},{"ি","ই"},{"ও","ঔ"},{"প","ফ"},{"ে","ৈ"},{"ো","ৌ"}},
        {{"া","অ"},{"স","ষ"},{"ড","ঢ"},{"ত","থ"},{"গ","ঘ"},{"হ","ঃ"},
         {"জ","ঝ"},{"ক","খ"},{"ল","ং"}},
        {{"য়","য"},{"শ","ঢ়"},{"চ","ছ"},{"আ","ঋ"},{"ব","ভ"},{"ন","ণ"},
         {"ম","ঙ"},{"ৃ",","},{"্","ঁ"}}
    };
    private static final String[] EN_ROWS = {
        "1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm"
    };
    private static final String EN_ALT = "1234567890"; // long-press on q..p
    private static final String[] SYMBOL_ROWS = {
        "1234567890", "!@#$%^&*()", "-_=+[]{}|\\", ";:'\"<>,.?/~"
    };
    private static final String[] EMOJIS = {
        "😀","😂","🥰","😍","😎","🤔","😢","😭",
        "😡","👍","👏","🙏","🔥","❤️","💔","🎉",
        "🌙","⭐","☀️","🌧️","⚽","🏏","📚","✍️",
        "☕","🍵","🎂","🚗","✈️","🏠","💡","✅"
    };

    @Override
    public void onCreate() {
        super.onCreate();
        sabbir = Typeface.createFromAsset(getAssets(), "fonts/sabbir.ttf");
        greatVibes = Typeface.createFromAsset(getAssets(), "fonts/greatvibes.ttf");
        SharedPreferences p = getSharedPreferences("kb", MODE_PRIVATE);
        style = p.getInt("style", 1);
        mode = p.getInt("mode", MODE_PROBHAT);
        theme = Themes.current(this);
    }

    private void save() {
        getSharedPreferences("kb", MODE_PRIVATE).edit()
            .putInt("style", style).putInt("mode", mode).apply();
    }

    @Override
    public View onCreateInputView() {
        kbView = new KbView(this);
        return kbView;
    }

    @Override
    public void onStartInputView(android.view.inputmethod.EditorInfo info,
                                 boolean restarting) {
        super.onStartInputView(info, restarting);
        theme = Themes.current(this);
        if (kbView != null) kbView.relayout();
    }

    // ---------- input helpers ----------

    private void commit(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(text, 1);
    }

    private void finishPhonetic() {
        if (phoneticBuffer.length() == 0) return;
        commit(Phonetic.convert(phoneticBuffer.toString()));
        phoneticBuffer.setLength(0);
    }

    private void phoneticType(String latin) {
        phoneticBuffer.append(latin);
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.setComposingText(Phonetic.convert(phoneticBuffer.toString()), 1);
    }

    private void backspace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (mode == MODE_PHONETIC && phoneticBuffer.length() > 0) {
            phoneticBuffer.deleteCharAt(phoneticBuffer.length() - 1);
            if (phoneticBuffer.length() == 0) ic.finishComposingText();
            else ic.setComposingText(Phonetic.convert(phoneticBuffer.toString()), 1);
            return;
        }
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
    }

    private void enter() {
        finishPhonetic();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
    }

    private void switchMode(int delta) {
        finishPhonetic();
        mode = (mode + delta + 3) % 3;
        panel = PANEL_NONE;
        save();
        if (kbView != null) kbView.relayout();
    }

    // ---------- clipboard: long-press X / C / V ----------

    private void clipboardOp(char op) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (op == 'v') {
            finishPhonetic();
            if (cm != null && cm.hasPrimaryClip()
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0)
                    .coerceToText(this);
                if (t != null) commit(t.toString());
            }
            return;
        }
        CharSequence selected = ic.getSelectedText(0);
        boolean hasSelection = selected != null && selected.length() > 0;
        CharSequence before = ic.getTextBeforeCursor(10000, 0);
        CharSequence after = ic.getTextAfterCursor(10000, 0);
        String text = hasSelection ? selected.toString()
            : (before == null ? "" : before.toString())
              + (after == null ? "" : after.toString());
        if (text.isEmpty() || cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText("Stylish Keyboard", text));
        if (op == 'x') {
            if (hasSelection) ic.commitText("", 1);
            else ic.deleteSurroundingText(
                before == null ? 0 : before.length(),
                after == null ? 0 : after.length());
            phoneticBuffer.setLength(0);
        }
        Toast.makeText(this, op == 'x' ? "কাট হলো" : "কপি হলো",
            Toast.LENGTH_SHORT).show();
    }

    // ---------- stylish image ----------

    private void sendAsImage() {
        finishPhonetic();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(10000, 0);
        CharSequence after = ic.getTextAfterCursor(10000, 0);
        String text = ((before == null ? "" : before.toString())
            + (after == null ? "" : after.toString())).trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "আগে লেখাটা লিখো", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File file = renderImage(text);
            Uri uri = Uri.parse(
                "content://com.muzahid.stylishkb.fileprovider/images/"
                + file.getName());
            boolean ok = false;
            if (Build.VERSION.SDK_INT >= 25) {
                InputContentInfo content = new InputContentInfo(uri,
                    new ClipDescription("সরলতা", new String[]{"image/png"}), null);
                ok = ic.commitContent(content,
                    InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null);
            }
            if (ok) {
                ic.deleteSurroundingText(
                    before == null ? 0 : before.length(),
                    after == null ? 0 : after.length());
            } else {
                // Messenger will not take an image straight from the
                // keyboard, so hand it to the share sheet instead.
                shareImage(uri);
            }
        } catch (Exception e) {
            Toast.makeText(this, "ছবি বানাতে সমস্যা হলো", Toast.LENGTH_LONG).show();
        }
    }

    private void shareImage(Uri uri) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/png");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.setClipData(ClipData.newUri(getContentResolver(), "সরলতা", uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        Intent chooser = Intent.createChooser(send, "সরলতা ফন্টের ছবি পাঠাও");
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
            | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(chooser);
    }

    /** Fixed 1200x800 canvas however long the text is: the font shrinks
     *  to fit instead of the picture growing. */
    private File renderImage(String text) throws Exception {
        final int W = 1200, H = 800, PAD = 90;
        boolean bengaliText = false;
        for (char ch : text.toCharArray()) {
            if (ch >= 0x0980 && ch <= 0x09FF) { bengaliText = true; break; }
        }
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(bengaliText ? sabbir : greatVibes);
        paint.setColor(theme.text);

        StaticLayout layout = null;
        for (int size = 150; size >= 26; size -= 4) {
            paint.setTextSize(size);
            layout = StaticLayout.Builder
                .obtain(text, 0, text.length(), paint, W - PAD * 2)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0, 1.3f)
                .setMaxLines(14)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build();
            if (layout.getHeight() <= H - PAD * 2) break;
        }

        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(theme.bg);
        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(4);
        border.setColor(theme.accent);
        canvas.drawRoundRect(28, 28, W - 28, H - 28, 36, 36, border);
        canvas.save();
        canvas.translate(PAD, (H - layout.getHeight()) / 2f);
        layout.draw(canvas);
        canvas.restore();

        File dir = new File(getCacheDir(), "images");
        if (!dir.exists()) dir.mkdirs();
        File file = new File(dir, "sorolota_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream out = new FileOutputStream(file)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        bmp.recycle();
        return file;
    }

    // ---------- the keyboard view ----------

    private static final int A_TEXT = 0, A_SHIFT = 1, A_BACKSPACE = 2,
        A_ENTER = 3, A_SPACE = 4, A_LANG = 5, A_IMAGE = 6, A_EMOJI = 7,
        A_THEMES = 8, A_SYMBOLS = 9, A_CLIPBOARD = 10, A_SETTINGS = 11,
        A_STYLE = 12, A_THEME_PICK = 13, A_CUSTOM_THEME = 14;

    private class Key {
        RectF rect = new RectF();
        String label = "", sub = "", output = "", alt = "";
        int action = A_TEXT, index = 0;
        boolean special = false, accent = false;
        Typeface typeface = null;
        float textDp = 19;
        int bgOverride = 0, textOverride = 0;
    }

    private class KbView extends View {
        private final List<Key> keys = new ArrayList<>();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private Key pressed = null;
        private boolean longConsumed = false, spaceSlid = false;
        private float downX = 0, slideAnchorX = 0;

        KbView(Context ctx) { super(ctx); }

        private float dp(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), (int) dp(332));
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            relayout();
        }

        void relayout() {
            keys.clear();
            if (getWidth() == 0) { invalidate(); return; }
            float w = getWidth();
            float toolbarH = dp(44), bottomH = dp(52);
            buildToolbar(w, toolbarH);
            float midY = toolbarH, midH = getHeight() - toolbarH - bottomH;
            if (panel == PANEL_EMOJI) buildEmoji(w, midY, midH);
            else if (panel == PANEL_THEMES) buildThemes(w, midY, midH);
            else if (panel == PANEL_SYMBOLS) buildSymbols(w, midY, midH);
            else if (mode == MODE_PROBHAT) buildProbhat(w, midY, midH);
            else buildQwerty(w, midY, midH);
            buildBottom(w, getHeight() - bottomH, bottomH);
            invalidate();
        }

        private Key addKey(float x, float y, float kw, float kh, String label,
                           int action) {
            Key k = new Key();
            k.rect.set(x, y, x + kw, y + kh);
            k.label = label;
            k.action = action;
            keys.add(k);
            return k;
        }

        /** Lay out one row: specs are {label, weight} pairs via parallel arrays. */
        private void row(float w, float y, float h, List<Key> rowKeys,
                         List<Float> weights) {
            float total = 0;
            for (float f : weights) total += f;
            float x = 0;
            for (int i = 0; i < rowKeys.size(); i++) {
                float kw = w * weights.get(i) / total;
                Key k = rowKeys.get(i);
                k.rect.set(x, y, x + kw, y + h);
                keys.add(k);
                x += kw;
            }
        }

        private Key spec(String label, int action) {
            Key k = new Key();
            k.label = label;
            k.action = action;
            return k;
        }

        private void buildToolbar(float w, float h) {
            List<Key> row = new ArrayList<>();
            List<Float> wt = new ArrayList<>();
            Key img = spec("✦ ছবি পাঠাও", A_IMAGE);
            img.accent = true; img.typeface = sabbir; img.textDp = 16;
            row.add(img); wt.add(3.2f);
            String[][] tools = {
                {"😀", "" + A_EMOJI}, {"📋", "" + A_CLIPBOARD},
                {"?123", "" + A_SYMBOLS}, {"🎨", "" + A_THEMES},
                {"⚙", "" + A_SETTINGS}};
            for (String[] t : tools) {
                Key k = spec(t[0], Integer.parseInt(t[1]));
                k.special = true; k.textDp = t[0].length() > 2 ? 14 : 18;
                row.add(k); wt.add(1f);
            }
            row(w, 0, h, row, wt);
        }

        private void buildProbhat(float w, float y, float h) {
            float[] rowWeights = {0.72f, 1f, 1f, 1f};
            float totalW = 0;
            for (float f : rowWeights) totalW += f;
            for (int r = 0; r < BN_ROWS.length; r++) {
                float rh = h * rowWeights[r] / totalW;
                List<Key> row = new ArrayList<>();
                List<Float> wt = new ArrayList<>();
                if (r == 2) { row.add(spec("", A_TEXT)); wt.add(0.5f); }
                if (r == 3) {
                    Key shift = spec(bnShift ? "⬆" : "⇧", A_SHIFT);
                    shift.special = true;
                    row.add(shift); wt.add(1.5f);
                }
                for (String[] pair : BN_ROWS[r]) {
                    Key k = spec(bnShift ? pair[1] : pair[0], A_TEXT);
                    k.output = bnShift ? pair[1] : pair[0];
                    k.alt = pair[1];
                    k.sub = bnShift ? "" : pair[1];
                    k.typeface = sabbir;
                    k.textDp = r == 0 ? 16 : 19;
                    row.add(k); wt.add(1f);
                }
                if (r == 2) { row.add(spec("", A_TEXT)); wt.add(0.5f); }
                if (r == 3) {
                    Key bs = spec("⌫", A_BACKSPACE);
                    bs.special = true;
                    row.add(bs); wt.add(1.5f);
                }
                row(w, y, rh, row, wt);
                y += rh;
            }
        }

        private void buildQwerty(float w, float y, float h) {
            boolean english = mode == MODE_ENGLISH;
            if (english) {
                float chipH = dp(38);
                List<Key> chips = new ArrayList<>();
                List<Float> wt = new ArrayList<>();
                for (int i = 0; i < Styles.NAMES.length; i++) {
                    Key k = spec(Styles.PREVIEWS[i], A_STYLE);
                    k.index = i;
                    k.special = i != style;
                    k.accent = i == style;
                    k.textDp = 15;
                    chips.add(k); wt.add(1f);
                }
                row(w, y, chipH, chips, wt);
                y += chipH; h -= chipH;
            }
            float[] rowWeights = {0.72f, 1f, 1f, 1f};
            float totalW = 0;
            for (float f : rowWeights) totalW += f;
            for (int r = 0; r < EN_ROWS.length; r++) {
                float rh = h * rowWeights[r] / totalW;
                List<Key> row = new ArrayList<>();
                List<Float> wt = new ArrayList<>();
                if (r == 2) { row.add(spec("", A_TEXT)); wt.add(0.5f); }
                if (r == 3) {
                    Key shift = spec(caps ? "⬆" : "⇧", A_SHIFT);
                    shift.special = true;
                    row.add(shift); wt.add(1.5f);
                }
                String letters = EN_ROWS[r];
                for (int i = 0; i < letters.length(); i++) {
                    char ch = letters.charAt(i);
                    Key k;
                    if (r == 0) {
                        k = spec(String.valueOf(ch), A_TEXT);
                        k.output = english ? String.valueOf(ch)
                            : bengaliDigit(ch);
                        k.textDp = 16;
                    } else {
                        char out = caps ? Character.toUpperCase(ch) : ch;
                        if (english) {
                            String styled = Styles.map(out, style);
                            k = spec(styled, A_TEXT);
                            k.output = styled;
                        } else {
                            k = spec(String.valueOf(out), A_TEXT);
                            k.output = String.valueOf(out); // latin for phonetic
                        }
                        if (r == 1) k.alt = String.valueOf(EN_ALT.charAt(i));
                        if (ch == 'x' || ch == 'c' || ch == 'v') {
                            k.alt = ""; // long-press = cut/copy/paste
                            k.sub = ch == 'x' ? "✂" : ch == 'c' ? "⧉" : "📋";
                        }
                    }
                    row.add(k); wt.add(1f);
                }
                if (r == 2) { row.add(spec("", A_TEXT)); wt.add(0.5f); }
                if (r == 3) {
                    Key bs = spec("⌫", A_BACKSPACE);
                    bs.special = true;
                    row.add(bs); wt.add(1.5f);
                }
                row(w, y, rh, row, wt);
                y += rh;
            }
        }

        private String bengaliDigit(char ch) {
            return String.valueOf("০১২৩৪৫৬৭৮৯".charAt(ch - '0'));
        }

        private void buildSymbols(float w, float y, float h) {
            float rh = h / SYMBOL_ROWS.length;
            for (String symbols : SYMBOL_ROWS) {
                List<Key> row = new ArrayList<>();
                List<Float> wt = new ArrayList<>();
                for (char ch : symbols.toCharArray()) {
                    Key k = spec(String.valueOf(ch), A_TEXT);
                    k.output = String.valueOf(ch);
                    k.textDp = 17;
                    row.add(k); wt.add(1f);
                }
                if (symbols == SYMBOL_ROWS[SYMBOL_ROWS.length - 1]) {
                    Key bs = spec("⌫", A_BACKSPACE);
                    bs.special = true;
                    row.add(bs); wt.add(1.5f);
                }
                row(w, y, rh, row, wt);
                y += rh;
            }
        }

        private void buildEmoji(float w, float y, float h) {
            int cols = 8, rows = EMOJIS.length / cols;
            float rh = h / rows;
            for (int r = 0; r < rows; r++) {
                List<Key> row = new ArrayList<>();
                List<Float> wt = new ArrayList<>();
                for (int c = 0; c < cols; c++) {
                    String e = EMOJIS[r * cols + c];
                    Key k = spec(e, A_TEXT);
                    k.output = e;
                    k.textDp = 22;
                    row.add(k); wt.add(1f);
                }
                row(w, y, rh, row, wt);
                y += rh;
            }
        }

        private void buildThemes(float w, float y, float h) {
            int cols = 3;
            int rows = (Themes.PRESETS.length + 1 + cols - 1) / cols;
            float rh = h / rows;
            List<Key> all = new ArrayList<>();
            for (int i = 0; i < Themes.PRESETS.length; i++) {
                Key k = spec(Themes.PRESETS[i].name, A_THEME_PICK);
                k.index = i;
                k.bgOverride = Themes.PRESETS[i].key;
                k.textOverride = Themes.PRESETS[i].text;
                k.typeface = sabbir;
                all.add(k);
            }
            Key custom = spec("কাস্টম থিম ⚙", A_CUSTOM_THEME);
            custom.special = true;
            custom.typeface = sabbir;
            all.add(custom);
            for (int r = 0; r < rows; r++) {
                List<Key> row = new ArrayList<>();
                List<Float> wt = new ArrayList<>();
                for (int c = 0; c < cols && r * cols + c < all.size(); c++) {
                    row.add(all.get(r * cols + c)); wt.add(1f);
                }
                row(w, y, rh, row, wt);
                y += rh;
            }
        }

        private void buildBottom(float w, float y, float h) {
            List<Key> row = new ArrayList<>();
            List<Float> wt = new ArrayList<>();
            Key lang = spec("🌐", A_LANG);
            lang.special = true;
            row.add(lang); wt.add(1.2f);
            Key comma = spec(",", A_TEXT);
            comma.output = ",";
            row.add(comma); wt.add(0.8f);
            Key space = spec(MODE_NAMES[mode] + "  ⇆", A_SPACE);
            space.typeface = mode == MODE_ENGLISH ? null : sabbir;
            space.textDp = 15;
            row.add(space); wt.add(4.2f);
            Key dot = spec(mode == MODE_ENGLISH ? "." : "।", A_TEXT);
            dot.output = mode == MODE_ENGLISH ? "." : "।";
            dot.typeface = sabbir;
            row.add(dot); wt.add(0.8f);
            Key enter = spec("⏎", A_ENTER);
            enter.special = true;
            row.add(enter); wt.add(1.4f);
            row(w, y, h, row, wt);
        }

        // ---------- drawing ----------

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawColor(theme.bg);
            float inset = dp(3), radius = dp(8);
            for (Key k : keys) {
                if (k.label.isEmpty()) continue;
                RectF r = new RectF(k.rect.left + inset, k.rect.top + inset,
                    k.rect.right - inset, k.rect.bottom - inset);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(k.bgOverride != 0 ? k.bgOverride
                    : k.accent ? theme.accent
                    : k.special ? theme.special : theme.key);
                canvas.drawRoundRect(r, radius, radius, paint);
                if (k == pressed) {
                    paint.setColor(Color.argb(70, 255, 255, 255));
                    canvas.drawRoundRect(r, radius, radius, paint);
                }
                paint.setColor(k.textOverride != 0 ? k.textOverride
                    : k.accent ? theme.bg : theme.text);
                paint.setTypeface(k.typeface);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(dp(k.textDp));
                Paint.FontMetrics fm = paint.getFontMetrics();
                canvas.drawText(k.label, r.centerX(),
                    r.centerY() - (fm.ascent + fm.descent) / 2, paint);
                if (!k.sub.isEmpty()) {
                    paint.setTextSize(dp(10));
                    paint.setAlpha(160);
                    paint.setTextAlign(Paint.Align.RIGHT);
                    canvas.drawText(k.sub, r.right - dp(5), r.top + dp(13), paint);
                    paint.setAlpha(255);
                }
            }
            // Key preview popup, like other keyboards.
            if (pressed != null && pressed.action == A_TEXT
                    && !pressed.label.isEmpty() && pressed.label.length() <= 3) {
                float pw = Math.max(pressed.rect.width(), dp(52));
                float ph = dp(56);
                RectF pop = new RectF(
                    pressed.rect.centerX() - pw / 2, pressed.rect.top - ph - dp(4),
                    pressed.rect.centerX() + pw / 2, pressed.rect.top - dp(4));
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(theme.accent);
                canvas.drawRoundRect(pop, radius, radius, paint);
                paint.setColor(theme.bg);
                paint.setTypeface(pressed.typeface);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(dp(26));
                Paint.FontMetrics fm = paint.getFontMetrics();
                canvas.drawText(pressed.label, pop.centerX(),
                    pop.centerY() - (fm.ascent + fm.descent) / 2, paint);
            }
        }

        // ---------- touch ----------

        private Key keyAt(float x, float y) {
            for (Key k : keys) {
                if (!k.label.isEmpty() && k.rect.contains(x, y)) return k;
            }
            return null;
        }

        private final Runnable repeatBackspace = new Runnable() {
            @Override public void run() {
                backspace();
                handler.postDelayed(this, 55);
            }
        };

        private final Runnable longPress = () -> {
            if (pressed == null) return;
            if (pressed.action == A_BACKSPACE) {
                longConsumed = true;
                handler.post(repeatBackspace);
            } else if (isClipboardKey(pressed)) {
                longConsumed = true;
                clipboardOp(pressed.output.toLowerCase().charAt(0));
                invalidate();
            } else if (!pressed.alt.isEmpty()) {
                longConsumed = true;
                typeText(pressed.alt);
                invalidate();
            }
        };

        private boolean isClipboardKey(Key k) {
            if (panel != PANEL_NONE || mode == MODE_PROBHAT) return false;
            String o = k.output.toLowerCase();
            return o.equals("x") || o.equals("c") || o.equals("v");
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pressed = keyAt(e.getX(), e.getY());
                    longConsumed = false;
                    spaceSlid = false;
                    downX = slideAnchorX = e.getX();
                    if (pressed != null) {
                        handler.postDelayed(longPress, 380);
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (pressed != null && pressed.action == A_SPACE) {
                        float dx = e.getX() - slideAnchorX;
                        if (Math.abs(dx) > dp(42)) {
                            spaceSlid = true;
                            slideAnchorX = e.getX();
                            handler.removeCallbacks(longPress);
                            switchMode(dx > 0 ? 1 : -1);
                            pressed = keyAt(e.getX(), e.getY());
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(longPress);
                    handler.removeCallbacks(repeatBackspace);
                    Key k = pressed;
                    pressed = null;
                    invalidate();
                    if (e.getActionMasked() == MotionEvent.ACTION_UP
                            && k != null && !longConsumed && !spaceSlid) {
                        tap(k);
                    }
                    return true;
            }
            return super.onTouchEvent(e);
        }

        private void typeText(String text) {
            if (panel == PANEL_NONE && mode == MODE_PHONETIC
                    && text.length() == 1
                    && (Character.isLetterOrDigit(text.charAt(0))
                        || text.equals("`") || text.equals(":")
                        || text.equals("^"))) {
                phoneticType(text);
            } else {
                finishPhonetic();
                commit(text);
            }
        }

        private void tap(Key k) {
            switch (k.action) {
                case A_TEXT:
                    if (k.output.isEmpty()) return;
                    typeText(k.output);
                    if (mode == MODE_PROBHAT && bnShift && panel == PANEL_NONE) {
                        bnShift = false;
                        relayout();
                    }
                    break;
                case A_SHIFT:
                    if (mode == MODE_PROBHAT) bnShift = !bnShift;
                    else caps = !caps;
                    relayout();
                    break;
                case A_BACKSPACE: backspace(); break;
                case A_ENTER: enter(); break;
                case A_SPACE:
                    if (mode == MODE_PHONETIC && phoneticBuffer.length() > 0) {
                        finishPhonetic();
                        commit(" ");
                    } else {
                        commit(" ");
                    }
                    break;
                case A_LANG: switchMode(1); break;
                case A_IMAGE: sendAsImage(); break;
                case A_EMOJI:
                    panel = panel == PANEL_EMOJI ? PANEL_NONE : PANEL_EMOJI;
                    relayout();
                    break;
                case A_THEMES:
                    panel = panel == PANEL_THEMES ? PANEL_NONE : PANEL_THEMES;
                    relayout();
                    break;
                case A_SYMBOLS:
                    panel = panel == PANEL_SYMBOLS ? PANEL_NONE : PANEL_SYMBOLS;
                    relayout();
                    break;
                case A_CLIPBOARD: clipboardOp('v'); break;
                case A_SETTINGS:
                case A_CUSTOM_THEME: {
                    Intent i = new Intent(StylishIme.this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    break;
                }
                case A_STYLE:
                    style = k.index;
                    save();
                    relayout();
                    break;
                case A_THEME_PICK:
                    Themes.savePreset(StylishIme.this, k.index);
                    theme = Themes.current(StylishIme.this);
                    panel = PANEL_NONE;
                    relayout();
                    break;
            }
        }
    }
}
