#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_REPOSITORY" = "dioniciogarcia/BruniOTV"
test "$GITHUB_REF" = "refs/heads/fork-release"
case "$CHANNEL" in stable|beta) ;; *) exit 1;; esac
# Check all editions and reject downgrades before publishing any.
for module in app mobile lite; do
  case "$module" in app) family=native; apk=BruniO-TV.apk;; mobile) family=mobile; apk=BruniO-Mobile.apk;; lite) family=lite; apk=BruniO-Lite.apk;; esac
  dir="dist/fork-$module"
  test -s "$dir/$apk"
  read -r version code < <(python3 -c 'import json,sys; j=json.load(open(sys.argv[1])); print(j["version"],j["versionCode"])' "$dir/update.json")
  prefix="fork-$family"
  if [ "$CHANNEL" = beta ]; then prefix="$prefix-beta"; fi
  tag="$prefix-v$version"; latest="$prefix-latest"
  if gh release view "$tag" >/dev/null 2>&1; then
    temp="$(mktemp -d)"
    gh release download "$tag" --pattern update.json --dir "$temp"
    python3 -c 'import json,sys; assert json.load(open(sys.argv[1]))==json.load(open(sys.argv[2])), "Version already published with different contents; bump version"' "$temp/update.json" "$dir/update.json"
    rm -rf "$temp"
  fi
  if gh release view "$latest" >/dev/null 2>&1; then
    temp="$(mktemp -d)"
    if gh release view "$latest" --json assets --jq '.assets[].name' | grep -Fxq update.json; then
      gh release download "$latest" --pattern update.json --dir "$temp"
      python3 -c 'import json,sys; old,new=[json.load(open(i)) for i in sys.argv[1:]]; assert old["applicationId"]==new["applicationId"] and (old["versionCode"]<new["versionCode"] or old==new), "Refusing downgrade or equal-version replacement"' "$temp/update.json" "$dir/update.json"
    fi
    rm -rf "$temp"
  fi
done
for module in app mobile lite; do
  case "$module" in app) family=native; apk=BruniO-TV.apk;; mobile) family=mobile; apk=BruniO-Mobile.apk;; lite) family=lite; apk=BruniO-Lite.apk;; esac
  dir="dist/fork-$module"
  version="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["version"])' "$dir/update.json")"
  prefix="fork-$family"; flags=(--latest=false)
  if [ "$CHANNEL" = beta ]; then prefix="$prefix-beta"; flags+=(--prerelease); fi
  tag="$prefix-v$version"; latest="$prefix-latest"
  if ! gh release view "$tag" >/dev/null 2>&1; then
    gh release create "$tag" "$dir/$apk" "$dir/update.json" --target "$GITHUB_SHA" "${flags[@]}" --title "BruniO $tag" --notes "Independently signed BruniO fork."
  fi
  if ! gh release view "$latest" >/dev/null 2>&1; then
    gh release create "$latest" --target "$GITHUB_SHA" "${flags[@]}" --title "BruniO $latest" --notes "Permanent APK and verified update metadata."
  fi
  gh release upload "$latest" "$dir/$apk" --clobber
  gh release upload "$latest" "$dir/update.json" --clobber
  echo "https://github.com/$GITHUB_REPOSITORY/releases/download/$latest/$apk" >> "$GITHUB_STEP_SUMMARY"
done
