# FallingDiamonds

Android library for the chest screen in SaveAnOwl.

Diamonds can be dragged into the chest or tapped. Clearly visible ambient stars and bubbles rise from the chest within the same centered width as the chest and diamond row, behind the diamonds. Colorful firework bursts remain visible in front of that background.
When the five-slot row fills and another diamond enters, the settled diamonds fall away and their composables are removed from memory.

## Publishing

Pushing to `master` or `main` runs the GitHub Actions workflow. It builds and tests the release variant, then publishes `pro.progr:fallingdiamonds` to GitHub Packages. The workflow uses the repository's `GITHUB_TOKEN`; no package secret is required.

SaveAnOwl resolves the package from `https://maven.pkg.github.com/anastas-makar/FallingDiamonds` and should use the version published in `app/build.gradle.kts`.
