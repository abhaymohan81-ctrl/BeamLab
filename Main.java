import java.util.ArrayList;
import java.util.Arrays;

/**
 * Tests the mathematical engine of BeamLab.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class Main {
    private static final double TOLERANCE = 0.000001;
    private static int passed = 0;
    private static int failed = 0;

    /**
     * Runs the complete suite and reports a nonzero exit code on failure.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        testEmptyBeam();
        testPointLoad();
        testAngledPointLoad();
        testMomentLoad();
        testDistributedLoad();
        testCombinedLoads();
        testEndpointLoads();
        testInvalidInputs();
        testSectionLimits();

        testCriticalPositions();
        testZeroShearPositions();
        testMaximumInternalForces();
        testAdvancedLoading();

        testDiagramPoint();
        testEquilibriumAndUplift();
        testAxialDiagrams();
        testShearDiagrams();
        testBendingMomentDiagrams();
        testCombinedDiagrams();
        testDiagramEdgeCases();
        testReleaseRegressions();

        System.out.println("\n============================");
        System.out.println("FINAL TEST RESULTS");
        System.out.println("============================");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }

    /**
     * Verifies exact cardinal direction components and numerical input guards.
     * Also independently checks the full-span UDL used in the README.
     */
    private static void testReleaseRegressions() {
        System.out.println("\nTEST 21: Release regressions");

        PointLoad downward = new PointLoad(20000, 4, 270);
        PointLoad leftward = new PointLoad(20000, 4, 180);
        check("Vertical point load has exactly zero Fx",
                downward.getForceX() == 0.0, true);
        check("Horizontal point load has exactly zero Fy",
                leftward.getForceY() == 0.0, true);

        DistributedLoad udl = new DistributedLoad(5000, 0, 20, 270);
        check("Vertical UDL has exactly zero Fx", udl.getForceX() == 0.0, true);
        check("Partial vertical UDL has exactly zero Fx",
                udl.getForceXBefore(6) == 0.0, true);

        Beam beam = new Beam(20);
        beam.addLoad(udl);
        BeamSolver solver = new BeamSolver(beam);
        check("20 m UDL: Ax", solver.calculateReactionAx(), 0);
        check("20 m UDL: Ay", solver.calculateReactionAy(), 50000);
        check("20 m UDL: By", solver.calculateReactionBy(), 50000);
        check("20 m UDL: V(0)", solver.calculateShearForce(0), 50000);
        check("20 m UDL: V(20)", solver.calculateShearForce(20), -50000);
        check("20 m UDL: M(10)", solver.calculateBendingMoment(10), 250000);
        check("20 m UDL: maximum M", solver.calculateMaxBendingMoment(), 250000);
        checkPositions("20 m UDL: zero shear", solver.getZeroShearPositions(), 10.0);
        check("20 m UDL: equilibrium", solver.checkEquilibrium(), true);
        check("20 m UDL: axial diagram is exactly zero",
                solver.generateAxialDiagram().stream()
                .allMatch(point -> point.getValue() == 0.0), true);

        // The model must not retain an invalid load if a resultant overflows.
        checkException("Reject overflowing load moment",
                () -> beam.addLoad(new PointLoad(Double.MAX_VALUE, 20, 90)));
        check("Rejected load did not change the model", beam.getLoadCount(), 1);

        Beam largeLoads = new Beam(1);
        largeLoads.addLoad(new PointLoad(Double.MAX_VALUE, 0, 0));
        checkException("Reject overflowing combined force",
                () -> largeLoads.addLoad(new PointLoad(Double.MAX_VALUE, 0, 0)));
        check("Rejected combined load did not change the model",
                largeLoads.getLoadCount(), 1);

        check("Nearly cardinal angle is not flattened",
                new PointLoad(1000, 1, 90.000001).getForceX() != 0, true);
        check("Tiny positive direction remains positive",
                new PointLoad(1000, 1, 1e-15).getAngle() > 0, true);
        check("Tiny negative direction stays in normalized range",
                new PointLoad(1000, 1, -1e-15).getAngle() < 360, true);
    }

    private static void checkPositions(String name,
            ArrayList<Double> actual,
            Double... expected) {
        boolean correct = actual.size() == expected.length;

        if (correct) {
            for (int i = 0; i < expected.length; i++) {
                if (!Double.isFinite(actual.get(i))
                        || Math.abs(actual.get(i) - expected[i]) > TOLERANCE) {
                    correct = false;
                    break;
                }
            }
        }

        if (correct) {
            passed++;
        } else {
            failed++;
        }

        System.out.printf("%s | %s | Expected: %s | Actual: %s%n",
                correct ? "PASS" : "FAIL",
                name, Arrays.toString(expected), actual);
    }

    private static void check(String name, double actual,
            double expected) {
        boolean correct = Math.abs(actual - expected) < TOLERANCE;

        if (correct) {
            passed++;
        } else {
            failed++;
        }

        System.out.printf(
                "%s | %s | Expected: %.4f | Actual: %.4f%n",
                correct ? "PASS" : "FAIL",
                name, expected, actual);
    }

    private static void checkException(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL | " + name);
        } catch (IllegalArgumentException e) {
            passed++;
            System.out.println("PASS | " + name);
        }
    }

    /** Tests empty beam. */
    private static void testEmptyBeam() {
        System.out.println("\nTEST 1: Empty beam");

        Beam beam = new Beam(10);
        BeamSolver solver = new BeamSolver(beam);

        check("Ax", solver.calculateReactionAx(), 0);
        check("Ay", solver.calculateReactionAy(), 0);
        check("By", solver.calculateReactionBy(), 0);
        check("Axial at 5 m", solver.calculateAxialForce(5), 0);
        check("Shear at 5 m", solver.calculateShearForce(5), 0);
        check("Moment at 5 m", solver.calculateBendingMoment(5), 0);
    }

    /** Tests point load. */
    private static void testPointLoad() {
        System.out.println("\nTEST 2: Vertical point load");

        Beam beam = new Beam(10);
        beam.addLoad(new PointLoad(20000, 4, 270));

        BeamSolver solver = new BeamSolver(beam);

        check("Ax", solver.calculateReactionAx(), 0);
        check("Ay", solver.calculateReactionAy(), 12000);
        check("By", solver.calculateReactionBy(), 8000);

        check("Shear at 2 m",
                solver.calculateShearForce(2), 12000);
        check("Shear at 4 m",
                solver.calculateShearForce(4), -8000);
        check("Shear at 8 m",
                solver.calculateShearForce(8), -8000);

        check("Moment at 0 m",
                solver.calculateBendingMoment(0), 0);
        check("Moment at 4 m",
                solver.calculateBendingMoment(4), 48000);
        check("Moment at 10 m",
                solver.calculateBendingMoment(10), 0);
    }

    /** Tests angled point load. */
    private static void testAngledPointLoad() {
        System.out.println("\nTEST 3: Angled point load");

        Beam beam = new Beam(10);
        beam.addLoad(new PointLoad(20000, 3, 240));

        BeamSolver solver = new BeamSolver(beam);

        check("Ax", solver.calculateReactionAx(), 10000);
        check("Ay", solver.calculateReactionAy(), 7000 * Math.sqrt(3));
        check("By", solver.calculateReactionBy(), 3000 * Math.sqrt(3));

        check("Axial at 2 m",
                solver.calculateAxialForce(2), -10000);
        check("Axial at 3 m",
                solver.calculateAxialForce(3), 0);
        check("Axial at 8 m",
                solver.calculateAxialForce(8), 0);

        check("Moment at 3 m",
                solver.calculateBendingMoment(3), 21000 * Math.sqrt(3));
    }

    /** Tests moment load. */
    private static void testMomentLoad() {
        System.out.println("\nTEST 4: Applied moment");

        Beam beam = new Beam(8);
        beam.addLoad(new MomentLoad(24000, 3));

        BeamSolver solver = new BeamSolver(beam);

        check("Ax", solver.calculateReactionAx(), 0);
        check("Ay", solver.calculateReactionAy(), 3000);
        check("By", solver.calculateReactionBy(), -3000);

        check("Shear at 2 m",
                solver.calculateShearForce(2), 3000);
        check("Shear at 5 m",
                solver.calculateShearForce(5), 3000);

        check("Moment at 2 m",
                solver.calculateBendingMoment(2), 6000);
        check("Moment at 3 m",
                solver.calculateBendingMoment(3), -15000);
        check("Moment at 5 m",
                solver.calculateBendingMoment(5), -9000);
        check("Moment at 8 m",
                solver.calculateBendingMoment(8), 0);
        System.out.println("Equilibrium satisfied: "
                + solver.checkEquilibrium());

        System.out.println("Support uplift detected: "
                + solver.hasSupportUplift());
    }

    /** Tests distributed load. */
    private static void testDistributedLoad() {
        System.out.println("\nTEST 5: Distributed load");

        Beam beam = new Beam(10);
        beam.addLoad(new DistributedLoad(5000, 2, 8, 270));

        BeamSolver solver = new BeamSolver(beam);

        check("Ax", solver.calculateReactionAx(), 0);
        check("Ay", solver.calculateReactionAy(), 15000);
        check("By", solver.calculateReactionBy(), 15000);

        check("Shear at 1 m",
                solver.calculateShearForce(1), 15000);
        check("Shear at 2 m",
                solver.calculateShearForce(2), 15000);
        check("Shear at 5 m",
                solver.calculateShearForce(5), 0);
        check("Shear at 8 m",
                solver.calculateShearForce(8), -15000);
        check("Shear at 9 m",
                solver.calculateShearForce(9), -15000);

        check("Moment at 2 m",
                solver.calculateBendingMoment(2), 30000);
        check("Moment at 5 m",
                solver.calculateBendingMoment(5), 52500);
        check("Moment at 8 m",
                solver.calculateBendingMoment(8), 30000);
        check("Moment at 10 m",
                solver.calculateBendingMoment(10), 0);
    }

    /** Tests combined loads. */
    private static void testCombinedLoads() {
        System.out.println("\nTEST 6: Combined loading");

        Beam beam = new Beam(10);

        beam.addLoad(new PointLoad(20000, 3, 270));
        beam.addLoad(new MomentLoad(15000, 6));
        beam.addLoad(new DistributedLoad(5000, 2, 8, 270));

        BeamSolver solver = new BeamSolver(beam);

        check("Ax", solver.calculateReactionAx(), 0);
        check("Ay", solver.calculateReactionAy(), 30500);
        check("By", solver.calculateReactionBy(), 19500);

        check("Total Fy", beam.getTotalForceY(), -50000);
        check("Total moment about A",
                beam.getTotalMomentAboutA(), -195000);

        check("Shear at 3 m",
                solver.calculateShearForce(3), 5500);
        check("Shear at 4.1 m",
                solver.calculateShearForce(4.1), 0);
        check("Shear at 6 m",
                solver.calculateShearForce(6), -9500);

        check("Moment at 3 m",
                solver.calculateBendingMoment(3), 89000);
        check("Moment at 4.1 m",
                solver.calculateBendingMoment(4.1), 92025);
        check("Moment at 5 m",
                solver.calculateBendingMoment(5), 90000);
        check("Moment at 6 m",
                solver.calculateBendingMoment(6), 68000);
        check("Moment at 10 m",
                solver.calculateBendingMoment(10), 0);

        System.out.println("Zero-shear positions: "
                + solver.getZeroShearPositions());

    }

    /** Tests endpoint loads. */
    private static void testEndpointLoads() {
        System.out.println("\nTEST 7: Endpoint loads");

        Beam beam = new Beam(10);

        beam.addLoad(new PointLoad(10000, 0, 270));
        beam.addLoad(new PointLoad(20000, 10, 270));

        BeamSolver solver = new BeamSolver(beam);

        check("Ay", solver.calculateReactionAy(), 10000);
        check("By", solver.calculateReactionBy(), 20000);
        check("Shear at 0 m",
                solver.calculateShearForce(0), 0);
        check("Shear at 5 m",
                solver.calculateShearForce(5), 0);
        check("Shear at 10 m",
                solver.calculateShearForce(10), 0);
        check("Moment at 5 m",
                solver.calculateBendingMoment(5), 0);

        Beam distributedBeam = new Beam(10);

        distributedBeam.addLoad(
                new DistributedLoad(2000, 0, 10, 270));

        BeamSolver distributedSolver =
                new BeamSolver(distributedBeam);

        check("Full-length UDL: Ay",
                distributedSolver.calculateReactionAy(), 10000);
        check("Full-length UDL: By",
                distributedSolver.calculateReactionBy(), 10000);
        check("Full-length UDL: shear at 10 m",
                distributedSolver.calculateShearForce(10), -10000);
        check("Full-length UDL: moment at 5 m",
                distributedSolver.calculateBendingMoment(5), 25000);
        check("Full-length UDL: moment at 10 m",
                distributedSolver.calculateBendingMoment(10), 0);

        Beam momentBeam = new Beam(10);
        momentBeam.addLoad(new MomentLoad(20000, 10));

        BeamSolver momentSolver = new BeamSolver(momentBeam);

        check("Endpoint moment: Ay",
                momentSolver.calculateReactionAy(), 2000);
        check("Endpoint moment: By",
                momentSolver.calculateReactionBy(), -2000);
        check("Endpoint moment: internal moment at 10 m",
                momentSolver.calculateBendingMoment(10), 20000);
    }

    /** Tests invalid inputs. */
    private static void testInvalidInputs() {
        System.out.println("\nTEST 8: Invalid inputs");

        Beam beam = new Beam(10);
        BeamSolver solver = new BeamSolver(beam);

        checkException("Negative beam length",
                () -> new Beam(-5));

        checkException("Zero beam length",
                () -> new Beam(0));

        checkException("NaN beam length",
                () -> new Beam(Double.NaN));

        checkException("Null beam",
                () -> new BeamSolver(null));

        checkException("Null load",
                () -> beam.addLoad(null));

        checkException("Negative point load magnitude",
                () -> new PointLoad(-100, 3, 270));

        checkException("Point load outside beam",
                () -> beam.addLoad(new PointLoad(100, 11, 270)));

        checkException("Negative moment position",
                () -> new MomentLoad(100, -1));

        checkException("Infinite applied moment",
                () -> new MomentLoad(Double.POSITIVE_INFINITY, 3));

        checkException("Negative distributed intensity",
                () -> new DistributedLoad(-100, 2, 5, 270));

        checkException("Reversed distributed load",
                () -> new DistributedLoad(100, 8, 2, 270));

        checkException("Zero-length distributed load",
                () -> new DistributedLoad(100, 5, 5, 270));

        checkException("Distributed load outside beam",
                () -> beam.addLoad(
                new DistributedLoad(100, 5, 11, 270)));

        checkException("Negative cut position",
                () -> solver.calculateAxialForce(-1));

        checkException("Cut beyond beam",
                () -> solver.calculateShearForce(11));

        checkException("NaN cut position",
                () -> solver.calculateBendingMoment(Double.NaN));
    }
    /** Tests section limits. */
    private static void testSectionLimits() {
        System.out.println("\nTEST 9: Section limits");

        Beam beam = new Beam(10);

        beam.addLoad(new PointLoad(20000, 3, 270));
        beam.addLoad(new MomentLoad(15000, 6));
        beam.addLoad(new DistributedLoad(5000, 2, 8, 270));

        BeamSolver solver = new BeamSolver(beam);

        check("Shear immediately before 3 m",
                solver.calculateShearForce(3, false), 25500);

        check("Shear immediately after 3 m",
                solver.calculateShearForce(3, true), 5500);

        check("Moment immediately before 3 m",
                solver.calculateBendingMoment(3, false), 89000);

        check("Moment immediately after 3 m",
                solver.calculateBendingMoment(3, true), 89000);

        check("Moment immediately before 6 m",
                solver.calculateBendingMoment(6, false), 83000);

        check("Moment immediately after 6 m",
                solver.calculateBendingMoment(6, true), 68000);

        check("Shear immediately before 6 m",
                solver.calculateShearForce(6, false), -9500);

        check("Shear immediately after 6 m",
                solver.calculateShearForce(6, true), -9500);

        Beam angledBeam = new Beam(10);
        angledBeam.addLoad(new PointLoad(20000, 3, 240));

        BeamSolver angledSolver = new BeamSolver(angledBeam);

        check("Axial immediately before 3 m",
                angledSolver.calculateAxialForce(3, false), -10000);

        check("Axial immediately after 3 m",
                angledSolver.calculateAxialForce(3, true), 0);

        Beam endpointBeam = new Beam(10);
        endpointBeam.addLoad(new PointLoad(10000, 0, 270));
        endpointBeam.addLoad(new PointLoad(20000, 10, 270));

        BeamSolver endpointSolver = new BeamSolver(endpointBeam);

        check("Left endpoint with false",
                endpointSolver.calculateShearForce(0, false), 0);

        check("Right endpoint with true",
                endpointSolver.calculateShearForce(10, true), 0);
    }
    /** Tests critical positions. */
    private static void testCriticalPositions() {
        System.out.println("\nTEST 10: Critical positions");

        Beam beam = new Beam(10);
        BeamSolver solver = new BeamSolver(beam);

        checkPositions("Empty beam",
                solver.getCriticalPositions(), 0.0, 10.0);

        beam.addLoad(new PointLoad(20000, 3, 270));
        beam.addLoad(new MomentLoad(15000, 6));
        beam.addLoad(new DistributedLoad(5000, 2, 8, 270));

        checkPositions("Combined loading",
                solver.getCriticalPositions(),
                0.0, 2.0, 3.0, 6.0, 8.0, 10.0);

        beam.addLoad(new PointLoad(10000, 3, 90));

        checkPositions("Duplicate load position",
                solver.getCriticalPositions(),
                0.0, 2.0, 3.0, 6.0, 8.0, 10.0);

        beam.addLoad(new DistributedLoad(2000, 4, 7, 270));

        checkPositions("Overlapping distributed loads",
                solver.getCriticalPositions(),
                0.0, 2.0, 3.0, 4.0, 6.0, 7.0, 8.0, 10.0);

        beam.addLoad(new PointLoad(10000, 0, 270));
        beam.addLoad(new PointLoad(10000, 10, 270));

        checkPositions("Endpoint loads",
                solver.getCriticalPositions(),
                0.0, 2.0, 3.0, 4.0, 6.0, 7.0, 8.0, 10.0);

        beam.addLoad(new PointLoad(10000, -0.0, 270));

        checkPositions("Negative zero position",
                solver.getCriticalPositions(),
                0.0, 2.0, 3.0, 4.0, 6.0, 7.0, 8.0, 10.0);
    }
    /** Tests zero shear positions. */
    private static void testZeroShearPositions() {
        System.out.println("\nTEST 11: Zero-shear positions");

        Beam emptyBeam = new Beam(10);
        BeamSolver emptySolver = new BeamSolver(emptyBeam);

        checkPositions("Empty beam",
                emptySolver.getZeroShearPositions());

        Beam pointBeam = new Beam(10);
        pointBeam.addLoad(new PointLoad(20000, 4, 270));
        BeamSolver pointSolver = new BeamSolver(pointBeam);

        checkPositions("Point load discontinuity",
                pointSolver.getZeroShearPositions());

        Beam momentBeam = new Beam(8);
        momentBeam.addLoad(new MomentLoad(24000, 3));
        BeamSolver momentSolver = new BeamSolver(momentBeam);

        checkPositions("Applied moment",
                momentSolver.getZeroShearPositions());

        Beam distributedBeam = new Beam(10);
        distributedBeam.addLoad(
                new DistributedLoad(5000, 2, 8, 270));
        BeamSolver distributedSolver =
                new BeamSolver(distributedBeam);

        checkPositions("Partial distributed load",
                distributedSolver.getZeroShearPositions(), 5.0);

        Beam fullBeam = new Beam(10);
        fullBeam.addLoad(new DistributedLoad(2000, 0, 10, 270));
        BeamSolver fullSolver = new BeamSolver(fullBeam);

        checkPositions("Full-length distributed load",
                fullSolver.getZeroShearPositions(), 5.0);

        Beam combinedBeam = new Beam(10);
        combinedBeam.addLoad(new PointLoad(20000, 3, 270));
        combinedBeam.addLoad(new MomentLoad(15000, 6));
        combinedBeam.addLoad(
                new DistributedLoad(5000, 2, 8, 270));
        BeamSolver combinedSolver = new BeamSolver(combinedBeam);

        checkPositions("Combined loading",
                combinedSolver.getZeroShearPositions(), 4.1);
    }
    /** Tests maximum internal forces. */
    private static void testMaximumInternalForces() {
        System.out.println("\nTEST 12: Maximum internal forces");

        Beam emptyBeam = new Beam(10);
        BeamSolver emptySolver = new BeamSolver(emptyBeam);

        check("Empty beam max axial",
                emptySolver.calculateMaxAxialForce(), 0);
        check("Empty beam max shear",
                emptySolver.calculateMaxShearForce(), 0);
        check("Empty beam max bending",
                emptySolver.calculateMaxBendingMoment(), 0);

        Beam pointBeam = new Beam(10);
        pointBeam.addLoad(new PointLoad(20000, 4, 270));
        BeamSolver pointSolver = new BeamSolver(pointBeam);

        check("Point load max axial",
                pointSolver.calculateMaxAxialForce(), 0);
        check("Point load max shear",
                pointSolver.calculateMaxShearForce(), 12000);
        check("Point load max bending",
                pointSolver.calculateMaxBendingMoment(), 48000);

        Beam angledBeam = new Beam(10);
        angledBeam.addLoad(new PointLoad(20000, 3, 240));
        BeamSolver angledSolver = new BeamSolver(angledBeam);

        check("Angled load max axial",
                angledSolver.calculateMaxAxialForce(), 10000);
        check("Angled load max shear",
                angledSolver.calculateMaxShearForce(),
                7000 * Math.sqrt(3));
        check("Angled load max bending",
                angledSolver.calculateMaxBendingMoment(),
                21000 * Math.sqrt(3));

        Beam momentBeam = new Beam(8);
        momentBeam.addLoad(new MomentLoad(24000, 3));
        BeamSolver momentSolver = new BeamSolver(momentBeam);

        check("Applied moment max axial",
                momentSolver.calculateMaxAxialForce(), 0);
        check("Applied moment max shear",
                momentSolver.calculateMaxShearForce(), 3000);
        check("Applied moment max bending",
                momentSolver.calculateMaxBendingMoment(), 15000);

        Beam distributedBeam = new Beam(10);
        distributedBeam.addLoad(
                new DistributedLoad(5000, 2, 8, 270));
        BeamSolver distributedSolver =
                new BeamSolver(distributedBeam);

        check("Distributed load max axial",
                distributedSolver.calculateMaxAxialForce(), 0);
        check("Distributed load max shear",
                distributedSolver.calculateMaxShearForce(), 15000);
        check("Distributed load max bending",
                distributedSolver.calculateMaxBendingMoment(), 52500);

        Beam combinedBeam = new Beam(10);
        combinedBeam.addLoad(new PointLoad(20000, 3, 270));
        combinedBeam.addLoad(new MomentLoad(15000, 6));
        combinedBeam.addLoad(
                new DistributedLoad(5000, 2, 8, 270));
        BeamSolver combinedSolver = new BeamSolver(combinedBeam);

        check("Combined load max axial",
                combinedSolver.calculateMaxAxialForce(), 0);
        check("Combined load max shear",
                combinedSolver.calculateMaxShearForce(), 30500);
        check("Combined load max bending",
                combinedSolver.calculateMaxBendingMoment(), 92025);
    }
    /** Tests advanced loading. */
    private static void testAdvancedLoading() {
        System.out.println("\nTEST 13: Advanced loading");

        // Overlapping distributed loads.
        Beam overlapBeam = new Beam(10);
        overlapBeam.addLoad(
                new DistributedLoad(2000, 0, 6, 270));
        overlapBeam.addLoad(
                new DistributedLoad(2000, 4, 10, 270));

        BeamSolver overlapSolver = new BeamSolver(overlapBeam);

        check("Overlapping loads Ay",
                overlapSolver.calculateReactionAy(), 12000);
        check("Overlapping loads By",
                overlapSolver.calculateReactionBy(), 12000);
        checkPositions("Overlapping loads critical positions",
                overlapSolver.getCriticalPositions(),
                0.0, 4.0, 6.0, 10.0);
        checkPositions("Overlapping loads zero shear",
                overlapSolver.getZeroShearPositions(), 5.0);
        check("Overlapping loads max axial",
                overlapSolver.calculateMaxAxialForce(), 0);
        check("Overlapping loads max shear",
                overlapSolver.calculateMaxShearForce(), 12000);
        check("Overlapping loads max bending",
                overlapSolver.calculateMaxBendingMoment(), 34000);

        // Multiple zero-shear positions.
        Beam multipleBeam = new Beam(10);
        multipleBeam.addLoad(
                new DistributedLoad(2000, 0, 10, 270));
        multipleBeam.addLoad(new PointLoad(10000, 5, 90));

        BeamSolver multipleSolver = new BeamSolver(multipleBeam);

        checkPositions("Multiple zero-shear positions",
                multipleSolver.getZeroShearPositions(), 2.5, 7.5);
        check("Multiple roots max shear",
                multipleSolver.calculateMaxShearForce(), 5000);
        check("Multiple roots max bending",
                multipleSolver.calculateMaxBendingMoment(), 6250);

        // Negative bending moment.
        Beam upwardBeam = new Beam(10);
        upwardBeam.addLoad(
                new DistributedLoad(2000, 0, 10, 90));

        BeamSolver upwardSolver = new BeamSolver(upwardBeam);

        check("Upward loading Ay",
                upwardSolver.calculateReactionAy(), -10000);
        check("Upward loading By",
                upwardSolver.calculateReactionBy(), -10000);
        check("Negative bending at midpoint",
                upwardSolver.calculateBendingMoment(5), -25000);
        checkPositions("Upward loading zero shear",
                upwardSolver.getZeroShearPositions(), 5.0);
        check("Upward loading max shear",
                upwardSolver.calculateMaxShearForce(), 10000);
        check("Upward loading max bending magnitude",
                upwardSolver.calculateMaxBendingMoment(), 25000);

        // Horizontal distributed load.
        Beam horizontalBeam = new Beam(10);
        horizontalBeam.addLoad(
                new DistributedLoad(3000, 2, 8, 180));

        BeamSolver horizontalSolver =
                new BeamSolver(horizontalBeam);

        check("Horizontal loading Ax",
                horizontalSolver.calculateReactionAx(), 18000);
        check("Horizontal loading axial at 5 m",
                horizontalSolver.calculateAxialForce(5), -9000);
        check("Horizontal loading max axial",
                horizontalSolver.calculateMaxAxialForce(), 18000);
        check("Horizontal loading max shear",
                horizontalSolver.calculateMaxShearForce(), 0);
        check("Horizontal loading max bending",
                horizontalSolver.calculateMaxBendingMoment(), 0);
    }
    /** Tests diagram point. */
    private static void testDiagramPoint() {
        System.out.println("\nTEST 14: DiagramPoint validation");

        DiagramPoint point = new DiagramPoint(4.1, 92025);

        check("DiagramPoint position", point.getPosition(), 4.1);
        check("DiagramPoint value", point.getValue(), 92025);

        DiagramPoint negative = new DiagramPoint(3, -10000);

        check("Negative diagram value",
                negative.getValue(), -10000);

        DiagramPoint zero = new DiagramPoint(0, 0);

        check("Zero position", zero.getPosition(), 0);
        check("Zero value", zero.getValue(), 0);

        checkException("Negative diagram position",
                () -> new DiagramPoint(-1, 100));

        checkException("NaN diagram position",
                () -> new DiagramPoint(Double.NaN, 100));

        checkException("Infinite diagram position",
                () -> new DiagramPoint(
                Double.POSITIVE_INFINITY, 100));

        checkException("NaN diagram value",
                () -> new DiagramPoint(5, Double.NaN));

        checkException("Positive infinite diagram value",
                () -> new DiagramPoint(
                5, Double.POSITIVE_INFINITY));

        checkException("Negative infinite diagram value",
                () -> new DiagramPoint(
                5, Double.NEGATIVE_INFINITY));
    }
    /** Tests equilibrium and uplift. */
    private static void testEquilibriumAndUplift() {
        System.out.println("\nTEST 15: Equilibrium and uplift");

        Beam empty = new Beam(10);
        BeamSolver emptySolver = new BeamSolver(empty);

        check("Empty beam equilibrium",
                emptySolver.checkEquilibrium(), true);

        check("Empty beam uplift",
                emptySolver.hasSupportUplift(), false);

        Beam downward = new Beam(10);
        downward.addLoad(new PointLoad(20000, 4, 270));

        BeamSolver downwardSolver = new BeamSolver(downward);

        check("Downward load equilibrium",
                downwardSolver.checkEquilibrium(), true);

        check("Downward load uplift",
                downwardSolver.hasSupportUplift(), false);

        Beam moment = new Beam(8);
        moment.addLoad(new MomentLoad(24000, 3));

        BeamSolver momentSolver = new BeamSolver(moment);

        check("Counterclockwise moment equilibrium",
                momentSolver.checkEquilibrium(), true);

        check("Counterclockwise moment uplift",
                momentSolver.hasSupportUplift(), true);

        Beam clockwise = new Beam(8);
        clockwise.addLoad(new MomentLoad(-24000, 3));

        BeamSolver clockwiseSolver = new BeamSolver(clockwise);

        check("Clockwise moment equilibrium",
                clockwiseSolver.checkEquilibrium(), true);

        check("Clockwise moment roller uplift",
                clockwiseSolver.hasSupportUplift(), false);

        Beam upward = new Beam(10);
        upward.addLoad(new PointLoad(20000, 5, 90));

        BeamSolver upwardSolver = new BeamSolver(upward);

        check("Upward load equilibrium",
                upwardSolver.checkEquilibrium(), true);

        check("Upward load uplift",
                upwardSolver.hasSupportUplift(), true);

        Beam combined = new Beam(10);

        combined.addLoad(new PointLoad(20000, 3, 270));
        combined.addLoad(new MomentLoad(15000, 6));
        combined.addLoad(new DistributedLoad(5000, 2, 8, 270));

        BeamSolver combinedSolver = new BeamSolver(combined);

        check("Combined loading equilibrium",
                combinedSolver.checkEquilibrium(), true);

        check("Combined loading uplift",
                combinedSolver.hasSupportUplift(), false);
    }
    /** Tests axial diagrams. */
    private static void testAxialDiagrams() {
        System.out.println("\nTEST 16: Axial diagrams");

        Beam empty = new Beam(10);
        BeamSolver emptySolver = new BeamSolver(empty);

        ArrayList<DiagramPoint> points =
                emptySolver.generateAxialDiagram();

        check("Empty axial point count", points.size(), 2);

        checkDiagramPoint("Empty axial start", points, 0, 0, 0);
        checkDiagramPoint("Empty axial end", points, 1, 10, 0);

        checkDiagramStructure("Empty axial", points, 10);

        // Angled concentrated load.
        Beam angled = new Beam(10);
        angled.addLoad(new PointLoad(20000, 3, 240));

        BeamSolver angledSolver = new BeamSolver(angled);
        points = angledSolver.generateAxialDiagram();

        check("Angled axial point count", points.size(), 4);

        checkDiagramPoint("Angled axial start",
                points, 0, 0, -10000);

        checkDiagramPoint("Angled axial left",
                points, 1, 3, -10000);

        checkDiagramPoint("Angled axial right",
                points, 2, 3, 0);

        checkDiagramPoint("Angled axial end",
                points, 3, 10, 0);

        checkDiagramStructure("Angled axial", points, 10);

        // Horizontal distributed load.
        Beam distributed = new Beam(10);
        distributed.addLoad(
                new DistributedLoad(3000, 2, 8, 180));

        BeamSolver distributedSolver = new BeamSolver(distributed);
        points = distributedSolver.generateAxialDiagram();

        check("Distributed axial point count", points.size(), 4);

        checkDiagramPoint("Distributed axial start",
                points, 0, 0, -18000);

        checkDiagramPoint("Distributed axial load start",
                points, 1, 2, -18000);

        checkDiagramPoint("Distributed axial load end",
                points, 2, 8, 0);

        checkDiagramPoint("Distributed axial beam end",
                points, 3, 10, 0);

        checkDiagramStructure("Distributed axial", points, 10);

        // Multiple concentrated loads.
        Beam multiple = new Beam(10);

        multiple.addLoad(new PointLoad(10000, 3, 180));
        multiple.addLoad(new PointLoad(5000, 7, 180));

        BeamSolver multipleSolver = new BeamSolver(multiple);
        points = multipleSolver.generateAxialDiagram();

        check("Multiple axial point count", points.size(), 6);

        checkDiagramPoint("Multiple axial start",
                points, 0, 0, -15000);

        checkDiagramPoint("First axial jump left",
                points, 1, 3, -15000);

        checkDiagramPoint("First axial jump right",
                points, 2, 3, -5000);

        checkDiagramPoint("Second axial jump left",
                points, 3, 7, -5000);

        checkDiagramPoint("Second axial jump right",
                points, 4, 7, 0);

        checkDiagramPoint("Multiple axial end",
                points, 5, 10, 0);

        checkDiagramStructure("Multiple axial", points, 10);
    }
    /** Tests shear diagrams. */
    private static void testShearDiagrams() {
        System.out.println("\nTEST 17: Shear diagrams");

        Beam empty = new Beam(10);
        BeamSolver emptySolver = new BeamSolver(empty);

        ArrayList<DiagramPoint> points =
                emptySolver.generateShearDiagram();

        check("Empty shear point count", points.size(), 2);

        checkDiagramPoint("Empty shear start", points, 0, 0, 0);
        checkDiagramPoint("Empty shear end", points, 1, 10, 0);

        checkDiagramStructure("Empty shear", points, 10);

        // Concentrated vertical load.
        Beam point = new Beam(10);
        point.addLoad(new PointLoad(20000, 4, 270));

        BeamSolver pointSolver = new BeamSolver(point);
        points = pointSolver.generateShearDiagram();

        check("Point load shear count", points.size(), 4);

        checkDiagramPoint("Point shear start",
                points, 0, 0, 12000);

        checkDiagramPoint("Point shear left",
                points, 1, 4, 12000);

        checkDiagramPoint("Point shear right",
                points, 2, 4, -8000);

        checkDiagramPoint("Point shear end",
                points, 3, 10, -8000);

        checkDiagramStructure("Point load shear", points, 10);

        // Uniform distributed load.
        Beam distributed = new Beam(10);

        distributed.addLoad(
                new DistributedLoad(5000, 2, 8, 270));

        BeamSolver distributedSolver = new BeamSolver(distributed);
        points = distributedSolver.generateShearDiagram();

        check("Distributed shear count", points.size(), 4);

        checkDiagramPoint("Distributed shear start",
                points, 0, 0, 15000);

        checkDiagramPoint("Distributed shear load start",
                points, 1, 2, 15000);

        checkDiagramPoint("Distributed shear load end",
                points, 2, 8, -15000);

        checkDiagramPoint("Distributed shear beam end",
                points, 3, 10, -15000);

        checkDiagramStructure("Distributed shear", points, 10);

        // Applied moment should not produce a shear jump.
        Beam moment = new Beam(8);
        moment.addLoad(new MomentLoad(24000, 3));

        BeamSolver momentSolver = new BeamSolver(moment);
        points = momentSolver.generateShearDiagram();

        check("Moment load shear count", points.size(), 3);

        checkDiagramPoint("Moment shear start",
                points, 0, 0, 3000);

        checkDiagramPoint("Moment shear at applied couple",
                points, 1, 3, 3000);

        checkDiagramPoint("Moment shear end",
                points, 2, 8, 3000);

        checkDiagramStructure("Moment load shear", points, 8);
    }
    /** Tests bending moment diagrams. */
    private static void testBendingMomentDiagrams() {
        System.out.println("\nTEST 18: Bending moment diagrams");

        // Empty beam.
        Beam empty = new Beam(10);
        BeamSolver emptySolver = new BeamSolver(empty);

        ArrayList<DiagramPoint> points =
                emptySolver.generateBendingMomentDiagram();

        check("Empty bending point count", points.size(), 21);

        boolean allZero = true;

        for (DiagramPoint point : points) {
            if (Math.abs(point.getValue()) >= TOLERANCE) {
                allZero = false;
            }
        }

        check("Empty bending values all zero", allZero, true);

        checkDiagramStructure("Empty bending", points, 10);

        // Vertical concentrated load.
        Beam point = new Beam(10);
        point.addLoad(new PointLoad(20000, 4, 270));

        BeamSolver pointSolver = new BeamSolver(point);
        points = pointSolver.generateBendingMomentDiagram();

        check("Point load bending count", points.size(), 41);

        check("Point load maximum included",
                containsDiagramPoint(points, 4, 48000), true);

        check("Point load moment at 2 m",
                containsDiagramPoint(points, 2, 24000), true);

        check("Point load moment at 7 m",
                containsDiagramPoint(points, 7, 24000), true);

        checkDiagramStructure("Point load bending", points, 10);

        // Full-length distributed load.
        Beam distributed = new Beam(10);

        distributed.addLoad(
                new DistributedLoad(2000, 0, 10, 270));

        BeamSolver distributedSolver = new BeamSolver(distributed);
        points = distributedSolver.generateBendingMomentDiagram();

        check("Distributed bending count", points.size(), 21);

        check("Distributed maximum included",
                containsDiagramPoint(points, 5, 25000), true);

        check("Distributed moment at 2.5 m",
                containsDiagramPoint(points, 2.5, 18750), true);

        check("Distributed moment at 7.5 m",
                containsDiagramPoint(points, 7.5, 18750), true);

        checkDiagramStructure("Distributed bending", points, 10);

        // Concentrated applied moment.
        Beam moment = new Beam(8);
        moment.addLoad(new MomentLoad(24000, 3));

        BeamSolver momentSolver = new BeamSolver(moment);
        points = momentSolver.generateBendingMomentDiagram();

        check("Applied moment bending count", points.size(), 42);

        check("Applied moment left limit",
                containsDiagramPoint(points, 3, 9000), true);

        check("Applied moment right limit",
                containsDiagramPoint(points, 3, -15000), true);

        checkDiagramPoint("Moment jump left",
                points, 20, 3, 9000);

        checkDiagramPoint("Moment jump right",
                points, 21, 3, -15000);

        checkDiagramStructure("Applied moment bending", points, 8);
    }
    /** Tests combined diagrams. */
    private static void testCombinedDiagrams() {
        System.out.println("\nTEST 19: Combined loading diagrams");

        Beam beam = new Beam(10);

        beam.addLoad(new PointLoad(20000, 3, 270));
        beam.addLoad(new MomentLoad(15000, 6));
        beam.addLoad(new DistributedLoad(5000, 2, 8, 270));

        BeamSolver solver = new BeamSolver(beam);

        ArrayList<DiagramPoint> axial =
                solver.generateAxialDiagram();

        ArrayList<DiagramPoint> shear =
                solver.generateShearDiagram();

        ArrayList<DiagramPoint> bending =
                solver.generateBendingMomentDiagram();

        checkDiagramStructure("Combined axial", axial, 10);
        checkDiagramStructure("Combined shear", shear, 10);
        checkDiagramStructure("Combined bending", bending, 10);

        // Axial force should be approximately zero throughout.
        boolean axialZero = true;

        for (DiagramPoint point : axial) {
            if (Math.abs(point.getValue()) >= TOLERANCE) {
                axialZero = false;
            }
        }

        check("Combined axial approximately zero",
                axialZero, true);

        // Verify the complete shear diagram.
        check("Combined shear count", shear.size(), 7);

        checkDiagramPoint("Combined shear start",
                shear, 0, 0, 30500);

        checkDiagramPoint("Combined shear at 2 m",
                shear, 1, 2, 30500);

        checkDiagramPoint("Combined shear at 3 m left",
                shear, 2, 3, 25500);

        checkDiagramPoint("Combined shear at 3 m right",
                shear, 3, 3, 5500);

        checkDiagramPoint("Combined shear at 6 m",
                shear, 4, 6, -9500);

        checkDiagramPoint("Combined shear at 8 m",
                shear, 5, 8, -19500);

        checkDiagramPoint("Combined shear end",
                shear, 6, 10, -19500);

        // Verify critical bending moment coordinates.
        check("Combined bending at 0 m",
                containsDiagramPoint(bending, 0, 0), true);

        check("Combined bending at 2 m",
                containsDiagramPoint(bending, 2, 61000), true);

        check("Combined bending at 3 m",
                containsDiagramPoint(bending, 3, 89000), true);

        check("Combined analytical maximum included",
                containsDiagramPoint(bending, 4.1, 92025), true);

        check("Combined bending at 6 m left",
                containsDiagramPoint(bending, 6, 83000), true);

        check("Combined bending at 6 m right",
                containsDiagramPoint(bending, 6, 68000), true);

        check("Combined bending at 8 m",
                containsDiagramPoint(bending, 8, 39000), true);

        check("Combined bending at 10 m",
                containsDiagramPoint(bending, 10, 0), true);

        // Verify diagram maxima against analytical maxima.
        double maxAxial = 0;
        double maxShear = 0;
        double maxBending = 0;

        for (DiagramPoint point : axial) {
            maxAxial = Math.max(maxAxial,
                    Math.abs(point.getValue()));
        }

        for (DiagramPoint point : shear) {
            maxShear = Math.max(maxShear,
                    Math.abs(point.getValue()));
        }

        for (DiagramPoint point : bending) {
            maxBending = Math.max(maxBending,
                    Math.abs(point.getValue()));
        }

        check("Axial diagram matches analytical maximum",
                maxAxial, solver.calculateMaxAxialForce());

        check("Shear diagram matches analytical maximum",
                maxShear, solver.calculateMaxShearForce());

        check("Bending diagram matches analytical maximum",
                maxBending, solver.calculateMaxBendingMoment());

        check("Combined bending absolute maximum",
                maxBending, 92025);
    }
    /** Tests diagram edge cases. */
    private static void testDiagramEdgeCases() {
        System.out.println("\nTEST 20: Diagram edge cases");

        // Loads directly at supports.
        Beam endpoint = new Beam(10);

        endpoint.addLoad(new PointLoad(10000, 0, 270));
        endpoint.addLoad(new PointLoad(20000, 10, 270));

        BeamSolver endpointSolver = new BeamSolver(endpoint);

        ArrayList<DiagramPoint> shear =
                endpointSolver.generateShearDiagram();

        check("Endpoint shear count", shear.size(), 2);

        checkDiagramPoint("Endpoint shear start",
                shear, 0, 0, 0);

        checkDiagramPoint("Endpoint shear end",
                shear, 1, 10, 0);

        checkDiagramStructure("Endpoint shear", shear, 10);

        // Multiple point loads at exactly the same position.
        Beam samePosition = new Beam(10);

        samePosition.addLoad(new PointLoad(10000, 5, 270));
        samePosition.addLoad(new PointLoad(20000, 5, 270));

        BeamSolver sameSolver = new BeamSolver(samePosition);
        shear = sameSolver.generateShearDiagram();

        check("Coincident loads shear count", shear.size(), 4);

        checkDiagramPoint("Coincident loads left",
                shear, 1, 5, 15000);

        checkDiagramPoint("Coincident loads right",
                shear, 2, 5, -15000);

        checkDiagramStructure("Coincident loads shear", shear, 10);

        // Equal and opposite concentrated loads.
        Beam cancelling = new Beam(10);

        cancelling.addLoad(new PointLoad(10000, 5, 270));
        cancelling.addLoad(new PointLoad(10000, 5, 90));

        BeamSolver cancellingSolver = new BeamSolver(cancelling);
        shear = cancellingSolver.generateShearDiagram();

        check("Cancelling loads shear count", shear.size(), 3);

        checkDiagramPoint("Cancelling loads at 5 m",
                shear, 1, 5, 0);

        checkDiagramStructure("Cancelling loads shear", shear, 10);

        // Upward distributed load.
        Beam upward = new Beam(10);

        upward.addLoad(new DistributedLoad(2000, 0, 10, 90));

        BeamSolver upwardSolver = new BeamSolver(upward);

        ArrayList<DiagramPoint> bending =
                upwardSolver.generateBendingMomentDiagram();

        check("Negative bending extremum included",
                containsDiagramPoint(bending, 5, -25000), true);

        checkDiagramStructure("Upward load bending", bending, 10);

        // Clockwise applied moment.
        Beam clockwise = new Beam(8);
        clockwise.addLoad(new MomentLoad(-24000, 3));

        BeamSolver clockwiseSolver = new BeamSolver(clockwise);
        bending = clockwiseSolver.generateBendingMomentDiagram();

        check("Clockwise moment left limit",
                containsDiagramPoint(bending, 3, -9000), true);

        check("Clockwise moment right limit",
                containsDiagramPoint(bending, 3, 15000), true);

        checkDiagramStructure("Clockwise moment bending", bending, 8);

        // Overlapping distributed loads.
        Beam overlapping = new Beam(10);

        overlapping.addLoad(
                new DistributedLoad(2000, 0, 6, 270));

        overlapping.addLoad(
                new DistributedLoad(2000, 4, 10, 270));

        BeamSolver overlappingSolver = new BeamSolver(overlapping);

        bending = overlappingSolver.generateBendingMomentDiagram();

        check("Overlapping load maximum included",
                containsDiagramPoint(bending, 5, 34000), true);

        checkDiagramStructure("Overlapping load bending", bending, 10);

        // Multiple analytical zero-shear positions.
        Beam multipleRoots = new Beam(10);

        multipleRoots.addLoad(
                new DistributedLoad(2000, 0, 10, 270));

        multipleRoots.addLoad(new PointLoad(10000, 5, 90));

        BeamSolver multipleRootsSolver =
                new BeamSolver(multipleRoots);

        bending = multipleRootsSolver.generateBendingMomentDiagram();

        check("First analytical extremum included",
                containsDiagramPoint(bending, 2.5, 6250), true);

        check("Second analytical extremum included",
                containsDiagramPoint(bending, 7.5, 6250), true);

        checkDiagramStructure("Multiple extrema bending", bending, 10);

        // Concentrated moment at the right endpoint.
        Beam endpointMoment = new Beam(10);
        endpointMoment.addLoad(new MomentLoad(20000, 10));

        BeamSolver endpointMomentSolver =
                new BeamSolver(endpointMoment);

        bending = endpointMomentSolver.generateBendingMomentDiagram();

        check("Endpoint moment inside limit",
                bending.get(bending.size() - 1).getValue(),
                20000);

        checkDiagramStructure("Endpoint moment bending", bending, 10);
    }
    private static void check(String name, boolean actual,
            boolean expected) {
        boolean correct = actual == expected;

        if (correct) {
            passed++;
        } else {
            failed++;
        }

        System.out.printf(
                "%s | %s | Expected: %b | Actual: %b%n",
                correct ? "PASS" : "FAIL",
                name, expected, actual);
    }
    private static void checkDiagramPoint(
            String name, ArrayList<DiagramPoint> points,
            int index, double expectedPosition, double expectedValue) {

        if (index < 0 || index >= points.size()) {
            check(name + " exists", false, true);
            return;
        }

        DiagramPoint point = points.get(index);

        check(name + " position",
                point.getPosition(), expectedPosition);

        check(name + " value",
                point.getValue(), expectedValue);
    }
    private static boolean containsDiagramPoint(
            ArrayList<DiagramPoint> points,
            double position, double value) {

        for (DiagramPoint point : points) {
            if (Math.abs(point.getPosition() - position) < TOLERANCE
                    && Math.abs(point.getValue() - value) < TOLERANCE) {
                return true;
            }
        }

        return false;
    }
    private static void checkDiagramStructure(
            String name, ArrayList<DiagramPoint> points,
            double beamLength) {

        check(name + " is not empty", !points.isEmpty(), true);

        if (points.isEmpty()) {
            return;
        }

        check(name + " starts at zero",
                points.get(0).getPosition(), 0);

        check(name + " ends at beam length",
                points.get(points.size() - 1).getPosition(),
                beamLength);

        boolean ordered = true;
        boolean finite = true;
        boolean withinBounds = true;
        boolean noRedundantPoints = true;

        for (int i = 0; i < points.size(); i++) {
            DiagramPoint current = points.get(i);

            if (!Double.isFinite(current.getPosition())
                    || !Double.isFinite(current.getValue())) {
                finite = false;
            }

            if (current.getPosition() < 0
                    || current.getPosition() > beamLength) {
                withinBounds = false;
            }

            if (i > 0) {
                DiagramPoint previous = points.get(i - 1);

                if (current.getPosition() < previous.getPosition()) {
                    ordered = false;
                }

                if (current.getPosition() == previous.getPosition()
                        && current.getValue() == previous.getValue()) {
                    noRedundantPoints = false;
                }
            }
        }

        check(name + " ordered positions", ordered, true);
        check(name + " finite coordinates", finite, true);
        check(name + " within bounds", withinBounds, true);
        check(name + " no redundant points",
                noRedundantPoints, true);
    }

}
