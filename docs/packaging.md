# Packaging

`signal-space-kt` is a single JVM package at the repository root.

## Metadata

- Maven group: `io.github.signalspace`
- artifact target: `signal-space-kt`
- repository: `https://github.com/signal-space/signal-space-kt`
- supported spec: `signal-space-spec` `0.4.0`
- runtime dependency: `io.github.lazily:lazily-kt`

The package is JVM-first. Move to Kotlin Multiplatform only after the serialized
schema contract and JVM API surface are stable enough to keep source-compatible
expectations across targets.

## Checks

Run before publishing:

```bash
gradle test
```

The Gradle build currently uses a sibling `../lazily-kt` composite build in CI
and local development so the lazily dependency can be validated before a public
Maven release exists.
