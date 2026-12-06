#!/usr/bin/env bash

# ==============================================================================
# Building Wands - Automated Test Environment Builder
# Features: Modrinth (preferred + recursive deps) + CurseForge fallback,
#           PortableMC, Isolated Instances, Mod Compat Instances, Caching
# ==============================================================================

usage() {
    cat <<'EOF'
Usage: ./makeTestEnv.sh [options]

Builds (or refreshes) the test instances listed in instances.json under ./test-env,
downloads their dependencies, and generates launch-*.sh scripts.

Options:
  -h, --help             Show this help and exit.
  --update-only          Fast mode. Only copy the freshly built mod jar into existing
                         instances (and their guest/server copies). Skips dependency
                         resolution, network access and launch-script generation.
                         Use after rebuilding the mod. Instances never fully set up
                         are skipped with a warning.
  --instance <text>      Only process instances whose name contains <text>
                         (case-insensitive), e.g. --instance 26.3-NeoForge.
  --default-only         Only process the default instances (skip mod_compat_instances).
  --mod-compat           Only process the mod_compat_instances.
  --with-optional        Also download optional dependencies (JEI, OPAC, FTB Chunks, ...).
  --with-guest           Generate a guest instance for every selected instance
                         (normally only those with "with_guest" enabled) for LAN testing.
  --generate-servers     Install and sync a local server for instances that define
                         a server_installer_url (needs 'java' on PATH).
  --force-update-deps    Ignore the API/jar caches and re-download all dependencies.

Requirements: bash, jq, curl, and unzip or PowerShell (to extract PortableMC).
Player names are read from test-env/test-env-config.json.

Examples:
  ./makeTestEnv.sh                                  Full setup of all instances
  ./makeTestEnv.sh --update-only                    Quickly push the new build everywhere
  ./makeTestEnv.sh --instance 26.3 --with-optional  Set up 26.3 instances with optional mods
EOF
}

for arg in "$@"; do
    case "$arg" in
        -h|--help) usage; exit 0 ;;
    esac
done

if ! command -v jq &> /dev/null; then
    echo "ERROR: 'jq' is not installed."
    exit 1
fi
if ! command -v curl &> /dev/null; then
    echo "ERROR: 'curl' is not installed."
    exit 1
fi

# ------------------------------------------------------------------------------
# 0. Argument Parsing
# ------------------------------------------------------------------------------
FORCE_UPDATE_DEPS=false
WITH_OPTIONAL=false
GENERATE_SERVERS=false
MOD_COMPAT_ONLY=false
DEFAULT_ONLY=false
FORCE_WITH_GUEST=false
UPDATE_ONLY=false
INSTANCE_FILTER=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --force-update-deps)
            FORCE_UPDATE_DEPS=true
            echo ">>> [FLAG] Force updating dependencies and clearing caches..."
            ;;
        --with-optional)
            WITH_OPTIONAL=true
            echo ">>> [FLAG] Including optional/compat mods (JEI, OPAC, FTB Chunks, etc.)..."
            ;;
        --generate-servers)
            GENERATE_SERVERS=true
            echo ">>> [FLAG] Generating local test servers..."
            ;;
        --mod-compat)
            MOD_COMPAT_ONLY=true
            echo ">>> [FLAG] Building only mod_compat_instances..."
            ;;
        --default-only)
            DEFAULT_ONLY=true
            echo ">>> [FLAG] Building only default instances..."
            ;;
        --with-guest)
            FORCE_WITH_GUEST=true
            echo ">>> [FLAG] Generating guest instances for all selected instances..."
            ;;
        --update-only)
            UPDATE_ONLY=true
            echo ">>> [FLAG] Fast mode: only copying the freshly built mod jar into existing instances..."
            ;;
        --instance)
            if [[ -z "${2:-}" ]]; then
                echo "ERROR: --instance requires a name/substring argument."
                exit 1
            fi
            INSTANCE_FILTER="$2"
            echo ">>> [FLAG] Filtering instances matching: $INSTANCE_FILTER"
            shift
            ;;
        *)
            echo "WARNING: Unknown argument ignored: $1 (see --help)"
            ;;
    esac
    shift
done

TEST_ENV_DIR="./test-env"
CACHE_DIR="$TEST_ENV_DIR/cache"
INSTALLERS_CACHE="$CACHE_DIR/installers"
LOCAL_CONFIG_FILE="$TEST_ENV_DIR/test-env-config.json"
INSTANCES_FILE="instances.json"
USER_AGENT="BuildingWands-TestEnvBuilder/1.0"

mkdir -p "$TEST_ENV_DIR"
mkdir -p "$CACHE_DIR"
mkdir -p "$INSTALLERS_CACHE"

