# Debug signing key

This repository includes `dpi-debug.keystore` so GitHub Actions can sign every debug APK with the same certificate without GitHub Secrets.

- Store password: `android`
- Key alias: `androiddebugkey`
- Key password: `android`
- SHA-256 certificate fingerprint: `88:82:65:38:F2:39:AD:04:77:D9:71:AD:98:CA:DA:66:61:7A:02:23:A9:F4:B3:2C:3A:11:AD:E5:10:4F:18:7A`

**Debug builds only.** This is intentionally not a production/private release key. Because this repository is public, anyone can copy the key and sign an APK with the same application identity. Never reuse it for another app.
