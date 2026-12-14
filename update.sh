#!/usr/bin/env bash
# One-command updater: unzips the newest nz-update*.zip from Downloads over the repo, commits and pushes.
cd ~/Nizance-N || { echo "repo not found at ~/Nizance-N"; exit 1; }
Z=$(ls -t ~/storage/downloads/nz-update*.zip 2>/dev/null | head -1)
[ -z "$Z" ] && { echo "No nz-update*.zip in Downloads"; exit 1; }
unzip -oq "$Z" && rm "$Z"
chmod +x update.sh
git add -A
git commit -qm "update $(date +%F-%H%M)" || { echo "nothing changed"; exit 0; }
git push && echo "Pushed. Watch the Actions tab."
