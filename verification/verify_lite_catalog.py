"""Fail Lite distribution if its embedded TMDB credential cannot retrieve catalog data."""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

token = os.environ.get("MIFLIX_TMDB_TOKEN", "").strip()
if not token:
    sys.exit("Lite catalog is not configured. Add MIFLIX_TMDB_TOKEN as a repository Actions secret.")

for endpoint in ("movie/popular", "tv/popular"):
    query = {"language": "es-ES", "page": 1}
    headers = {"Accept": "application/json"}
    if token.startswith("eyJ"):
        headers["Authorization"] = "Bearer " + token
    else:
        query["api_key"] = token
    url = "https://api.themoviedb.org/3/" + endpoint + "?" + urllib.parse.urlencode(query)
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers=headers), timeout=20) as response:
            data = json.load(response)
        if not data.get("results"):
            sys.exit("Lite catalog validation failed: no results for " + endpoint)
    except urllib.error.HTTPError as exc:
        sys.exit("Lite catalog validation failed: HTTP " + str(exc.code))
    except (OSError, ValueError):
        sys.exit("Lite catalog validation failed: service unavailable or invalid response.")

print("Lite catalog credential validated for movies and series.")
