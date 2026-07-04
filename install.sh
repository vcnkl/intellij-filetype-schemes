#!/bin/sh
# Install the latest File Type Schemes plugin into every JetBrains IDE on this machine.
# Usage: wget -qO- https://raw.githubusercontent.com/vcnkl/intellij-filetype-schemes/main/install.sh | sh
set -eu

repo="vcnkl/intellij-filetype-schemes"
plugin="filetype-schemes"

for cmd in curl unzip; do
    command -v "$cmd" >/dev/null 2>&1 || { echo "error: $cmd is required" >&2; exit 1; }
done

echo "Looking up the latest release of $repo..."
url=$(curl -fsSL "https://api.github.com/repos/$repo/releases/latest" \
    | grep -o '"browser_download_url": *"[^"]*\.zip"' \
    | head -n1 | cut -d'"' -f4)
[ -n "$url" ] || { echo "error: no release asset found" >&2; exit 1; }

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
echo "Downloading $url"
curl -fsSL "$url" -o "$tmp/plugin.zip"

case "$(uname -s)" in
    Darwin) base="$HOME/Library/Application Support/JetBrains" ;;
    *)      base="${XDG_DATA_HOME:-$HOME/.local/share}/JetBrains" ;;
esac
[ -d "$base" ] || { echo "error: no JetBrains IDEs found under $base" >&2; exit 1; }

installed=0
for dir in "$base"/*/; do
    [ -d "$dir" ] || continue
    rm -rf "$dir$plugin"
    unzip -qo "$tmp/plugin.zip" -d "$dir"
    echo "Installed into ${dir%/}"
    installed=$((installed + 1))
done
[ "$installed" -gt 0 ] || { echo "error: no IDE profiles found under $base" >&2; exit 1; }

echo "Done. Restart your JetBrains IDE to enable the plugin."
