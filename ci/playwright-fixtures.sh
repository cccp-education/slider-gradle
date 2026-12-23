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
PLAYWRIGHT_VERSION="$(sed -n 's/^playwright = "\(.*\)"/\1/p' "$ROOT/slider-plugin/gradle/libs.versions.toml")"
if [ -z "$PLAYWRIGHT_VERSION" ]; then
  printf 'playwright version not found in slider-plugin/gradle/libs.versions.toml\n' >&2
  exit 1
fi

printf 'Installing Chromium for Playwright %s\n' "$PLAYWRIGHT_VERSION"
npx --yes "playwright@${PLAYWRIGHT_VERSION}" install chromium

printf 'Publishing slider-plugin to mavenLocal for fixture rendering\n'
(cd "$ROOT/slider-plugin" && ./gradlew publishToMavenLocal --no-daemon --console=plain)

printf 'Generating LTR + RTL Playwright fixtures from the root consumer\n'
(cd "$ROOT" && ./gradlew generatePlaywrightFixtures --no-daemon --console=plain)