# ------------------------------------------------------------------------------
# 1. Configuration Validation
# ------------------------------------------------------------------------------
if [ ! -f "$INSTANCES_FILE" ]; then
    echo "ERROR: $INSTANCES_FILE not found in the project root!"
    exit 1
fi

if [ ! -f "$LOCAL_CONFIG_FILE" ]; then
    echo ">>> Local configuration not found."
    if [ -t 0 ]; then
        read -p "Enter your player name for testing [default: Nico]: " INPUT_NAME
        read -p "Enter guest player name for LAN testing [default: Guest]: " INPUT_GUEST
    fi
    INPUT_NAME=${INPUT_NAME:-Nico}
    INPUT_GUEST=${INPUT_GUEST:-Guest}

    echo ">>> Generating $LOCAL_CONFIG_FILE..."
    cat <<EOF > "$LOCAL_CONFIG_FILE"
{
  "player_name": "$INPUT_NAME",
  "guest_name": "$INPUT_GUEST"
}
EOF
fi

PLAYER_NAME=$(jq -r '.player_name // "Nico"' "$LOCAL_CONFIG_FILE")
GUEST_NAME=$(jq -r '.guest_name // "Guest"' "$LOCAL_CONFIG_FILE")

# ------------------------------------------------------------------------------
# 2. Launcher Verification & Downloader (PortableMC)
# ------------------------------------------------------------------------------
download_launcher() {
    if [ -f "$TEST_ENV_DIR/portablemc" ]; then
        CMD_LAUNCHER="$TEST_ENV_DIR/portablemc"
        return
    elif [ -f "$TEST_ENV_DIR/portablemc.exe" ]; then
        CMD_LAUNCHER="$TEST_ENV_DIR/portablemc.exe"
        return
    elif command -v portablemc &> /dev/null; then
        CMD_LAUNCHER="portablemc"
        return
    fi
    echo ">>> 'portablemc' not found. Fetching latest release from GitHub into $TEST_ENV_DIR..."

    case "$(uname -s)" in
        Linux*)     OS="linux" ;;
        Darwin*)    OS="macos" ;;
        CYGWIN*|MINGW*|MINGW32*|MSYS*) OS="windows" ;;
        *)          OS="linux" ;;
    esac

    case "$(uname -m)" in
        x86_64|amd64)   ARCH="x86_64" ;;
        i?86)           ARCH="i686" ;;
        aarch64|arm64)  ARCH="aarch64" ;;
        armv7l|armv6l)  ARCH="arm" ;;
        *)              ARCH="x86_64" ;;
    esac

    API_URL="https://api.github.com/repos/mindstorm38/portablemc/releases/latest"
    echo "Detected OS: $OS"
    echo "Detected Architecture: $ARCH"
    echo "Fetching release information from GitHub..."
    DOWNLOAD_URL=$(curl -fsSL "$API_URL" | jq -r ".assets[].browser_download_url | select(contains(\"$OS\") and contains(\"$ARCH\") and (endswith(\".sig\") | not))" | head -n 1)

    if [ -z "$DOWNLOAD_URL" ] || [ "$DOWNLOAD_URL" == "null" ]; then
        echo "Error: Could not find a suitable download URL for $OS ($ARCH)"
        exit 1
    fi

    local FILE_NAME=$(basename "$DOWNLOAD_URL")
    echo "  -> Downloading $FILE_NAME to $TEST_ENV_DIR/..."
    curl -fsSL -o "$TEST_ENV_DIR/$FILE_NAME" "$DOWNLOAD_URL"

    pushd "$TEST_ENV_DIR" >/dev/null
    if [[ "$FILE_NAME" == *.zip ]]; then
        if command -v unzip &> /dev/null; then
            unzip -q -o "$FILE_NAME" || { echo "ERROR: unzip failed to extract $FILE_NAME"; exit 1; }
        elif command -v powershell.exe &> /dev/null; then
            echo "  -> 'unzip' not found, falling back to PowerShell Expand-Archive..."
            powershell.exe -NoProfile -Command "Expand-Archive -Force -Path '$FILE_NAME' -DestinationPath '.'" \
                || { echo "ERROR: PowerShell failed to extract $FILE_NAME"; exit 1; }
        else
            echo "ERROR: Cannot extract $FILE_NAME: neither 'unzip' nor 'powershell.exe' is available."
            echo "       Install unzip, or extract the archive into $TEST_ENV_DIR manually."
            exit 1
        fi
        rm -f "$FILE_NAME"
    elif [[ "$FILE_NAME" == *.tar.gz ]]; then
        tar -xzf "$FILE_NAME" || { echo "ERROR: tar failed to extract $FILE_NAME"; exit 1; }
        rm -f "$FILE_NAME"
    fi

    if [[ "$OS" == "windows" ]]; then
        local EXE_PATH=$(find . -type f -iname "portablemc.exe" | head -n 1)
        if [ -n "$EXE_PATH" ] && [ "$EXE_PATH" != "./portablemc.exe" ]; then
            mv "$EXE_PATH" ./portablemc.exe
        fi
        rm -rf portablemc-* x86_64-* aarch64-* 2>/dev/null
        CMD_LAUNCHER="$TEST_ENV_DIR/portablemc.exe"
    else
        local BIN_PATH=$(find . -type f -iname "portablemc" | head -n 1)
        if [ -n "$BIN_PATH" ] && [ "$BIN_PATH" != "./portablemc" ]; then
            mv "$BIN_PATH" ./portablemc
        fi
        rm -rf portablemc-* x86_64-* aarch64-* 2>/dev/null
        chmod +x portablemc
        CMD_LAUNCHER="$TEST_ENV_DIR/portablemc"
    fi
    popd >/dev/null

    if [ ! -f "$CMD_LAUNCHER" ]; then
        echo "ERROR: portablemc was downloaded but '$CMD_LAUNCHER' was not found after extraction."
        echo "       Check the contents of $TEST_ENV_DIR and place the executable there manually."
        exit 1
    fi
}

