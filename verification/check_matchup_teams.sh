#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
python3 - "$work/teams.tsv" <<'PY'
import json,sys
with open(sys.argv[1],"w") as f:
    for t in json.load(open("app/src/main/assets/calendar_teams_rp120.json")):
        if t["league"] in ("NBA","MLB"):
            print(t["league"],t["id"],t["name"],sep="\t",file=f)
PY
javac -d "$work" app/src/main/java/com/miflix/native2/data/MatchupTeams.java verification/MatchupTeamsCheck.java
java -cp "$work" MatchupTeamsCheck "$work/teams.tsv"
