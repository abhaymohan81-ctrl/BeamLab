# BeamLab

**Interactive Java/JavaFX beam analysis for engineering statics.**

Developed by **Abhay Mohan**, Georgia Institute of Technology.

BeamLab began as a simple statics calculator and evolved into a desktop application combining object-oriented load models, engineering calculations and custom interactive graphics.

## Application Preview

![BeamLab Dashboard](./screenshots/Dashboard.png)

*Interactive beam configuration, loading and structural analysis.*

## Analysis and Visualization

### Distributed Loading

![Distributed Load](./screenshots/distributed-load.png)

### Combined Loading

![Combined Loading](./screenshots/combined-loading.png)

### Interactive Section Inspection

![Section Inspection](./screenshots/section-inspection.png)

Inspect axial force, shear force and bending moment at any position along the beam using synchronized mouse tracking.

## Engineering Verification

- 485 automated backend checks passed.
- 100 independently evaluated mixed-load beam configurations.
- 60,300 additional successful numerical comparisons.
- User-tested JavaFX application on Windows.

BeamLab is designed for educational engineering analysis and is not certified for safety-critical structural design.

## Features

- Horizontal, simply supported beams with a pin at A and a roller at B.
- Two-dimensional point forces, uniform distributed loads and signed applied moments.
- Support reactions and internal axial force, shear force and bending moment.
- Maximum absolute internal forces and moments, including interior zero-shear extrema.
- Live beam/load visualization and color-coded, shaded diagrams.
- Synchronized mouse tracking and numerical section inspection.
- Load addition/removal, input validation, keyboard shortcuts and a custom dark-green theme.
- Static equilibrium and roller uplift checks.

## Getting started

### Requirements

- JDK 11 or newer (development setup: JDK 11).
- JavaFX 17 SDK for your operating system and processor architecture.
- Windows PowerShell for the following examples. JavaFX is not included in this source archive.

Use a compatible JDK/JavaFX combination. The JavaFX SDK path must point directly to the directory containing `javafx.controls.jar`, not the Downloads folder.

### Build and run on Windows

Open PowerShell in the project folder containing the nine Java files and `beamlab.css`.

```powershell
java -version
javac -version

$FX = "C:\path\to\javafx-sdk-17\lib"
Test-Path "$FX\javafx.controls.jar"

javac -encoding UTF-8 --module-path "$FX" --add-modules javafx.controls BeamLabApp.java Beam.java BeamSolver.java Load.java PointLoad.java MomentLoad.java DistributedLoad.java DiagramPoint.java Main.java

java --module-path "$FX" --add-modules javafx.controls BeamLabApp
```

Replace the example path with your actual extracted JavaFX SDK location. The `Test-Path` command should print `True`. Set `$FX` again when opening a new PowerShell session. Keep `beamlab.css` alongside the compiled application class so the theme can load.

### Run the backend tests

These tests do not require JavaFX:

```powershell
javac -encoding UTF-8 Beam.java BeamSolver.java Load.java PointLoad.java MomentLoad.java DistributedLoad.java DiagramPoint.java Main.java
java Main
```

Expected result for the reviewed source: **485 passed, 0 failed**. The test program returns a nonzero exit code if any check fails.

## Using BeamLab

1. Enter the beam length in meters and create a beam.
2. Choose a load type. Enter point loads in kN, moments in kN·m or distributed loads in kN/m.
3. Enter positions in meters, or use `start`, `middle` and `end`.
4. Enter force directions numerically in degrees, or use `up`, `down`, `left`, `right`.
5. Click **Add Load** or press Enter in an input field. Tab moves between controls; Delete removes the selected applied load.
6. Hover over any internal-force diagram to inspect the section across all three plots.

Positive x is rightward, positive y upward, and positive rotations counterclockwise. Axial force is positive in tension; shear is positive downward on the left section's cut face; bending moment is positive in sagging. At an interior point discontinuity, the numerical inspector defaults to the right-hand limit. Beam endpoints use the inside limit.

## Example validation case

Create a 20 m beam and apply a 5 kN/m uniformly distributed load from `start` to `end` at `down` (270 degrees).

| Quantity | Expected result |
|---|---:|
| Horizontal reaction | 0 kN |
| Vertical reaction at A | 50 kN |
| Vertical reaction at B | 50 kN |
| Maximum absolute shear | 50 kN |
| Zero-shear position | 10 m |
| Maximum bending moment | 250 kN·m at 10 m |

The axial diagram is zero, the shear diagram is linear, and the bending diagram is parabolic.

## Architecture

| File | Responsibility |
|---|---|
| `Beam.java` | Geometry, validated load collection and resultant totals |
| `Load.java` | Abstract load interface and shared direction calculations |
| `PointLoad.java` | Concentrated 2D forces |
| `MomentLoad.java` | Concentrated couples |
| `DistributedLoad.java` | Uniform load resultants, including partial loaded lengths |
| `BeamSolver.java` | Reactions, section equilibrium, extrema and diagram data |
| `DiagramPoint.java` | Immutable diagram coordinates |
| `BeamLabApp.java` | JavaFX UI, input handling, drawing and section inspection |
| `Main.java` | Standalone backend regression test harness |
| `beamlab.css` | Dark-green visual theme |

The model uses SI base force and moment units (N, N·m, N/m); the UI converts to kN-based display units. The solver uses polymorphic load contributions and evaluates critical positions plus zero-shear intersections. The bending diagram uses sampled coordinates; the section inspector evaluates the equations directly.

## Engineering assumptions and limitations

BeamLab is an educational static-equilibrium tool for horizontal, simply supported beams. It does not model stress, deflection, nonlinear behavior, indeterminate structures or support separation after uplift. The uplift check is a warning, not a contact-mechanics solver. Equilibrium is checked with an absolute numerical tolerance. Floating-point calculations and plots are approximate; extremely large or small inputs can exceed numerical limits. Graphs use schematic load arrows and fixed-size canvases.

Results are not certified for safety-critical structural design and should be independently checked before any real-world use.

## Roadmap

- Complete Windows smoke testing and publish a source-release tag.
- Package a portable Windows desktop application.
- Save and reopen beam configurations.
- Export numerical results and diagrams.
- Explore additional supports and stress/deflection analysis.
