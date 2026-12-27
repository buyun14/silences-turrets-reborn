#!/usr/bin/env bash
# Run from an isolated Linux checkout. Supply a Gradle executable via GRADLE if needed.
set -euo pipefail
port=${1:-36471}
[[ $port =~ ^[1-9][0-9]{3,4}$ && $port -le 65534 ]] || { echo "Invalid test port"; exit 1; }
pilot=$((port + 1))
run=neoforge/build/p7-server
[[ ! -e $run/p7-world && ! -e $run/server.properties ]] || { echo "Require a new test directory"; exit 1; }
mkdir -p "$run"
cat > "$run/server.properties" <<EOF
server-ip=127.0.0.1
server-port=$port
online-mode=false
white-list=true
enforce-secure-profile=false
level-name=p7-world
gamemode=creative
difficulty=peaceful
view-distance=4
simulation-distance=4
spawn-protection=0
level-seed=12345
EOF
for role in Pilot Observer; do
    mkdir -p "neoforge/build/p7-$role"
    printf 'onboardAccessibility:false\nrenderDistance:4\nmaxFps:60\n' > "neoforge/build/p7-$role/options.txt"
done
cat > "$run/whitelist.json" <<EOF
[{"name": "FleetPilot", "uuid": "7712bb40-7338-3658-892d-9c27e9189006"}, {"name": "FleetObserver", "uuid": "b6b14aef-1c77-3eb2-854c-084e88854573"}]
EOF
echo normal > "$run/p7.profile"
python3 scripts/p7_net.py "$port" "$pilot" > proxy.log 2>&1 &
proxy=$!
trap 'kill "$proxy" 2>/dev/null || true' EXIT
for phase in 1 2; do
    args=(-I scripts/p7.gradle "-Pp7Pilot=$pilot" "-Pp7Observer=$port" "-Pp7Phase=$phase")
    log="server$phase.log"
    : > "$log"
    timeout 600 "${GRADLE:-gradle}" "${args[@]}" :neoforge:runServer > "$log" 2>&1 &
    server=$!
    until grep -q 'Done (.*)! For help' "$log"; do
        kill -0 "$server" && kill -0 "$proxy" || exit 1
        sleep 1
    done
    clients=()
    for role in Pilot Observer; do
        timeout 480 xvfb-run -a "${GRADLE:-gradle}" "${args[@]}" ":neoforge:runP7$role" > "$role$phase.log" 2>&1 &
        clients+=($!)
    done
    wait "$server"
    for pid in "${clients[@]}"; do wait "$pid"; done
    grep 'P7 PASS' "$log"
    if grep -q 'AssertionError' "$log" "Pilot$phase.log" "Observer$phase.log"; then exit 1; fi
    if [[ $phase == 1 ]]; then
        grep 'P7 PASS latency' "$log"
        grep 'P7 PASS remote sections' Pilot1.log
        grep 'P7 PASS restored' Pilot1.log
    else
        grep 'P7 PASS restart' "$log"
    fi
done
