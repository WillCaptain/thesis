#!/usr/bin/env bash
# Disposable postgres-local profile for world-entitir opt-in suites.
# Creates uniquely named DBs, verifies markers, runs tests, drops only those DBs.
set -euo pipefail
AUDIT_DIR=${1:-.}
SUFFIX=$(date +%Y%m%d%H%M%S)
MARKER="thesis-f07-$SUFFIX"
HOST=localhost
PORT=5432
mkdir -p "$AUDIT_DIR"

SERVER_INFO=$(psql -h "$HOST" -p "$PORT" -d postgres -Atc "SELECT inet_server_addr(), inet_server_port(), current_user, version();")
{
  echo "$SERVER_INFO"
  echo "marker=$MARKER"
} >"$AUDIT_DIR/server-identity.txt"

EXPERIENCE_DB="entitir_experience_verify_${SUFFIX}"
EVENT_GOAL_DB="entitir_event_goal_verify_${SUFFIX}"
RECOVERY_DB="entitir_recovery_verify_${SUFFIX}"
JOURNAL_DB="entitir_runtime_journal_verify_${SUFFIX}"
DOMAIN_DB="entitir_editor_acceptance_${SUFFIX}"
OWNERSHIP_DB="entitir_domain_fix_verify_${SUFFIX}"
CREATED=("$EXPERIENCE_DB" "$EVENT_GOAL_DB" "$RECOVERY_DB" "$JOURNAL_DB" "$DOMAIN_DB" "$OWNERSHIP_DB")

cleanup() {
  for db in "${CREATED[@]}"; do
    dropdb -h "$HOST" -p "$PORT" --if-exists "$db" || true
  done
}
trap cleanup EXIT

for db in "${CREATED[@]}"; do
  createdb -h "$HOST" -p "$PORT" "$db"
  psql -h "$HOST" -p "$PORT" -d "$db" -v ON_ERROR_STOP=1 \
    -c "CREATE TABLE f07_run_marker(marker text primary key); INSERT INTO f07_run_marker VALUES ('$MARKER');" >/dev/null
done
printf '%s\n' "${CREATED[@]}" >"$AUDIT_DIR/created-databases.txt"

export ENTITIR_EXPERIENCE_TEST_URL="jdbc:postgresql://${HOST}:${PORT}/${EXPERIENCE_DB}"
export ENTITIR_EVENT_GOAL_TEST_URL="jdbc:postgresql://${HOST}:${PORT}/${EVENT_GOAL_DB}"
export ENTITIR_RECOVERY_TEST_URL="jdbc:postgresql://${HOST}:${PORT}/${RECOVERY_DB}"
export AIPP_REPLAY_TEST_URL="jdbc:postgresql://${HOST}:${PORT}/${RECOVERY_DB}"
export ENTITIR_RUNTIME_JOURNAL_TEST_URL="jdbc:postgresql://${HOST}:${PORT}/${JOURNAL_DB}"
export ENTITIR_DOMAIN_TEST_URL="jdbc:postgresql://${HOST}:${PORT}/${DOMAIN_DB}"
export ENTITIR_OWNERSHIP_TEST_URL="jdbc:postgresql://${HOST}:${PORT}/${OWNERSHIP_DB}"
env | grep -E '^(ENTITIR_|AIPP_REPLAY_)' | sort >"$AUDIT_DIR/env.txt"

ROOT=$(cd "$(dirname "$0")/../../../../entitir" 2>/dev/null && pwd || echo "/Users/imac/Documents/code/github/entitir")
cd "$ROOT"
mvn -pl world-entitir -am -Dsurefire.failIfNoSpecifiedTests=false \
  -Dtest=ExperiencePostgresTest,EventGoalPostgresTest,PostgresSuspensionStoreTest,RuntimeExecutionJournalPostgresTest,OntologyEventResolutionStorePostgresTest,WorldDomainPostgresTest,DomainOwnershipPostgresTest,InvocationIdentityPostgresConfigTest \
  test | tee "$AUDIT_DIR/mvn.log"
