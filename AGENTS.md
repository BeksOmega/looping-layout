# AGENTS.md

Guidelines for contributors and automated coding agents working on `looping-layout`.

## Project structure

- `:library` — Android library module containing `LoopingLayoutManager`, `LoopingSnapHelper`, `DirectionDeciders`, `ViewPickers`, and `LoopableIntExtensions`.
- `:test` — Android test application and instrumentation tests (`test/src/main` and `test/src/androidTest`).
- `scripts/` — Maven Central / Sonatype publishing scripts. Do not modify publishing scripts unless explicitly requested.

## Toolchain requirements

- **Gradle**: 7.5 (via `./gradlew`)
- **Android Gradle Plugin**: 7.4.2
- **Kotlin**: 1.8.0
- **JDK**: 11 or 17 (Gradle 7.5 does not support JDK 21+; ensure `JAVA_HOME` points to JDK 11 or 17).

## Local setup

Install optional pre-commit hooks to catch formatting, whitespace, final newline, and YAML issues locally before committing:

```bash
pre-commit install
```

## Verification commands (matching CI)

Before committing or pushing, run the same checks that `.github/workflows/pull_request.yml` runs in CI:

```bash
# Auto-format Kotlin, Gradle, YAML, and Markdown files
./gradlew spotlessApply

# Verify formatting (fails on style drift, trailing semicolons, unused or wildcard imports, trailing whitespace)
./gradlew spotlessCheck

# Run strict Android Lint across :library and :test (warnings are treated as errors)
./gradlew lintDebug

# Run the exact combined lint job from CI
./gradlew spotlessCheck lintDebug --stacktrace

# Run JVM unit tests, API check, and build debug, release, and instrumentation test artifacts
./gradlew test assembleDebug assembleAndroidTest :library:assembleRelease :library:lint :library:apiCheck
```

## Guardrails

- Do not disable lint checks, add `continue-on-error: true`, or weaken `abortOnError` / `warningsAsErrors` in `library/build.gradle` or `test/build.gradle`.
- Do not modify existing instrumentation test assertions to mask failures.
- Keep Kotlin imports explicit (no unused imports and no wildcard imports; configured in `.editorconfig` and enforced by Spotless/ktlint).
