# Assets & Sources

All visual assets and image-processing overlays in Keepsake are generated locally with no third-party stock media, no real camera/film brand artwork, and no network downloads required.

| Asset | Source | License |
|---|---|---|
| Film grain, dust specks, vertical scratches | Procedural GLSL ES 2.0 in `KeepsakeShader.kt` | Original (this repo) |
| Light leaks, halation bloom, soft blur, chromatic aberration | Procedural GLSL ES 2.0 in `KeepsakeShader.kt` | Original (this repo) |
| Scanlines, chroma bleed, line jitter, flash falloff, vignette | Procedural GLSL ES 2.0 in `KeepsakeShader.kt` | Original (this repo) |
| Instant white border, film border, dark matte frame, quartz & camcorder date stamps | Procedural Android Canvas in `PhotoOverlayRenderer.kt` | Original (this repo) |
| 2.5D vintage camera illustrations (all 8 bodies) | Original layered Jetpack Compose Canvas artwork in `CameraArt.kt` (swappable per camera body) | Original (this repo) |
| Adaptive launcher icon & monochrome themed icon | Original Android VectorDrawable artwork in `res/drawable/ic_launcher_*.xml` | Original (this repo) |
| UI icons | AndroidX Material Icons Extended (`androidx.compose.material:material-icons-extended`) | Apache-2.0 |
