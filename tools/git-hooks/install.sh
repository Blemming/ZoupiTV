#!/usr/bin/env bash
# Link the repo's git hooks into this clone's .git/hooks (keeps any others).
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
HOOKS=$(git rev-parse --git-path hooks)
mkdir -p "$HOOKS"
for h in tools/git-hooks/*; do
    name=$(basename "$h")
    [[ $name == install.sh ]] && continue
    target=$HOOKS/$name
    if [[ -e $target && ! -L $target ]]; then
        echo "skip $name: $target exists and isn't a link — merge it by hand" >&2
        continue
    fi
    ln -sfn "$PWD/$h" "$target"
    echo "linked $target → $h"
done
