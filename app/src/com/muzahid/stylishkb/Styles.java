package com.muzahid.stylishkb;

/** Unicode stylish-text mapping tables. Each style maps a-z A-Z 0-9 to
 *  look-alike Unicode characters that render stylishly on any phone. */
public class Styles {

    public static final String[] NAMES = {
        "Normal", "Script", "Italic", "Bold", "Fraktur",
        "Double", "Circled", "Wide", "SmallCaps"
    };

    public static final String[] PREVIEWS = {
        "Abc", "\uD835\uDC9C\uD835\uDCB7\uD835\uDCB8", "\uD835\uDC34\uD835\uDC4F\uD835\uDC50",
        "\uD835\uDC00\uD835\uDC1B\uD835\uDC1C", "\uD835\uDD04\uD835\uDD1F\uD835\uDD20",
        "\uD835\uDD38\uD835\uDD53\uD835\uDD54", "\u24B6\u24D1\u24D2",
        "\uFF21\uFF42\uFF43", "A\u0299\u1D04"
    };

    private static String cp(int codePoint) {
        return new String(Character.toChars(codePoint));
    }

    private static final String SMALL_CAPS =
        "\u1D00\u0299\u1D04\u1D05\u1D07\uA730\u0262\u029C\u026A\u1D0A\u1D0B\u029F\u1D0D" +
        "\u0274\u1D0F\u1D18q\u0280\uA731\u1D1B\u1D1C\u1D20\u1D21x\u028F\u1D22";

    /** Map one ASCII letter/digit to the given style. Unmapped chars pass through. */
    public static String map(char c, int style) {
        boolean upper = c >= 'A' && c <= 'Z';
        boolean lower = c >= 'a' && c <= 'z';
        boolean digit = c >= '0' && c <= '9';
        if (!upper && !lower && !digit) return String.valueOf(c);
        int ui = upper ? c - 'A' : 0;
        int li = lower ? c - 'a' : 0;
        int di = digit ? c - '0' : 0;

        switch (style) {
            case 1: // Bold script
                if (upper) return cp(0x1D4D0 + ui);
                if (lower) return cp(0x1D4EA + li);
                return String.valueOf(c);
            case 2: // Italic serif
                if (upper) return cp(0x1D434 + ui);
                if (lower) return c == 'h' ? "\u210E" : cp(0x1D44E + li);
                return String.valueOf(c);
            case 3: // Bold
                if (upper) return cp(0x1D400 + ui);
                if (lower) return cp(0x1D41A + li);
                return cp(0x1D7CE + di);
            case 4: // Fraktur
                if (upper) {
                    switch (c) {
                        case 'C': return "\u212D";
                        case 'H': return "\u210C";
                        case 'I': return "\u2111";
                        case 'R': return "\u211C";
                        case 'Z': return "\u2128";
                        default: return cp(0x1D504 + ui);
                    }
                }
                if (lower) return cp(0x1D51E + li);
                return String.valueOf(c);
            case 5: // Double-struck
                if (upper) {
                    switch (c) {
                        case 'C': return "\u2102";
                        case 'H': return "\u210D";
                        case 'N': return "\u2115";
                        case 'P': return "\u2119";
                        case 'Q': return "\u211A";
                        case 'R': return "\u211D";
                        case 'Z': return "\u2124";
                        default: return cp(0x1D538 + ui);
                    }
                }
                if (lower) return cp(0x1D552 + li);
                return cp(0x1D7D8 + di);
            case 6: // Circled
                if (upper) return cp(0x24B6 + ui);
                if (lower) return cp(0x24D0 + li);
                return di == 0 ? "\u24EA" : cp(0x2460 + di - 1);
            case 7: // Fullwidth
                if (upper) return cp(0xFF21 + ui);
                if (lower) return cp(0xFF41 + li);
                return cp(0xFF10 + di);
            case 8: // Small caps (lowercase becomes small cap, uppercase stays)
                if (lower) return String.valueOf(SMALL_CAPS.charAt(li));
                return String.valueOf(c);
            default:
                return String.valueOf(c);
        }
    }
}
