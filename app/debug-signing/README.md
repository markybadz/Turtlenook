# Debug signing key (test builds only)

This is a public, debug-only key (password `android`) so every test APK from GitHub Actions
is signed the same way and installs over the previous one. It is NOT the Play upload key and
must never be used for release builds. Keep the real upload/release keystore out of git.
