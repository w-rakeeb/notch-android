# Contributing to Notch

Small fixes, documentation and reproducible bug reports are welcome. Start with [Discussions](https://github.com/w-rakeeb/notch-android/discussions) for design questions or an [issue](https://github.com/w-rakeeb/notch-android/issues/new/choose) for a specific bug.

1. Read the [code of conduct](CODE_OF_CONDUCT.md), fork the repository and create a branch for one change.
2. Follow the [build guide](docs/Building.md). Use a separate emulator or test phone with made-up entries.
3. Add a regression check in `source/test/TaskTest.java` when practical. Run `./Build.ps1`. Keep basic features usable offline. Preserve old backup support.
4. For UI changes, check light and dark themes, both layouts, large text and a narrow screen. For alarms, test cancellation, the locked screen and denied permissions.
5. Review the diff. Keep keys, APKs, backups, personal captures, project codes and test endpoints out of commits. Explain the behavior, how you tested and any limitations in your pull request.

Submit only contributions you have the right to distribute under GPL-3.0-only. Include the license and origin for third-party assets. Please [report security issues privately](SECURITY.md).
