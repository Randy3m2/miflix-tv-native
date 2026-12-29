package com.miflix.native2.data;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Provider-specific aliases. ISO "la"/"lat" mean Latin elsewhere, not Spanish. */
public final class MandanguitaLanguage {
    private MandanguitaLanguage() {}
    private static final Pattern REGIONAL = Pattern.compile("^(?:es|spa|esp)[ -]?(?:419|la|lat|latam|latino|latina|latinoamericano|latin american|mx|ar|co|do|cl|pe|ve|ec|uy|py|bo|cr|cu|gt|hn|ni|pa|pr|sv|us|bz|gq|ic)$");
    private static final Pattern LATINO_LABEL = Pattern.compile("^(?:audio )?(?:la|lat|latam|latino|latina|latinoamerica(?:no|na)?|latin america(?:n)?|latin american spanish|spanish latin american|(?:espanol|spanish|castellano) (?:de )?(?:latino|latina|latam|latinoamerica(?:no|na)?|america latina|latin america(?:n)?))(?: audio)?$");
    private static String normalize(String raw) {
        return Normalizer.normalize(raw==null?"":raw,Normalizer.Form.NFD).replaceAll("\\p{M}+","")
            .toLowerCase(Locale.ROOT).trim().replace('_','-');
    }
    /** Normalize single structured language tokens, never release titles or arbitrary filenames. */
    public static String canonical(String raw) {
        String v=normalize(raw);
        if(REGIONAL.matcher(v).matches() || LATINO_LABEL.matcher(v.replace('-',' ')).matches()
            || v.equals("eslat") || v.equals("eslatam") || v.equals("esp-lat")) return "es-419";
        if(v.equals("es-es") || v.equals("spa-es") || v.equals("esp-es") || v.equals("castellano")
            || v.equals("castilian") || v.equals("espanol de espana")) return "es-ES";
        if(v.equals("es") || v.equals("spa") || v.equals("esp") || v.equals("spanish") || v.equals("espanol")) return "es";
        return raw==null?"":raw;
    }
    public static boolean ambiguous(String code) {
        String v=normalize(code);
        return v.isEmpty() || v.equals("und") || v.equals("unknown") || v.equals("mul") || v.equals("undefined");
    }
    public static boolean foreignLabel(String label) {
        String name=normalize(label);
        return name.matches("^(en|fr|pt|ja|de|it|ru|ko|zh)(?:[- ]\\w+)?$") || name.matches(".*\\b(english|ingles|eng|french|frances|portuguese|portugues|japanese|japones|german|aleman|italian|italiano|russian|ruso|korean|coreano|chinese|chino|latin language)\\b.*");
    }
    /** Known foreign language codes always win over an erroneous Spanish label. */
    public static int trackRank(String code,String label) {
        String language=ambiguous(code) ? "und" : canonical(code);
        if(ambiguous(code) && foreignLabel(label)) return -1;
        int explicit=SpanishAudioRP83.rank(language,label);
        if(explicit>=0) return explicit;
        if(!ambiguous(code)) return -1;
        // A compact label may carry the missing language tag (not a film title).
        String normalized=normalize(label).replaceAll("(?i)\\s*[·|]\\s*.*$","").trim();
        String fromLabel=canonical(normalized);
        return SpanishAudioRP83.rank(fromLabel,null);
    }
}