# ------------------------------------------------------------------------------
# Helper: Validate JAR (ZIP magic bytes PK\x03\x04) & Atomic Download
# ------------------------------------------------------------------------------
is_valid_zip() {
    local FILE=$1
    [ -s "$FILE" ] && [ "$(head -c 2 "$FILE" 2>/dev/null)" == "PK" ]
}

download_verified_jar() {
    local URL=$1
    local DEST_FILE=$2
    local TMP_FILE="${DEST_FILE}.tmp.$$"
    if curl -fsSL -H "User-Agent: $USER_AGENT" -o "$TMP_FILE" "$URL" && is_valid_zip "$TMP_FILE"; then
        mv "$TMP_FILE" "$DEST_FILE"
        return 0
    fi
    rm -f "$TMP_FILE"
    return 1
}

# ------------------------------------------------------------------------------
# 3. Modrinth Downloader (JSON API Caching + Recursive Required Dependencies)
# ------------------------------------------------------------------------------
resolve_modrinth_project_slug() {
    local PROJECT_ID=$1
    local PROJ_CACHE_DIR="${CACHE_DIR}/modrinth/projects"
    mkdir -p "$PROJ_CACHE_DIR"
    local PROJ_FILE="${PROJ_CACHE_DIR}/${PROJECT_ID}.json"
    local RESP=""

    if [ "$FORCE_UPDATE_DEPS" = true ] || [ ! -s "$PROJ_FILE" ]; then
        RESP=$(curl -s -H "User-Agent: $USER_AGENT" "https://api.modrinth.com/v2/project/${PROJECT_ID}")
        if echo "$RESP" | jq -e '.slug' >/dev/null 2>&1; then
            echo "$RESP" > "$PROJ_FILE"
        fi
    else
        RESP=$(cat "$PROJ_FILE")
    fi

    echo "$RESP" | jq -r '.slug // empty'
}

