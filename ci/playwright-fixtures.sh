#!/usr/bin/env bash
# SLD-E2E-1 — enable the real Playwright/Chromium browser suites in CI.
# Installs the Chromium build matching the pinned Playwright version, publishes
# the current plugin to mavenLocal and generates the LTR + RTL HTML fixtures
# from the root dogfooding consumer.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# Playwright 1.52 has no ubuntu26.04 build; the CI container is ubuntu26.04.
# Use the ubuntu24.04 Chromium build (system deps are baked in cccp-ci-base).
export PLAYWRIGHT_HOST_PLATFORM_OVERRIDE="${PLAYWRIGHT_HOST_PLATFORM_OVERRIDE:-ubuntu24.04-x64}"
export PLAYWRIGHT_BROWSERS_PATH="${PLAYWRIGHT_BROWSERS_PATH:-$HOME/.cache/ms-playwright}"
PLAYWRIGHT_VERSION="$(sed -n 's/^playwright = "\(.*\)"/\1/p' "$ROOT/slider-plugin/gradle/libs.versions.toml")"
if [ -z "$PLAYWRIGHT_VERSION" ]; then
  printf 'playwright version not found in slider-plugin/gradle/libs.versions.toml\n' >&2
  exit 1
fi

printf 'Installing Chromium for Playwright %s into %s\n' "$PLAYWRIGHT_VERSION" "$PLAYWRIGHT_BROWSERS_PATH"
installed=0
for attempt in 1 2 3; do
  if timeout 300 npx --yes "playwright@${PLAYWRIGHT_VERSION}" install chromium; then
    installed=1
    break
  fi
  printf 'Playwright install attempt %s failed — retrying\n' "$attempt" >&2
  sleep 5
done
if [ "$installed" -ne 1 ]; then
  printf 'Playwright Chromium install failed after 3 attempts\n' >&2
  exit 1
fi

printf 'Publishing slider-plugin to mavenLocal for fixture rendering\n'
(cd "$ROOT/slider-plugin" && ./gradlew publishToMavenLocal --no-daemon --console=plain)

printf 'Generating LTR + RTL Playwright fixtures from the root consumer\n'
(cd "$ROOT" && ./gradlew generatePlaywrightFixtures --no-daemon --console=plain)
