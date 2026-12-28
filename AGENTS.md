# Agent Instructions

## Build Environment

This repository uses Gradle 7.5 (`gradle/wrapper/gradle-wrapper.properties`) with Android Gradle Plugin (AGP) 7.4.2 and Kotlin 1.8.0 (`build.gradle`).

- **JDK Requirement:** Use **JDK 17** when running Gradle commands. Gradle 7.5 supports up to Java 18 and fails on JDK 21+.
- If your default `java` is not JDK 17, set `JAVA_HOME` before invoking `./gradlew`, for example:
  ```bash
  export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
  ```

## Common Gradle Commands

Run all Gradle commands from the repository root with JDK 17:

- **Assemble debug artifacts** (`:library` and `:test`):
  ```bash
  ./gradlew assembleDebug
  ```
- **Run instrumented tests** (requires a connected Android device or emulator; neither module has JVM unit tests under `src/test`, so `testDebugUnitTest` runs no tests):
  ```bash
  ./gradlew :test:connectedDebugAndroidTest
  ```
- **Run Android Lint:**
  ```bash
  ./gradlew :library:lint  # :test lint has existing InvalidSetHasFixedSize errors
  ```
