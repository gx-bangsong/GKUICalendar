#!/usr/bin/env bash
# Run Gradle while preserving its complete output, retrying transient Maven
# Central rate limits, and annotating actionable failures in GitHub Actions.
set -uo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 TASK_LABEL COMMAND [ARG ...]" >&2
  exit 2
fi

task_label=$1
shift
log_dir="${RUNNER_TEMP:-${TMPDIR:-/tmp}}/gradle-diagnostics"
mkdir -p "$log_dir"
max_attempts=${GRADLE_RETRY_ATTEMPTS:-3}
base_delay_seconds=${GRADLE_RETRY_BASE_DELAY_SECONDS:-15}

for ((attempt = 1; attempt <= max_attempts; attempt++)); do
  log_file="$log_dir/${task_label//[^a-zA-Z0-9_.-]/_}-${attempt}-$$.log"
  echo "Gradle task '$task_label' (attempt $attempt/$max_attempts)"

  set +e
  "$@" >"$log_file" 2>&1
  status=$?
  set -e

  if [[ $status -eq 0 ]]; then
    cat "$log_file"
    exit 0
  fi

  if grep -Eqi '(status code|HTTP|response)[^[:digit:]]*429|Too Many Requests' "$log_file" \
      && [[ $attempt -lt $max_attempts ]]; then
    delay=$((base_delay_seconds * attempt))
    echo "::warning title=Transient dependency rate limit::Gradle received HTTP 429 from a dependency repository. Retrying in ${delay}s (attempt $((attempt + 1))/$max_attempts)."
    sleep "$delay"
    continue
  fi

  cat "$log_file"
  python3 .github/scripts/annotate-gradle-failure.py "$log_file" "$task_label"
  exit "$status"
done

# The loop exits through success or failure handling above; this is defensive.
exit 1
