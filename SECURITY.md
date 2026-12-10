# Security Policy

## Supported Versions

| Version | Supported |
|---|---|
| `1.5.x` | Yes |
| `1.0.x` | Security fixes only |

## Security Architecture

- Tacet operates **offline-first** with zero telemetry, analytics, or ads.
- Privileged package operations run through [Shizuku](https://shizuku.rikka.app/) (`moe.shizuku.manager.permission.API_V23`) or an explicit, user-enabled `su` fallback.
- Remote network requests are restricted to user-initiated or configured JSON definition list syncs.
- Cloud/ADB backups are disabled (`android:allowBackup="false"`).

## Reporting a Vulnerability

If you discover a security issue (for example, shell command injection, unsafe intent handling, or guardrail bypass), please **do not** open a public issue with exploit details.

Instead, report it privately via GitHub Security Advisories (**Security → Advisories → Report a vulnerability**) with:
1. A clear description of the vulnerability and affected component/module.
2. Steps to reproduce or a minimal proof of concept.
3. Device Android version and Shizuku/Sui mode.

We will acknowledge reports within 72 hours and coordinate a fix before public disclosure.
