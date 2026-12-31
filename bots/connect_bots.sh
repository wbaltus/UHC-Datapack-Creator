#!/usr/bin/env bash
# Lets a bot join for each participant in players.txt. Press Ctrl+C to stop them.
# Usage: bots/connect_bots.sh [server], for example localhost:25565
set -euo pipefail

server="${1:-localhost:25565}"
folder="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
data="$folder/../Files/DIORITE"
nicknames="$data/nicknames.txt"

# Uses the same Java as Gradle, if JAVA_HOME is set
java="${JAVA_HOME:+$JAVA_HOME/bin/}java"
if ! command -v "$java" > /dev/null; then
    echo "Java is not found. Install JDK 21, or set JAVA_HOME." >&2
    exit 1
fi

tr -d '\r' < "$data/players.txt" | awk -F, '$5 == "true" { print $2 }' > "$nicknames"
count="$(wc -l < "$nicknames" | tr -d ' ')"
if [ "$count" -eq 0 ]; then
    echo "Nobody participates in players.txt." >&2
    exit 1
fi

echo "Connecting $count bots to $server"
exec "$java" -jar "$folder/mc-bots-1.2.14.jar" -s "$server" --nicks "$nicknames" -c "$count"