download_modrinth_dep() {
    local SLUG=$1; local GAME_VER=$2; local LOADER=$3; local DEST_DIR=$4

    if [[ -z "$SLUG" || "$SLUG" == "null" ]]; then
        return 1
    fi
    if [[ -n "${MODRINTH_VISITED["$SLUG"]:-}" ]]; then
        return "${MODRINTH_VISITED["$SLUG"]}"
    fi
    # Optimistically mark visited to prevent cyclic recursion
    MODRINTH_VISITED["$SLUG"]=0

    local LOADERS_ENC="%5B%22${LOADER}%22%5D"
    local VERSIONS_ENC="%5B%22${GAME_VER}%22%5D"
    local API_URL="https://api.modrinth.com/v2/project/${SLUG}/version?loaders=${LOADERS_ENC}&game_versions=${VERSIONS_ENC}"

    local LOADER_CACHE="${CACHE_DIR}/modrinth/${LOADER}"
    mkdir -p "$LOADER_CACHE"

    local API_CACHE_FILE="${LOADER_CACHE}/api_${SLUG}_${GAME_VER}.json"
    local RESPONSE=""

    if [ "$FORCE_UPDATE_DEPS" = true ] || [ ! -s "$API_CACHE_FILE" ]; then
        RESPONSE=$(curl -s -H "User-Agent: $USER_AGENT" "$API_URL")
        if echo "$RESPONSE" | jq -e 'type == "array"' >/dev/null 2>&1; then
            echo "$RESPONSE" > "$API_CACHE_FILE"
        else
            RESPONSE=""
        fi
    else
        RESPONSE=$(cat "$API_CACHE_FILE")
    fi

    local DOWNLOAD_URL=$(echo "$RESPONSE" | jq -r '.[0].files[0].url // empty' 2>/dev/null)
    local FILENAME=$(echo "$RESPONSE" | jq -r '.[0].files[0].filename // empty' 2>/dev/null)

    if [ -n "$DOWNLOAD_URL" ] && [ "$DOWNLOAD_URL" != "null" ]; then
        local CACHED_FILE="${LOADER_CACHE}/${FILENAME}"

        if [ "$FORCE_UPDATE_DEPS" = true ] || ! is_valid_zip "$CACHED_FILE"; then
            echo "  -> Downloading $SLUG ($FILENAME)..."
            if ! download_verified_jar "$DOWNLOAD_URL" "$CACHED_FILE"; then
                echo "  -> ERROR: Failed to download valid jar for $SLUG from Modrinth."
                MODRINTH_VISITED["$SLUG"]=1
                return 1
            fi
        else
            if [ -f "$DEST_DIR/$FILENAME" ] && is_valid_zip "$DEST_DIR/$FILENAME"; then
                echo "  -> Cached $SLUG ($FILENAME) already present in instance."
            else
                echo "  -> Found $SLUG in global cache."
            fi
        fi

        if [ ! -f "$DEST_DIR/$FILENAME" ] || [ "$FORCE_UPDATE_DEPS" = true ] || ! is_valid_zip "$DEST_DIR/$FILENAME"; then
            cp "$CACHED_FILE" "$DEST_DIR/"
        fi
        CURRENT_MANAGED_JARS["$FILENAME"]=1

        # Recursively resolve any declared required Modrinth dependencies
        local REQ_IDS
        REQ_IDS=$(echo "$RESPONSE" | jq -r '.[0].dependencies[]? | select(.dependency_type == "required" and .project_id != null) | .project_id' 2>/dev/null)
        for REQ_ID in $REQ_IDS; do
            local REQ_SLUG
            REQ_SLUG=$(resolve_modrinth_project_slug "$REQ_ID")
            if [ -n "$REQ_SLUG" ]; then
                download_modrinth_dep "$REQ_SLUG" "$GAME_VER" "$LOADER" "$DEST_DIR" || true
            fi
        done
        return 0
    else
        echo "  -> ERROR: Could not resolve Modrinth download for $SLUG ($GAME_VER / $LOADER)."
        MODRINTH_VISITED["$SLUG"]=1
        return 1
    fi
}

