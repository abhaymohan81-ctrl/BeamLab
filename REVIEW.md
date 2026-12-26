# BeamLab source review — 24 December 2026

Review of the supplied source archive, not of the live GitHub repository. This is a review candidate for the planned v0.3.0 beta, not an already published release.

## Verification

| Check | Outcome |
|---|---|
| Original backend test harness | 464 passed, 0 failed |
| Revised backend test harness | 485 passed, 0 failed |
| Independent seeded mixed-load audit | 100 beams, 60,300 comparisons passed |
| Syntax parsing of all nine Java sources | 0 syntax errors |
| JavaFX compilation and graphical execution | Pending — JavaFX SDK and Windows desktop were not available in the review environment |
| CS 1331 Checkstyle | Not run; course configuration was not available |

The backend was compiled and executed using the OpenJDK 21 compiler with Java 11 source/target settings. This checks language syntax and the tested behavior, not an actual JDK 11/JavaFX 17 runtime. The independent audit compared reactions and internal section forces against separately constructed load resultants for 100 deterministic mixed-load beams, and verified that sampled magnitudes did not exceed the reported maxima.

## Changes

- Reindented Java sources, grouped related controls and imports, documented the abstract load contract, clarified diagram rendering stages, removed duplicate angle documentation and outdated comments.
- Preserved the original application architecture, public solver methods, UI color palette, keyboard commands, section inspection, support convention and diagram behavior. Existing inspection reset behavior was retained.
- Centralized angle normalization and exact cardinal components so a purely vertical load has no spurious horizontal force (and vice versa). Near-cardinal directions retain their real components.
- Avoided summing distributed-load endpoints to compute the centroid; scaled the zero-shear interpolation to reduce overflow risk and excluded rounded roots landing at existing interval endpoints.
- Rejected nonfinite individual or combined load resultants before changing the model. Added regression checks for cardinal angles, normalization, the full-span 20 m UDL case and overflow rejection.
- Reused the existing canvas-clear helper, preserved diagram-specific headings, and allowed status messages to wrap.
- Added a failing-test exit code and expanded README build, setup, scope and usage instructions.

## Windows smoke test before publishing

1. Build the sources using the README PowerShell commands. Run Main and confirm 485/485.
2. Launch BeamLab; verify the dark stylesheet and ordinary window/scroll behavior.
3. Try invalid length, NaN, Infinity, and out-of-range positions; errors should not discard a previously valid beam or load list.
4. Create a 20 m beam, add a 5 kN/m downward load from start to end, and check Ay=By=50 kN, V(0)=50 kN, V(20)=-50 kN, M(10)=250 kN·m.
5. Add a point load and applied moment; verify load symbols, diagram discontinuities, section inspection and extrema.
6. Verify Enter submission, Tab navigation, direction/position keywords, input focus, Delete removal and the confirmation dialog when replacing a loaded beam.
7. Check that the tracking lines clear when the beam/loads change and that status messages and diagram labels are legible on your screen.

## Remaining limitations

This audit does not validate every possible numerical input; cumulative/intermediate forces and moments can still overflow in extreme scenarios despite finite input/resultant checks. Fixed-size canvas behavior, overlapping load labels, and browser-independent Windows packaging remain future work. No change was made to the remote repository, no license was chosen, and no executable was built. This tool is for educational statics, not certified structural design.
