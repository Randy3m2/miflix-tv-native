package com.miflix.native2.data;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** League-scoped title matcher. Never resolve a stream or guess from an ambiguous city. */
public final class MatchupTeams {
    private MatchupTeams() {}
    // IDs are the same as the bundled calendar catalog. Code and aliases are independent of CDN paths.
    private static final String NBA =
        "1|ATL|Hawks;2|BOS|Celtics;17|BKN|Nets,BK,BRK;30|CHA|Hornets;4|CHI|Bulls;5|CLE|Cavaliers,Cavs;6|DAL|Mavericks,Mavs;7|DEN|Nuggets;8|DET|Pistons;9|GSW|Warriors,GS;10|HOU|Rockets;11|IND|Pacers;12|LAC|Clippers,Los Angeles Clippers;13|LAL|Lakers;29|MEM|Grizzlies;14|MIA|Heat;15|MIL|Bucks;16|MIN|Timberwolves,Wolves;3|NOP|Pelicans,NO,NOLA;18|NYK|Knicks,NY;25|OKC|Thunder;19|ORL|Magic;20|PHI|76ers,Sixers;21|PHX|Suns,PHO;22|POR|Trail Blazers,Blazers;23|SAC|Kings;24|SAS|Spurs,SA;28|TOR|Raptors;26|UTA|Jazz,UTAH;27|WAS|Wizards,WSH";
    private static final String MLB =
        "108|LAA|Angels;109|ARI|Diamondbacks,Dbacks,D-backs,AZ;110|BAL|Orioles;111|BOS|Red Sox;112|CHC|Cubs;113|CIN|Reds;114|CLE|Guardians;115|COL|Rockies;116|DET|Tigers;117|HOU|Astros;118|KC|Royals,KCR;119|LAD|Dodgers;120|WSH|Nationals,WAS;121|NYM|Mets;133|ATH|Athletics,Oakland Athletics,OAK;134|PIT|Pirates;135|SD|Padres,SDP;136|SEA|Mariners;137|SF|Giants,SFG;138|STL|Cardinals;139|TB|Rays,TBR;140|TEX|Rangers;141|TOR|Blue Jays;142|MIN|Twins;143|PHI|Phillies;144|ATL|Braves;145|CWS|White Sox,CHW;146|MIA|Marlins;147|NYY|Yankees;158|MIL|Brewers";
    public static String normalize(String raw) {
        return Normalizer.normalize(raw, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }
    private static String[] records(String league) {
        return ("NBA".equals(league) ? NBA : "MLB".equals(league) ? MLB : "").split(";");
    }
    public static String code(String league, String id) {
        for (String row : records(league)) {
            String[] p=row.split("\\|");
            if (p.length==3 && p[0].equals(id)) return p[1];
        }
        return "";
    }
    private static int matchLength(String title, String alias) {
        String key=normalize(alias);
        return !key.isEmpty() && (" "+title+" ").contains(" "+key+" ") ? key.length() : 0;
    }
    private static String side(String league, String title, Map<String,String> names) {
        String normal=normalize(title); int best=0; String winner=null; boolean tie=false;
        for (String row : records(league)) {
            String[] p=row.split("\\|"); if(p.length!=3) continue;
            int length=Math.max(matchLength(normal,p[1]),matchLength(normal,names.getOrDefault(p[0],"")));
            for(String alias:p[2].split(",")) length=Math.max(length,matchLength(normal,alias));
            if(length>best) {best=length;winner=p[0];tie=false;}
            else if(length>0 && length==best) tie=true;
        }
        return tie ? null : winner;
    }
    /** Pair in title order; 'at' and '@' are away/home, 'vs' has no implied home order. */
    public static List<String> pair(String league, String title, Map<String,String> names) {
        String[] sides=Pattern.compile("(?i)\\s+(?:vs\\.?|versus|v\\.?|at|contra|en)\\s+|\\s*@\\s*|\\s+[-–—]\\s+").split(title.trim());
        if(sides.length!=2) return Collections.emptyList();
        String left=side(league,sides[0],names), right=side(league,sides[1],names);
        if(left==null || right==null || left.equals(right)) return Collections.emptyList();
        return Arrays.asList(left,right);
    }
}