# ------------------------------------------------------------------------------
# 4. CurseForge Downloader (Website API with Pagination + Cache)
# ------------------------------------------------------------------------------
download_curseforge_dep() {
    local PROJECT_ID=$1; local SLUG=$2; local GAME_VER=$3; local LOADER=$4; local DEST_DIR=$5

    if [[ -z "$PROJECT_ID" || "$PROJECT_ID" == "null" ]]; then
        return 1
    fi
    if [[ -n "${CURSEFORGE_VISITED[$PROJECT_ID]:-}" ]]; then
        return "${CURSEFORGE_VISITED[$PROJECT_ID]}"
    fi
    CURSEFORGE_VISITED[$PROJECT_ID]=0

    local CF_LOADER
    case "$LOADER" in
        fabric)   CF_LOADER="Fabric" ;;
        forge)    CF_LOADER="Forge" ;;
        neoforge) CF_LOADER="NeoForge" ;;
        *)        CF_LOADER="$LOADER" ;;
    esac

    local LOADER_CACHE="${CACHE_DIR}/curseforge/${LOADER}"
    mkdir -p "$LOADER_CACHE"

    local FILE_ID=""
    local FILENAME=""
    local PAGE_INDEX
    for PAGE_INDEX in 0 50 100 150 200; do
        local API_CACHE_FILE="${LOADER_CACHE}/api_${PROJECT_ID}_p${PAGE_INDEX}.json"
        local RESPONSE=""

        if [ "$FORCE_UPDATE_DEPS" = true ] || [ ! -s "$API_CACHE_FILE" ]; then
            local API_URL="https://www.curseforge.com/api/v1/mods/${PROJECT_ID}/files?pageSize=50&index=${PAGE_INDEX}"
            RESPONSE=$(curl -s -H "User-Agent: $USER_AGENT" "$API_URL")
            if echo "$RESPONSE" | jq -e '.data' >/dev/null 2>&1; then
                echo "$RESPONSE" > "$API_CACHE_FILE"
            else
                RESPONSE=""
            fi
        else
            RESPONSE=$(cat "$API_CACHE_FILE")
        fi

        local DATA_LEN
        DATA_LEN=$(echo "$RESPONSE" | jq -r '.data | length // 0' 2>/dev/null)
        if [ -z "$DATA_LEN" ] || [ "$DATA_LEN" -eq 0 ]; then
            break
        fi

        local FILE_INFO
        FILE_INFO=$(echo "$RESPONSE" | jq -r --arg ver "$GAME_VER" --arg loader "$CF_LOADER" '
            [.data[] | select(
                (.gameVersions | index($ver)) and
                (.gameVersions | index($loader))
            )] |
            if length == 0 then empty else
                sort_by(.id) | reverse |
                ((map(select(.releaseType == 1)) | first) // first) |
                {id: .id, fileName: .fileName}
            end
        ' 2>/dev/null)

        if [ -n "$FILE_INFO" ] && [ "$FILE_INFO" != "null" ]; then
            FILE_ID=$(echo "$FILE_INFO" | jq -r '.id // empty')
            FILENAME=$(echo "$FILE_INFO" | jq -r '.fileName // empty')
            if [ -n "$FILE_ID" ] && [ "$FILE_ID" != "null" ]; then
                break
            fi
        fi

        if [ "$DATA_LEN" -lt 50 ]; then
            break
        fi
    done

    if [ -z "$FILE_ID" ] || [ "$FILE_ID" == "null" ]; then
        echo "  -> ERROR: No CurseForge file found for $SLUG (project $PROJECT_ID) matching $GAME_VER + $CF_LOADER"
        CURSEFORGE_VISITED[$PROJECT_ID]=1
        return 1
    fi

    local CACHED_FILE="${LOADER_CACHE}/${FILENAME}"

    if [ "$FORCE_UPDATE_DEPS" = true ] || ! is_valid_zip "$CACHED_FILE"; then
        echo "  -> Downloading $SLUG ($FILENAME) from CurseForge..."
        local DOWNLOAD_URL="https://www.curseforge.com/api/v1/mods/${PROJECT_ID}/files/${FILE_ID}/download"
        if ! download_verified_jar "$DOWNLOAD_URL" "$CACHED_FILE"; then
            echo "  -> ERROR: Failed to download valid jar for $SLUG from CurseForge."
            CURSEFORGE_VISITED[$PROJECT_ID]=1
            return 1
        fi
    else
        if [ -f "$DEST_DIR/$FILENAME" ] && is_valid_zip "$DEST_DIR/$FILENAME"; then
            echo "  -> Cached $SLUG ($FILENAME) already present in instance."
        else
            echo "  -> Found $SLUG in global CurseForge cache."
        fi
    fi

    if [ ! -f "$DEST_DIR/$FILENAME" ] || [ "$FORCE_UPDATE_DEPS" = true ] || ! is_valid_zip "$DEST_DIR/$FILENAME"; then
        cp "$CACHED_FILE" "$DEST_DIR/"
    fi
    CURRENT_MANAGED_JARS["$FILENAME"]=1
    return 0
}

# ==============================================================================
# MAIN EXECUTION
# ==============================================================================

if [ "$UPDATE_ONLY" = true ]; then
    echo ">>> Updating built mod jar only (no dependency resolution, no network)"
else
    download_launcher
    echo ">>> Bootstrapping environments for player: $PLAYER_NAME using $CMD_LAUNCHER"
fi

# Read the basic fields of every instance with a single jq call (process spawns are
# very slow on Windows). Fields are tab separated; none may be empty.
i=-1
while IFS=$'\t' read -r -u 3 NAME INSTANCE_DIR WITH_GUEST GAME_VER LOADER JAR_DIR; do
    i=$((i+1))

    if [ "$MOD_COMPAT_ONLY" = true ] && [ "$INSTANCE_DIR" != "mod_compat_instances" ]; then
        continue
    fi
    if [ "$DEFAULT_ONLY" = true ] && [ "$INSTANCE_DIR" == "mod_compat_instances" ]; then
        continue
    fi
    if [ -n "$INSTANCE_FILTER" ]; then
        shopt -s nocasematch
        if [[ "$NAME" != *"$INSTANCE_FILTER"* ]]; then
            shopt -u nocasematch
            continue
        fi
        shopt -u nocasematch
    fi
    if [ "$FORCE_WITH_GUEST" = true ]; then
        WITH_GUEST=true
    fi

    echo -e "\n>>> Configuring instance: $NAME ($INSTANCE_DIR/$NAME)"

    MAIN_DIR="$TEST_ENV_DIR/$INSTANCE_DIR/$NAME/.minecraft"
    MODS_DIR="$MAIN_DIR/mods"
    MANAGED_MANIFEST="$MODS_DIR/.managed_mods"
    mkdir -p "$MODS_DIR"

    unset MODRINTH_VISITED CURSEFORGE_VISITED CURRENT_MANAGED_JARS
    declare -A MODRINTH_VISITED=()
    declare -A CURSEFORGE_VISITED=()
    declare -A CURRENT_MANAGED_JARS=()

    # Copy newly compiled mod JAR
    COMPILED_JAR=""
    MOD_BASENAME=""
    if [ -d "$JAR_DIR" ]; then
        COMPILED_JAR=$(ls -t "$JAR_DIR"/*.jar 2>/dev/null | grep -Ev "sources|javadoc|dev|slim" | head -n 1)
        if [ -n "$COMPILED_JAR" ] && [ -f "$COMPILED_JAR" ]; then
            MOD_BASENAME=$(basename "$COMPILED_JAR" | sed -E 's/[-_][0-9].*//')
            rm -f "$MODS_DIR"/${MOD_BASENAME}*.jar
            cp "$COMPILED_JAR" "$MODS_DIR/"
            echo "  -> Copied your mod: $(basename "$COMPILED_JAR")"
        fi
    fi

    # Fast mode: sync only the built jar to guest/server copies, skip everything else
    if [ "$UPDATE_ONLY" = true ]; then
        if [ -z "$MOD_BASENAME" ]; then
            echo "  -> No built jar found in $JAR_DIR, skipping."
            continue
        fi
        if [ ! -f "$TEST_ENV_DIR/launch-$NAME.sh" ]; then
            echo "  -> WARNING: Instance was never fully set up. Run without --update-only first."
            continue
        fi
        GUEST_MODS_DIR="$TEST_ENV_DIR/$INSTANCE_DIR/$NAME-guest/.minecraft/mods"
        if [ -d "$GUEST_MODS_DIR" ]; then
            rm -f "$GUEST_MODS_DIR"/${MOD_BASENAME}*.jar
            cp "$COMPILED_JAR" "$GUEST_MODS_DIR/"
            echo "  -> Updated guest copy"
        fi
        SERVER_MODS_DIR="$TEST_ENV_DIR/servers/$NAME/mods"
        if [ -d "$SERVER_MODS_DIR" ]; then
            rm -f "$SERVER_MODS_DIR"/${MOD_BASENAME}*.jar
            cp "$COMPILED_JAR" "$SERVER_MODS_DIR/"
            echo "  -> Updated server copy"
        fi
        continue
    fi

    # Download Modrinth Dependencies (Required, recursive)
    DEPS_LENGTH=$(jq ".[$i].dependencies // [] | length" "$INSTANCES_FILE")
    for (( d=0; d<$DEPS_LENGTH; d++ )); do
        DEP_SLUG=$(jq -r ".[$i].dependencies[$d]" "$INSTANCES_FILE")
        download_modrinth_dep "$DEP_SLUG" "$GAME_VER" "$LOADER" "$MODS_DIR" || true
    done

    # Download Optional Dependencies if enabled
    if [ "$WITH_OPTIONAL" = true ]; then
        OPT_DEPS_LENGTH=$(jq ".[$i].optional_dependencies // [] | length" "$INSTANCES_FILE")
        for (( d=0; d<$OPT_DEPS_LENGTH; d++ )); do
            DEP_SLUG=$(jq -r ".[$i].optional_dependencies[$d]" "$INSTANCES_FILE")
            download_modrinth_dep "$DEP_SLUG" "$GAME_VER" "$LOADER" "$MODS_DIR" || true
        done
    fi

    # Download unified mods array entries (prefer Modrinth, fallback to CurseForge if configured)
    MODS_LENGTH=$(jq ".[$i].mods // [] | length" "$INSTANCES_FILE")
    for (( d=0; d<$MODS_LENGTH; d++ )); do
        MOD_TYPE=$(jq -r ".[$i].mods[$d] | type" "$INSTANCES_FILE")
        if [ "$MOD_TYPE" == "string" ]; then
            DEP_SLUG=$(jq -r ".[$i].mods[$d]" "$INSTANCES_FILE")
            download_modrinth_dep "$DEP_SLUG" "$GAME_VER" "$LOADER" "$MODS_DIR" || true
        else
            MR_SLUG=$(jq -r ".[$i].mods[$d].modrinth // .[$i].mods[$d].slug // empty" "$INSTANCES_FILE")
            CF_PID=$(jq -r ".[$i].mods[$d].curseforge.project_id // .[$i].mods[$d].project_id // empty" "$INSTANCES_FILE")
            CF_SLUG=$(jq -r ".[$i].mods[$d].curseforge.slug // .[$i].mods[$d].slug // \"cf-$CF_PID\"" "$INSTANCES_FILE")
            MR_OK=false
            if [ -n "$MR_SLUG" ] && download_modrinth_dep "$MR_SLUG" "$GAME_VER" "$LOADER" "$MODS_DIR"; then
                MR_OK=true
            fi
            if [ "$MR_OK" = false ] && [ -n "$CF_PID" ]; then
                download_curseforge_dep "$CF_PID" "$CF_SLUG" "$GAME_VER" "$LOADER" "$MODS_DIR" || true
            fi
        fi
    done

    # Download CurseForge Dependencies (Required fallback entries)
    CF_DEPS_LENGTH=$(jq ".[$i].curseforge_dependencies // [] | length" "$INSTANCES_FILE")
    for (( d=0; d<$CF_DEPS_LENGTH; d++ )); do
        CF_PROJECT_ID=$(jq -r ".[$i].curseforge_dependencies[$d].project_id" "$INSTANCES_FILE")
        CF_SLUG=$(jq -r ".[$i].curseforge_dependencies[$d].slug" "$INSTANCES_FILE")
        download_curseforge_dep "$CF_PROJECT_ID" "$CF_SLUG" "$GAME_VER" "$LOADER" "$MODS_DIR" || true
    done

    # Download Optional CurseForge Dependencies
    if [ "$WITH_OPTIONAL" = true ]; then
        OPT_CF_DEPS_LENGTH=$(jq ".[$i].optional_curseforge_dependencies // [] | length" "$INSTANCES_FILE")
        for (( d=0; d<$OPT_CF_DEPS_LENGTH; d++ )); do
            CF_PROJECT_ID=$(jq -r ".[$i].optional_curseforge_dependencies[$d].project_id" "$INSTANCES_FILE")
            CF_SLUG=$(jq -r ".[$i].optional_curseforge_dependencies[$d].slug" "$INSTANCES_FILE")
            download_curseforge_dep "$CF_PROJECT_ID" "$CF_SLUG" "$GAME_VER" "$LOADER" "$MODS_DIR" || true
        done
    fi

    # Prune stale previously-managed third-party jars that are no longer in the manifest
    if [ -f "$MANAGED_MANIFEST" ]; then
        while IFS= read -r PREV_JAR; do
            [ -z "$PREV_JAR" ] && continue
            if [ -z "${CURRENT_MANAGED_JARS[$PREV_JAR]:-}" ] && [ -f "$MODS_DIR/$PREV_JAR" ]; then
                rm -f "$MODS_DIR/$PREV_JAR"
                echo "  -> Removed outdated managed mod: $PREV_JAR"
            fi
        done < "$MANAGED_MANIFEST"
    fi
    printf "%s\n" "${!CURRENT_MANAGED_JARS[@]}" | sort > "$MANAGED_MANIFEST"

    if [[ "$CMD_LAUNCHER" == "$TEST_ENV_DIR/"* ]]; then
        LAUNCHER_CALL="\$SCRIPT_DIR/$(basename "$CMD_LAUNCHER")"
    else
        LAUNCHER_CALL="$CMD_LAUNCHER"
    fi

    # Generate the self-contained launch script
    LAUNCH_SCRIPT="$TEST_ENV_DIR/launch-$NAME.sh"
    cat <<EOF > "$LAUNCH_SCRIPT"
#!/usr/bin/env bash
echo "Starting $NAME Test Environment..."

SCRIPT_DIR="\$(cd "\$(dirname "\$0")" && pwd)"
MAIN_DIR="\$SCRIPT_DIR/$INSTANCE_DIR/$NAME/.minecraft"

# Execute PortableMC
$LAUNCHER_CALL --main-dir "\$MAIN_DIR" start "${LOADER}:${GAME_VER}" -u "$PLAYER_NAME"
EOF

    chmod +x "$LAUNCH_SCRIPT"
    echo "  -> Generated launch script: $(basename "$LAUNCH_SCRIPT")"

    # Generate guest instance if enabled
    if [ "$WITH_GUEST" = true ]; then
        GUEST_DIR="$TEST_ENV_DIR/$INSTANCE_DIR/$NAME-guest/.minecraft"
        GUEST_MODS_DIR="$GUEST_DIR/mods"
        mkdir -p "$GUEST_MODS_DIR"

        rm -f "$GUEST_MODS_DIR"/*.jar
        cp "$MODS_DIR"/*.jar "$GUEST_MODS_DIR/" 2>/dev/null

        GUEST_SCRIPT="$TEST_ENV_DIR/launch-$NAME-guest.sh"
        cat <<EOF > "$GUEST_SCRIPT"
#!/usr/bin/env bash
echo "Starting $NAME Guest (${GUEST_NAME}) Test Environment..."

SCRIPT_DIR="\$(cd "\$(dirname "\$0")" && pwd)"
MAIN_DIR="\$SCRIPT_DIR/$INSTANCE_DIR/$NAME-guest/.minecraft"

# Execute PortableMC (different player, separate game dir for LAN testing)
$LAUNCHER_CALL --main-dir "\$MAIN_DIR" start "${LOADER}:${GAME_VER}" -u "$GUEST_NAME"
EOF

        chmod +x "$GUEST_SCRIPT"
        echo "  -> Generated guest launch script: $(basename "$GUEST_SCRIPT")"
    fi

    # --------------------------------------------------------------------------
    # SERVER GENERATION & SYNCING
    # --------------------------------------------------------------------------
    if [ "$GENERATE_SERVERS" = true ]; then
        SERVER_INSTALLER_URL=$(jq -r ".[$i].server_installer_url // empty" "$INSTANCES_FILE")

        if [ -n "$SERVER_INSTALLER_URL" ]; then
            SERVER_DIR="$TEST_ENV_DIR/servers/$NAME"
            SERVER_MODS_DIR="$SERVER_DIR/mods"
            mkdir -p "$SERVER_MODS_DIR"

            INSTALLER_JAR="$INSTALLERS_CACHE/installer-$NAME.jar"

            if [ "$FORCE_UPDATE_DEPS" = true ] || [ ! -f "$INSTALLER_JAR" ]; then
                echo "  -> Downloading server installer..."
                curl -fsSL -o "$INSTALLER_JAR" "$SERVER_INSTALLER_URL"
            fi

            if [ ! -f "$SERVER_DIR/eula.txt" ]; then
                echo "  -> Running server installer (this may take a moment)..."
                if ! command -v java &> /dev/null; then
                    echo "  -> WARNING: Global 'java' command not found. Cannot run server installer!"
                else
                    pushd "$SERVER_DIR" >/dev/null
                    if [ "$LOADER" == "fabric" ]; then
                        java -jar "../../cache/installers/installer-$NAME.jar" server -mcversion "$GAME_VER" -downloadMinecraft >/dev/null 2>&1
                    else
                        java -jar "../../cache/installers/installer-$NAME.jar" --installServer >/dev/null 2>&1
                    fi
                    echo "eula=true" > eula.txt
                    popd >/dev/null
                fi
            fi

            rm -f "$SERVER_MODS_DIR"/*.jar
            cp "$MODS_DIR"/*.jar "$SERVER_MODS_DIR/" 2>/dev/null

            SERVER_SCRIPT="$TEST_ENV_DIR/launch-$NAME-server.sh"
            cat <<EOF > "$SERVER_SCRIPT"
#!/usr/bin/env bash
echo "Starting $NAME Server Environment..."

cd "\$(dirname "\$0")/servers/$NAME" || exit 1

if [[ "\$OSTYPE" == "msys"* ]] || [[ "\$OSTYPE" == "cygwin"* ]]; then
    if [ -f "run.bat" ]; then
        cmd.exe //c run.bat nogui
        exit \$?
    fi
fi

if [ -f "run.sh" ]; then
    bash run.sh nogui
elif [ -f "fabric-server-launch.jar" ]; then
    java -Xmx2G -jar fabric-server-launch.jar nogui
else
    SERVER_JAR=\$(ls *.jar 2>/dev/null | grep -Ev "installer" | head -n 1)
    if [ -n "\$SERVER_JAR" ]; then
        java -Xmx2G -jar "\$SERVER_JAR" nogui
    else
        echo "ERROR: Could not find a valid server executable or script in servers/$NAME"
    fi
fi
EOF
            chmod +x "$SERVER_SCRIPT"
            echo "  -> Generated server launch script: $(basename "$SERVER_SCRIPT")"
        fi
    fi

done 3< <(jq -r '.[] | [
    (.name // "null"),
    (.instance_dir // "instances"),
    (if .with_guest == null then true else .with_guest end | tostring),
    (.game_version // "null"),
    (.loader // "null"),
    (.jar_dir // "null")
] | @tsv' "$INSTANCES_FILE" | tr -d '\r')

echo -e "\n>>> Test environment setup complete!"
