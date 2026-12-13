package com.muzahid.stylishkb;

import java.util.LinkedHashMap;
import java.util.Map;

/** Phonetic Bengali conversion: ami -> আমি, bangla -> বাংলা.
 *  Pure Java (no Android imports) so it can be unit-tested on a desktop. */
public class Phonetic {

    // Consonants, longest tokens first (insertion order matters).
    private static final Map<String, String> CONS = new LinkedHashMap<>();
    // Vowels: token -> {independent form, kar (sign) form}
    private static final Map<String, String[]> VOWELS = new LinkedHashMap<>();
    // Signs that attach to the previous letter.
    private static final Map<String, String> SIGNS = new LinkedHashMap<>();

    static {
        CONS.put("chh", "ছ");
        CONS.put("kh", "খ"); CONS.put("gh", "ঘ"); CONS.put("Ng", "ঙ");
        CONS.put("ch", "ছ"); CONS.put("jh", "ঝ");
        CONS.put("Th", "ঠ"); CONS.put("Dh", "ঢ");
        CONS.put("th", "থ"); CONS.put("dh", "ধ");
        CONS.put("ph", "ফ"); CONS.put("bh", "ভ");
        CONS.put("sh", "শ"); CONS.put("Sh", "ষ"); CONS.put("Rh", "ঢ়");
        CONS.put("k", "ক"); CONS.put("g", "গ"); CONS.put("c", "চ");
        CONS.put("j", "জ"); CONS.put("T", "ট"); CONS.put("D", "ড");
        CONS.put("t", "ত"); CONS.put("d", "দ"); CONS.put("n", "ন");
        CONS.put("N", "ণ"); CONS.put("p", "প"); CONS.put("f", "ফ");
        CONS.put("b", "ব"); CONS.put("v", "ভ"); CONS.put("m", "ম");
        CONS.put("z", "য"); CONS.put("y", "য়"); CONS.put("r", "র");
        CONS.put("R", "ড়"); CONS.put("l", "ল"); CONS.put("S", "শ");
        CONS.put("s", "স"); CONS.put("h", "হ"); CONS.put("x", "ক্স");

        VOWELS.put("rri", new String[]{"ঋ", "ৃ"});
        VOWELS.put("oi", new String[]{"ঐ", "ৈ"});
        VOWELS.put("ou", new String[]{"ঔ", "ৌ"});
        VOWELS.put("aa", new String[]{"আ", "া"});
        VOWELS.put("a", new String[]{"আ", "া"});
        VOWELS.put("A", new String[]{"আ", "া"});
        VOWELS.put("i", new String[]{"ই", "ি"});
        VOWELS.put("I", new String[]{"ঈ", "ী"});
        VOWELS.put("u", new String[]{"উ", "ু"});
        VOWELS.put("U", new String[]{"ঊ", "ূ"});
        VOWELS.put("e", new String[]{"এ", "ে"});
        VOWELS.put("E", new String[]{"এ", "ে"});
        VOWELS.put("o", new String[]{"ও", "ো"});
        VOWELS.put("O", new String[]{"ও", "ো"});

        SIGNS.put("ng", "ং");
        SIGNS.put("qq", "ঁ");
        SIGNS.put(":", "ঃ");
        SIGNS.put("^", "ঁ");
    }

    private static String match(Map<String, ?> map, String s, int i) {
        for (String token : map.keySet()) {
            if (s.startsWith(token, i)) return token;
        }
        return null;
    }

    public static String convert(String latin) {
        StringBuilder out = new StringBuilder();
        boolean pendingCons = false; // last thing was a consonant with no vowel yet
        boolean breakConjunct = false;
        String lastCons = "";
        int i = 0;
        while (i < latin.length()) {
            char ch = latin.charAt(i);
            if (ch == '`') { breakConjunct = true; i++; continue; }

            String sign = match(SIGNS, latin, i);
            if (sign != null) {
                out.append(SIGNS.get(sign));
                pendingCons = false;
                i += sign.length();
                continue;
            }

            String vowel = match(VOWELS, latin, i);
            if (vowel != null) {
                String[] forms = VOWELS.get(vowel);
                if (pendingCons) {
                    // "o" between consonants is the inherent vowel (kemon =
                    // কেমন, not কেমোন); word-final "o" is ো (bhalo = ভালো).
                    boolean inherentO = vowel.equals("o")
                        && i + vowel.length() < latin.length()
                        && match(VOWELS, latin, i + vowel.length()) == null
                        && match(CONS, latin, i + vowel.length()) != null;
                    if (!inherentO) out.append(forms[1]);
                } else {
                    out.append(forms[0]);
                }
                pendingCons = false;
                i += vowel.length();
                continue;
            }

            String cons = match(CONS, latin, i);
            if (cons != null) {
                String bn = CONS.get(cons);
                if (pendingCons && !breakConjunct) {
                    out.append("্");
                    if (cons.equals("kh") && lastCons.equals("ক")) bn = "ষ"; // kkh = ক্ষ
                }
                out.append(bn);
                lastCons = bn;
                pendingCons = true;
                breakConjunct = false;
                i += cons.length();
                continue;
            }

            out.append(ch);
            pendingCons = false;
            i++;
        }
        return out.toString();
    }
}
