#!/usr/bin/env bash
# Publish the built mod jar to CurseForge using the Author/Upload API.
#
# Required environment:
#   CURSEFORGE_TOKEN       Author API token (UUID) from the CurseForge account page
#   CURSEFORGE_PROJECT_ID  Numeric CurseForge project ID
#   MOD_VERSION            e.g. 0.3.1
#   MINECRAFT_VERSION      e.g. 26.4
#   JAR_PATH               Path to the built mod jar
#
# Optional environment:
#   CURSEFORGE_API_BASE         Default: https://minecraft.curseforge.com
#   CURSEFORGE_CHANGELOG_FILE   Markdown changelog file (build/changelog.md in CI)
#   CURSEFORGE_JAVA_VERSION     Default: Java 25
#   CURSEFORGE_RELEASE_TYPE     release | beta | alpha (default: release)
#   DRY_RUN                     true to print metadata without uploading
#
# The upload endpoint expects game version *names* in `gameVersionNames`.
# Passing names through `gameVersions` is rejected because that field requires
# numeric IDs.

set -euo pipefail

: "${CURSEFORGE_TOKEN:?CURSEFORGE_TOKEN is required}"
: "${CURSEFORGE_PROJECT_ID:?CURSEFORGE_PROJECT_ID is required}"
: "${MOD_VERSION:?MOD_VERSION is required}"
: "${MINECRAFT_VERSION:?MINECRAFT_VERSION is required}"
: "${JAR_PATH:?JAR_PATH is required}"

API_BASE="${CURSEFORGE_API_BASE:-https://minecraft.curseforge.com}"
API_BASE="${API_BASE%/}"
JAVA_VERSION="${CURSEFORGE_JAVA_VERSION:-Java 25}"
RELEASE_TYPE="${CURSEFORGE_RELEASE_TYPE:-release}"
CHANGELOG_FILE="${CURSEFORGE_CHANGELOG_FILE:-}"
DRY_RUN="${DRY_RUN:-false}"

if [[ ! -f "$JAR_PATH" ]]; then
  echo "error: mod jar not found: $JAR_PATH" >&2
  exit 1
fi

if [[ ! "$CURSEFORGE_PROJECT_ID" =~ ^[0-9]+$ ]]; then
  echo "error: CURSEFORGE_PROJECT_ID must be numeric, got '$CURSEFORGE_PROJECT_ID'" >&2
  exit 1
fi

case "$RELEASE_TYPE" in
  release|beta|alpha) ;;
  *) echo "error: CURSEFORGE_RELEASE_TYPE must be release, beta, or alpha" >&2; exit 1 ;;
esac

changelog="See the release notes at https://github.com/JoelYoung01/HorseGrader/releases"
if [[ -n "$CHANGELOG_FILE" && -f "$CHANGELOG_FILE" ]]; then
  changelog="$(cat "$CHANGELOG_FILE")"
fi

tmp_dir="$(mktemp -d)"
trap 'rm -rf "$tmp_dir"' EXIT

metadata_file="$tmp_dir/metadata.json"
response_file="$tmp_dir/response.json"

python3 - "$metadata_file" \
  "Horse Grader ${MOD_VERSION} for Minecraft ${MINECRAFT_VERSION}" \
  "$changelog" "$MINECRAFT_VERSION" "$JAVA_VERSION" "$RELEASE_TYPE" <<'PY'
import json
import sys

path, display_name, changelog, minecraft_version, java_version, release_type = sys.argv[1:]
metadata = {
    "changelog": changelog,
    "changelogType": "markdown",
    "displayName": display_name,
    "gameVersionNames": [
        minecraft_version,
        "Fabric",
        "Client",
        "Server",
        java_version,
    ],
    "releaseType": release_type,
    "relations": {
        "projects": [
            {"slug": "fabric-api", "type": "requiredDependency"},
            {"slug": "modmenu", "type": "optionalDependency"},
            {"slug": "cloth-config", "type": "optionalDependency"},
        ]
    },
}
with open(path, "w", encoding="utf-8") as fh:
    json.dump(metadata, fh)
PY

if [[ "$DRY_RUN" == "true" ]]; then
  echo "CurseForge dry run for project ${CURSEFORGE_PROJECT_ID}:"
  cat "$metadata_file"
  echo
  echo "Would upload: $JAR_PATH"
  exit 0
fi

http_code="$(
  curl -sS --retry 3 --retry-connrefused --retry-delay 2 \
    -A "HorseGrader/${MOD_VERSION} (https://github.com/JoelYoung01/HorseGrader)" \
    -H "X-Api-Token: ${CURSEFORGE_TOKEN}" \
    -F "metadata=<${metadata_file};type=application/json" \
    -F "file=@${JAR_PATH}" \
    -o "$response_file" \
    -w '%{http_code}' \
    "${API_BASE}/api/projects/${CURSEFORGE_PROJECT_ID}/upload-file"
)" || {
  echo "error: CurseForge upload request failed" >&2
  [[ -f "$response_file" ]] && cat "$response_file" >&2
  exit 1
}

if [[ "$http_code" != 2* ]]; then
  echo "error: CurseForge upload failed (HTTP ${http_code}):" >&2
  cat "$response_file" >&2
  exit 1
fi

file_id="$(
  python3 -c 'import json,sys; print(json.load(open(sys.argv[1])).get("id", ""))' "$response_file"
)"

if [[ -z "$file_id" ]]; then
  echo "error: CurseForge response did not contain a file id:" >&2
  cat "$response_file" >&2
  exit 1
fi

echo "Uploaded to CurseForge project ${CURSEFORGE_PROJECT_ID} as file ID ${file_id}."
