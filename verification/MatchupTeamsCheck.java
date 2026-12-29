import com.miflix.native2.data.MatchupTeams;
import java.nio.file.*;
import java.util.*;
public class MatchupTeamsCheck {
 static void check(Object actual,Object expected) {
   if(!Objects.equals(actual,expected)) throw new AssertionError(actual+" != "+expected);
 }
 public static void main(String[] args) {
   Map<String,String> nba=new HashMap<>(),mlb=new HashMap<>();
   nba.put("9","Golden State Warriors");nba.put("3","New Orleans Pelicans");
   mlb.put("147","New York Yankees");mlb.put("111","Boston Red Sox");
   check(MatchupTeams.pair("NBA","NBA: GSW vs NOP",nba),Arrays.asList("9","3"));
   check(MatchupTeams.pair("NBA","Golden State Warriors @ New Orleans Pelicans",nba),Arrays.asList("9","3"));
   check(MatchupTeams.pair("MLB","New York Yankees vs Boston Red Sox",mlb),Arrays.asList("147","111"));
   check(MatchupTeams.pair("MLB","BOS at NYY",mlb),Arrays.asList("111","147"));
   check(MatchupTeams.pair("MLB","LA vs NY",mlb),Collections.emptyList());
   check(MatchupTeams.pair("MLB","TOR vs TOR",mlb),Collections.emptyList());
   check(MatchupTeams.pair("NBA","NYY vs BOS",nba),Collections.emptyList());
   check(MatchupTeams.pair("NBA","Warriors vs Pelicans vs Lakers",nba),Collections.emptyList());
   for(String line:FilesRead.lines(args[0])) {
      String[] parts=line.split("\\t");
      Map<String,String> roster=parts[0].equals("NBA")?nba:mlb;
      roster.put(parts[1],parts[2]);
      if(MatchupTeams.code(parts[0],parts[1]).isEmpty()) throw new AssertionError("Missing team: "+line);
   }
   check(nba.size(),30);check(mlb.size(),30);
   System.out.println("PASS: NBA/MLB aliases, order, ambiguous matchups, 60 catalog teams");
 }
 static class FilesRead {
   static List<String> lines(String file) {try{return Files.readAllLines(Paths.get(file));}catch(Exception e){throw new RuntimeException(e);}}
 }
}
