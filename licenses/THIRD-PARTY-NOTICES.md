# Third-party licenses

HWA Converter itself is GPL-3.0; see the LICENSE file in the repo
root. The bundled and linked third-party parts keep their own
licenses:

- FFmpegKit full-GPL (the maintained 8.1.9 build, and the retired
  arthenica 6.0 build in the legacy edition), including FFmpeg and
  its GPL libraries such as libx264 and libx265: GPL-3.0, the same
  text as the repo root LICENSE. What is inside each AAR is recorded
  in app/libs/VENDORED.md.
- Vazirmatn, the bundled Persian typeface (subsetted): SIL Open
  Font License 1.1, full text in licenses/Vazirmatn-OFL.txt, copied
  from the upstream project at github.com/rastikerdar/vazirmatn.
- AndroidX and Jetpack Compose libraries, Material icons, the
  Kotlin standard library and ExifInterface: Apache License 2.0,
  full text in licenses/Apache-2.0.txt. Copyright the Android Open
  Source Project and JetBrains respectively, as their published
  package metadata states.
- smart-exception-java (FFmpegKit's one transitive dependency):
  its Maven Central package metadata declares the 3-Clause BSD
  License. The published jar carries no license file and the
  upstream repository no longer exists, so the exact copyright line
  could not be copied from an authoritative source. The license
  name and where it was read from are recorded here instead of a
  reconstructed text.
