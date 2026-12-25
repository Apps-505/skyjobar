#!/usr/bin/env bash
# Attend le site compilé par le job « Compilation » du même workflow, puis le télécharge. Usage : wait-site.sh <dossier>
set -uo pipefail

api="repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID"
for _ in $(seq 120); do
    ready=$(gh api "$api/artifacts?name=phones-site" --jq '.total_count') || ready=0
    if [ "$ready" != 0 ] && gh run download "$GITHUB_RUN_ID" --repo "$GITHUB_REPOSITORY" --name phones-site --dir "$1"; then
        exit 0
    fi
    result=$(gh api "$api/jobs" --jq '.jobs[] | select(.name == "Compilation") | .conclusion') || result=
    case "$result" in
        failure | cancelled | timed_out)
            echo "::error::Compilation en échec : pas de site à essayer"
            exit 1
            ;;
    esac
    sleep 15
done
echo "::error::Site compilé introuvable après 30 minutes"
exit 1
