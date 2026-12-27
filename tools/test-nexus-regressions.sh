#!/usr/bin/env bash
# Keep regression tests mandatory. Retry only a Maven Central HTTP 429 dependency failure.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
log="$(mktemp)"
trap 'rm -f "$log"' EXIT
for attempt in 1 2 3; do
  if bash ./gradlew --no-daemon --no-configuration-cache --stacktrace :app:testModernDebugUnitTest \
    --tests 'app.gamenative.mods.ModArchiveExtractorTest' \
    --tests 'app.gamenative.mods.ModArchiveNamespaceGuardTest' \
    --tests 'app.gamenative.powercontrol.NexusPreflightPolicyTest' \
    --tests 'app.gamenative.optimize.NexusSessionAdviceTest' \
    --tests 'app.gamenative.deals.NexusDealTest' \
    --tests 'app.gamenative.connect.NexusRemoteServiceTest' \
    --tests 'app.gamenative.inputcontrols.NexusStudioSearchTest' \
    --tests 'app.gamenative.update.NexusUpdatePolicyTest' \
    --tests 'app.gamenative.optimize.NexusBenchmarkTest' \
    --tests 'app.gamenative.support.NexusSupportReportTest' \
    --tests 'app.gamenative.runtime.NexusRuntimeInventoryTest' \
    --tests 'app.gamenative.utils.NexusCompatibilityRetentionTest' \
    --tests 'app.gamenative.workshop.NexusWorkshopSnapshotTest' \
    --tests 'app.gamenative.optimize.NexusLocalPredictorTest' \
    --tests 'app.gamenative.connect.NexusStreamingClientTest' \
    --tests 'app.gamenative.cloud.NexusPortableEnvelopeTest' \
    --tests 'app.gamenative.community.NexusCommunityEvidenceTest' \
    --tests 'app.gamenative.security.NexusExternalLaunchPolicyTest' \
    --tests 'app.gamenative.security.NexusUpdateIsolationTest' \
    --tests 'app.gamenative.security.NexusCredentialEnvelopeTest' \
    --tests 'app.gamenative.security.NexusSteamSessionWriteTest' \
    --tests 'app.gamenative.utils.CloudSaveBackupManagerTest' 2>&1 | tee "$log"; then
    exit 0
  fi
  if ! grep -Fq 'repo.maven.apache.org/maven2/' "$log" || ! grep -Eq 'status code 429|HTTP 429' "$log"; then
    exit 1
  fi
  if grep -Eq '([0-9]+ tests completed, [1-9][0-9]* failed|> Task .* FAILED.*test)' "$log"; then
    exit 1
  fi
  if [ "$attempt" -eq 3 ]; then
    exit 1
  fi
  echo "Maven Central rate limit: retry $((attempt + 1))/3 after backoff."
  sleep "$((attempt * 45))"
done
exit 1
