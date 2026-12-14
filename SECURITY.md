# Security Policy

## Supported versions

Only the latest release receives security fixes.

## What Muteora can and cannot do

Muteora holds Android's **Notification access** permission solely to read Spotify's media session. It declares **no `INTERNET` permission**, has no analytics, and does not read notification content. Please keep it that way in contributions.

## Reporting a vulnerability

Please do **not** open a public issue for security problems.

Use GitHub's **private vulnerability reporting**: go to the repository's **Security** tab and choose **Report a vulnerability**. Include:

- A description of the issue and its impact
- Steps to reproduce, device and Android version
- A suggested fix, if you have one

You can expect an acknowledgement within about a week and a fix or explanation as soon as reasonably possible.

## Verifying downloads

Release APKs are published with a `SHA256SUMS.txt` in the `releases/` folder and on the GitHub Releases page. Verify before installing:

```bash
sha256sum -c SHA256SUMS.txt
```

Releases are signed with the maintainer's release key. Expected signing certificate SHA-256: `86ff1b6869d57c861ee0f5c5d77cefad726dbea617d96b23a426415a4088f6da`. For the highest assurance, build from source.
