# BeamLab

**An interactive Java and JavaFX structural analysis application for simply supported beams.**

Developed by Abhay Mohan, Georgia Institute of Technology.

BeamLab began as a small statics calculator and evolved into an interactive desktop application combining object-oriented engineering models, numerical analysis, and a custom graphical interface.

## Features

- Simply supported beams with a pin at the left end and a roller at the right end.
- Arbitrary two-dimensional point loads, uniform distributed loads, and applied moments.
- Automatic support reactions and internal axial forces, shear forces, and bending moments.
- Real-time, color-coded diagrams with shaded regions, discontinuities, and extrema annotations.
- Interactive section inspector with synchronized mouse tracking.
- Load management, input validation, keyboard submission and deletion.
- Equilibrium and roller uplift checks.
- Custom dark-green JavaFX theme.

## Getting started

### Requirements

- A compatible Java Development Kit (the development setup used JDK 11 and JavaFX 17).
- A matching JavaFX SDK for your operating system.
- Windows PowerShell for the example commands below.

### Build and run

From the project directory, set the JavaFX module path to your SDK's `lib` folder.

```powershell
$FX = "C:\path\to\javafx-sdk\lib"
javac -encoding UTF-8 --module-path "$FX" --add-modules javafx.controls BeamLabApp.java Beam.java BeamSolver.java Load.java PointLoad.java MomentLoad.java DistributedLoad.java DiagramPoint.java Main.java
java --module-path "$FX" --add-modules javafx.controls BeamLabApp
```

Run the backend regression tests:

```powershell
java Main
```

## Example validation case

Create a 20 m beam and apply a 5 kN/m uniformly distributed load from 0 to 20 m at 270 degrees.

| Result | Expected |
|---|---:|
| Horizontal reaction | 0 kN |
| Vertical reaction at A | 50 kN |
| Vertical reaction at B | 50 kN |
| Maximum absolute shear | 50 kN |
| Maximum bending moment | 250 kN·m at 10 m |

## Architecture

- `Beam`: stores beam geometry and validated applied loads.
- `Load`, `PointLoad`, `MomentLoad`, `DistributedLoad`: polymorphic engineering load models.
- `BeamSolver`: support reactions, internal forces, extrema, and diagram data.
- `DiagramPoint`: immutable position–value data for rendering.
- `BeamLabApp`: JavaFX visual interface, event handling and interactive diagrams.
- `beamlab.css`: visual styling.
- `Main`: regression test harness.

## Engineering assumptions and limitations

BeamLab is an educational tool for planar static loading of horizontal, simply supported beams. It does not currently perform material stress or deflection analysis, nor analyze indeterminate structures. Results should be independently checked and are not certified for safety-critical structural design.

## Development roadmap

- Initial GitHub source release and portable desktop packaging.
- Save and reopen beam configurations.
- Export numerical results and diagrams.
- Future support configurations and stress/deflection analysis.
