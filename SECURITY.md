# Security Policy

Momentum is a sample Android application and does not currently process server-side accounts, payments, or production user credentials. Security reports are still welcome.

## Supported Versions

Only the current `main` branch is supported for security fixes.

## Reporting a Vulnerability

Please do not open a public issue for a vulnerability. Contact the maintainers privately with:

- A clear description of the issue
- Steps to reproduce
- Affected files, screens, or APIs
- Potential impact
- Suggested fix, if known

Expected maintainer response:

- Acknowledge the report when received
- Confirm whether the issue is reproducible
- Prepare and publish a fix when appropriate
- Credit reporters when requested and safe to do so

## Scope

In scope:

- Local data exposure
- Notification permission or intent handling issues
- Unsafe backup, export, or logging behavior
- Dependency or build configuration issues with security impact

Out of scope:

- Denial of service against local debug builds
- Reports requiring rooted devices without a practical exploit path
- Findings in generated build output
