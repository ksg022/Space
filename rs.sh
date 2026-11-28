#!/usr/bin/env bash
# Thin wrapper around the replicant.space API for the Quickstart steps.
# Requires: curl. Optional: jq (pretty output).
#
#   export API_KEY=...        # from registration
#   export RS_CODE=57F0F6C8   # your replicant code
#   ./rs.sh help
set -euo pipefail

: "${API_KEY:?Set API_KEY first: export API_KEY=...}"
BASE="${RS_BASE:-https://api.replicant.space/v1}"

pretty() { if command -v jq >/dev/null 2>&1; then jq .; else cat; echo; fi; }

need_code() { : "${RS_CODE:?Set RS_CODE to your replicant code: export RS_CODE=...}"; }

get() {
  curl -sS "$BASE$1" -H "Authorization: Bearer $API_KEY" | pretty
}

post() {
  local body="${2:-}"
  if [[ -n "$body" ]]; then
    curl -sS -X POST "$BASE$1" -H "Authorization: Bearer $API_KEY" \
      -H "Content-Type: application/json" -d "$body" | pretty
  else
    curl -sS -X POST "$BASE$1" -H "Authorization: Bearer $API_KEY" | pretty
  fi
}

device() { post "/devices/$1" "$2"; }

usage() {
  cat <<'EOF'
Usage: ./rs.sh <command> [args]

  me                       Step 1  - account + replicant info
  messages                 Step 2  - inbox
  events                   Step 3  - event log
  scan                     Step 4  - scan current system
  vessel                   Step 5  - location + stowed devices
  travel <LOCATION>        Step 6  - e.g. SOL-BELT-1
  deploy <DEVICE>          Step 7  - deploy a stowed drone
  mine <DEVICE> <RES>      Step 8  - start mining, e.g. carbon
  inventory                Step 9  - stockpiled resources
  retarget <DEVICE> <RES>  Step 10 - switch drone's resource
  blueprints               Step 11 - what you can print
  print [TYPE]             Step 12 - default: mining_drone
  tutorials                Tutorial progress / next objective
  overview                 Storylines, events, opportunities
  stream                   Tail the SSE event stream (Ctrl-C to stop)
EOF
}

cmd="${1:-help}"; shift || true
case "$cmd" in
  me)         get "/accounts/me" ;;
  messages)   get "/messages" ;;
  events)     get "/events" ;;
  scan)       need_code; post "/replicants/$RS_CODE/scan" ;;
  vessel)     need_code; get "/replicants/$RS_CODE" ;;
  travel)     need_code; post "/replicants/$RS_CODE/travel" "{\"destination\": \"${1:?location}\"}" ;;
  deploy)     device "${1:?device code}" '{"command": "deploy"}' ;;
  mine)       device "${1:?device code}" "{\"command\": \"start_mining\", \"resource_type\": \"${2:?resource}\"}" ;;
  retarget)   device "${1:?device code}" "{\"command\": \"retarget\", \"resource_type\": \"${2:?resource}\"}" ;;
  inventory)  need_code; get "/replicants/$RS_CODE/inventory" ;;
  blueprints) get "/blueprints" ;;
  print)      need_code; post "/replicants/$RS_CODE/print" "{\"device_type\": \"${1:-mining_drone}\"}" ;;
  tutorials)  get "/tutorials" ;;
  overview)   get "/overview" ;;
  stream)     curl -sSN "$BASE/events/stream" -H "Authorization: Bearer $API_KEY" -H "Accept: text/event-stream" ;;
  help|-h|--help) usage ;;
  *) echo "Unknown command: $cmd" >&2; usage >&2; exit 1 ;;
esac
