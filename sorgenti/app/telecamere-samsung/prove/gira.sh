#!/bin/bash
# uso: gira.sh [dvrip]  (con dvrip il DVR finto non ha la porta RTSP)
Q="$(cd "$(dirname "$0")" && pwd)"; cd /tmp/tz/prova; export NODE_PATH=/opt/node-tools/node_modules WS=/tmp/tz/nm/node_modules/ws
python3 -u "$Q/dvr-finto.py" $1 > dvr.log 2>&1 & A=$!; node "$Q/server.js" "$Q/../tv" /tmp/tz/vetro > srv.log 2>&1 & B=$!; sleep 1.5
timeout 110 node "$Q/prova.js"; R=$?; kill $A $B; tail -5 srv.log; sort dvr.log | uniq -c | sort -rn | head -12; exit $R
