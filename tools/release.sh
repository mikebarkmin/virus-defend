#!/usr/bin/env bash
# Test the game and pack the flat source/asset tree as a Codebude Java project.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION="${1:-$(grep -m1 '<version>' "$ROOT/pom.xml" | sed -e 's/.*<version>//' -e 's!</version>.*!!' | tr -d ' \t')}"
VERSION="${VERSION%-SNAPSHOT}"
OUT="$ROOT/dist/virus-defend-codebude-${VERSION}.zip"

python3 "$ROOT/tools/verify_assets.py"
mvn -q -f "$ROOT/pom.xml" clean package
rm -rf "$ROOT/dist"
mkdir -p "$ROOT/dist"
STAGING=$(mktemp -d)
trap 'rm -rf "$STAGING"' EXIT
cp -r "$ROOT/src/virusdefend" "$STAGING/virusdefend"
find "$STAGING/virusdefend" -type f ! -name '*.java' ! -name '*.properties' -delete
cp -r "$ROOT/assets" "$STAGING/assets"
cp "$ROOT/GAME_DESIGN.md" "$STAGING/"
cat > "$STAGING/README.md" <<'EOF'
# Virus Defend

A motherboard tower-defense game built with Scratch for Java. Viruses follow copper
traces to the CPU. Build defenses in fixed sockets and prevent shield/integrity loss.

Run it: open `virusdefend/Main.java` and press Run. The entry point is
`virusdefend.Main` (`public static void main`).

All Java sources are in one flat `virusdefend` package; there are no core/game/lang
subpackages. `Game`, `Level`, entities, waves, and events are plain-Java rules.
`GameStage`, `Hud`, `BoardViews`, and the `*View` classes are the Scratch frontend.

The comments in the source are the code tour. Start with `Main.java`, then read
`GameStage.java`, `View.java`, `Level.java`, and `Game.java`. The snapshot classes
explain how immutable model state reaches `BoardViews` and the Scratch sprite views.

- `virusdefend/` — all commented game Java sources plus `messages.properties`.
- `assets/` — pixel-art images and synthesized sound effects.
- `GAME_DESIGN.md` — complete rules and architecture.

Controls: 1/2/3 select a defense, click a socket to build/select, U upgrades,
Space starts a wave, Right click/Escape cancels, and Escape opens pause.
EOF
# Keep the game entry point first for a predictable Codebude import.
(cd "$STAGING" && zip -q "$OUT" virusdefend/Main.java && \
  zip -qr "$OUT" virusdefend assets README.md GAME_DESIGN.md -x 'virusdefend/Main.java')
echo "Built $OUT"
unzip -l "$OUT" | tail -1
