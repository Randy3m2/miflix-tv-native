package com.miflix.native2.data;

import java.util.Locale;

/** Trusted Spanish-only library policy; only the separate Lite package may use it. */
public final class LitePlaybackPolicy {
    private LitePlaybackPolicy() {}
    public static final int MAX_SOURCES=5;
    public static final int BUFFER_BYTES=16*1024*1024;
    public static int audioRank(String language,String label,boolean defaultTrack) {
        int spanish=SpanishAudioRP83.rank(language,label);
        if(spanish>=0) return spanish;
        String code=language==null ? "" : language.trim().toLowerCase(Locale.ROOT);
        String name=label==null ? "" : label.toLowerCase(Locale.ROOT);
        if(!(code.isEmpty() || code.equals("und") || code.equals("unknown") || code.equals("mul"))) return -1;
        if(name.matches(".*\\b(english|ingl[eé]s|eng|french|franc[eé]s|portugu[eê]s|portuguese|japanese|japon[eé]s)\\b.*")) return -1;
        return defaultTrack ? 3 : 4;
    }
    public static String subtitle(String requested) {return "off".equals(requested) ? "off" : "es";}
    public static int qualityRank(int height) {
        if(height==1080) return 0;
        if(height==720) return 1;
        if(height<=1080) return 2;
        return 3; // keep UHD as fallback if no smaller stream exists
    }
}
