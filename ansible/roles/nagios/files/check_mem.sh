#!/bin/bash
# Nagios plugin: memory usage from /proc/meminfo (uses MemAvailable, so cache is not counted as used)
# Usage: check_mem.sh -w 80 -c 90      (percent used)
WARN=80; CRIT=90
while getopts "w:c:" opt; do
  case $opt in w) WARN=$OPTARG ;; c) CRIT=$OPTARG ;; *) echo "UNKNOWN - bad arguments"; exit 3 ;; esac
done
TOTAL=$(awk '/^MemTotal:/ {print $2}' /proc/meminfo)
AVAIL=$(awk '/^MemAvailable:/ {print $2}' /proc/meminfo)
if [ -z "$TOTAL" ] || [ -z "$AVAIL" ]; then echo "UNKNOWN - cannot read /proc/meminfo"; exit 3; fi
USED=$((TOTAL - AVAIL))
PCT=$((USED * 100 / TOTAL))
MSG="${PCT}% used ($((USED/1024)) MB of $((TOTAL/1024)) MB) | mem_used=${PCT}%;${WARN};${CRIT};0;100"
if [ "$PCT" -ge "$CRIT" ]; then echo "MEMORY CRITICAL - $MSG"; exit 2
elif [ "$PCT" -ge "$WARN" ]; then echo "MEMORY WARNING - $MSG"; exit 1
else echo "MEMORY OK - $MSG"; exit 0; fi
