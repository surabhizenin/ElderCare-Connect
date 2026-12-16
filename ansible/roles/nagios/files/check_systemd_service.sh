#!/bin/bash
# Nagios plugin: is a systemd service active?
# Usage: check_systemd_service.sh eldercare
SERVICE="$1"
if [ -z "$SERVICE" ]; then echo "UNKNOWN - no service name given"; exit 3; fi
STATE=$(systemctl is-active "$SERVICE" 2>/dev/null)
case "$STATE" in
  active)     echo "SERVICE OK - $SERVICE is running"; exit 0 ;;
  activating|reloading) echo "SERVICE WARNING - $SERVICE is $STATE"; exit 1 ;;
  *)          echo "SERVICE CRITICAL - $SERVICE is ${STATE:-unknown}"; exit 2 ;;
esac
