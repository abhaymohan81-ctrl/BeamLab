import java.util.ArrayList;
import java.util.Collections;

/**
 * Calculates support reactions and internal forces for a simply
 * supported beam with a pin at the left end and a roller at the right end.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class BeamSolver {
    private final Beam beam;

    /**
     * Constructs a solver for the specified beam.
     *
     * @param beam the beam to be analyzed
     * @throws IllegalArgumentException if the beam is null
     */
    public BeamSolver(Beam beam) {
        if (beam == null) {
            throw new IllegalArgumentException("Beam cannot be null.");
        }

        this.beam = beam;
    }

    /**
     * Calculates the horizontal reaction at support A.
     * Positive values indicate rightward forces.
     *
     * @return the horizontal reaction in newtons
     */
    public double calculateReactionAx() {
        return -beam.getTotalForceX();
    }

    /**
     * Calculates the vertical reaction at support B.
     * Positive values indicate upward forces.
     *
     * @return the vertical reaction in newtons
     */
    public double calculateReactionBy() {
        return -beam.getTotalMomentAboutA() / beam.getLength();
    }

    /**
     * Calculates the vertical reaction at support A.
     * Positive values indicate upward forces.
     *
     * @return the vertical reaction in newtons
     */
    public double calculateReactionAy() {
        return -beam.getTotalForceY() - calculateReactionBy();
    }

    /**
     * Calculates the internal axial force using the default section limit.
     *
     * @param position the section position in meters
     * @return the internal axial force in newtons
     * @throws IllegalArgumentException if the position is invalid
     */
    public double calculateAxialForce(double position) {
        return calculateAxialForce(position, true);
    }

    /**
     * Calculates the internal axial force at a specified section limit.
     * Positive values represent tension, and negative values
     * represent compression.
     *
     * @param position the section position in meters
     * @param includeAtCut whether to include concentrated loads
     *                     at an interior cut
     * @return the internal axial force in newtons
     * @throws IllegalArgumentException if the position is invalid
     */
    public double calculateAxialForce(double position,
            boolean includeAtCut) {
        validatePosition(position);

        double axialLoads = 0;

        for (Load load : beam.getLoads()) {
            if (isLoadIncluded(load, position, includeAtCut)) {
                axialLoads += load.getForceXBefore(position);
            }
        }

        return -calculateReactionAx() - axialLoads;
    }

    /**
     * Calculates the internal shear force using the default section limit.
     *
     * @param position the section position in meters
     * @return the internal shear force in newtons
     * @throws IllegalArgumentException if the position is invalid
     */
    public double calculateShearForce(double position) {
        return calculateShearForce(position, true);
    }

    /**
     * Calculates the internal shear force at a specified section limit.
     * Positive shear acts downward on the cut face of the left section.
     *
     * @param position the section position in meters
     * @param includeAtCut whether to include concentrated loads
     *                     at an interior cut
     * @return the internal shear force in newtons
     * @throws IllegalArgumentException if the position is invalid
     */
    public double calculateShearForce(double position,
            boolean includeAtCut) {
        validatePosition(position);

        double shearForce = 0;

        for (Load load : beam.getLoads()) {
            if (isLoadIncluded(load, position, includeAtCut)) {
                shearForce += load.getForceYBefore(position);
            }
        }

        return calculateReactionAy() + shearForce;
    }

    /**
     * Calculates the bending moment using the default section limit.
     *
     * @param position the section position in meters
     * @return the internal bending moment in newton-meters
     * @throws IllegalArgumentException if the position is invalid
     */
    public double calculateBendingMoment(double position) {
        return calculateBendingMoment(position, true);
    }

    /**
     * Calculates the bending moment at a specified section limit.
     * Positive values represent sagging moments.
     *
     * @param position the section position in meters
     * @param includeAtCut whether to include concentrated loads
     *                     at an interior cut
     * @return the internal bending moment in newton-meters
     * @throws IllegalArgumentException if the position is invalid
     */
    public double calculateBendingMoment(double position,
            boolean includeAtCut) {
        validatePosition(position);

        double externalMoment = 0;

        for (Load load : beam.getLoads()) {
            if (isLoadIncluded(load, position, includeAtCut)) {
                externalMoment += load.getMomentAboutCut(position);
            }
        }

        return calculateReactionAy() * position - externalMoment;
    }

    /**
     * Determines whether a load should be evaluated for a section.
     * Beam endpoints always use the internal section limit.
     *
     * @param load the load being evaluated
     * @param position the section position in meters
     * @param includeAtCut whether to include concentrated loads
     *                     at an interior cut
     * @return whether the load should be evaluated
     */
    private boolean isLoadIncluded(Load load, double position,
            boolean includeAtCut) {
        boolean isConcentrated =
                load.getStartPosition() == load.getEndPosition();

        if (!isConcentrated) {
            return true;
        }

        double loadPosition = load.getStartPosition();

        if (loadPosition < position) {
            return true;
        }

        if (loadPosition > position) {
            return false;
        }

        if (position == 0.0) {
            return true;
        }

        if (position == beam.getLength()) {
            return false;
        }

        return includeAtCut;
    }

    /**
     * Validates a section position along the beam.
     *
     * @param position the section position in meters
     * @throws IllegalArgumentException if the position is invalid
     */
    private void validatePosition(double position) {
        if (!Double.isFinite(position)
                || position < 0
                || position > beam.getLength()) {
            throw new IllegalArgumentException(
                    "Position must be within the beam length.");
        }
    }

    /**
     * Returns the sorted, unique positions of the beam endpoints
     * and the starting and ending positions of all loads.
     *
     * @return the list of critical positions in meters
     */
    public ArrayList<Double> getCriticalPositions() {
        ArrayList<Double> criticalPositions = new ArrayList<>();

        criticalPositions.add(0.0);
        criticalPositions.add(beam.getLength());

        for (Load load : beam.getLoads()) {
            double start = load.getStartPosition();
            double end = load.getEndPosition();

            start = start == 0.0 ? 0.0 : start;
            end = end == 0.0 ? 0.0 : end;

            if (!criticalPositions.contains(start)) {
                criticalPositions.add(start);
            }

            if (!criticalPositions.contains(end)) {
                criticalPositions.add(end);
            }
        }

        Collections.sort(criticalPositions);

        return criticalPositions;
    }
    /**
     * Calculates the isolated zero-shear positions strictly between
     * consecutive critical positions along the beam.
     * Intervals with constant zero shear are excluded.
     *
     * @return the list of interior zero-shear positions in meters
     */
    public ArrayList<Double> getZeroShearPositions() {
        ArrayList<Double> zeroShearPositions = new ArrayList<>();
        ArrayList<Double> criticalPositions = getCriticalPositions();

        for (int i = 0; i < criticalPositions.size() - 1; i++) {
            double x1 = criticalPositions.get(i);
            double x2 = criticalPositions.get(i + 1);

            double v1 = calculateShearForce(x1, true);
            double v2 = calculateShearForce(x2, false);

            if ((v1 > 0 && v2 < 0) || (v1 < 0 && v2 > 0)) {
                // Scale the endpoint magnitudes before interpolation to avoid
                // overflow when the opposite-signed values are very large.
                double scale = Math.max(Math.abs(v1), Math.abs(v2));
                double left = Math.abs(v1) / scale;
                double right = Math.abs(v2) / scale;
                double zeroShearPosition = x1 + (x2 - x1) * left / (left + right);

                // Rounding can place a root at an existing critical position.
                if (zeroShearPosition > x1 && zeroShearPosition < x2) {
                    zeroShearPositions.add(zeroShearPosition);
                }
            }
        }

        return zeroShearPositions;
    }
    /**
     * Calculates the maximum absolute internal axial force
     * along the beam.
     *
     * @return the maximum axial force magnitude in newtons
     */
    public double calculateMaxAxialForce() {
        ArrayList<Double> criticalPositions = getCriticalPositions();

        double maxAxialForce = 0;

        for (double position : criticalPositions) {
            double leftAxialForce =
                    Math.abs(calculateAxialForce(position, false));

            double rightAxialForce =
                    Math.abs(calculateAxialForce(position, true));

            if (leftAxialForce > maxAxialForce) {
                maxAxialForce = leftAxialForce;
            }

            if (rightAxialForce > maxAxialForce) {
                maxAxialForce = rightAxialForce;
            }
        }

        return maxAxialForce;
    }
    /**
     * Calculates the maximum absolute internal shear force
     * along the beam.
     *
     * @return the maximum shear force magnitude in newtons
     */
    public double calculateMaxShearForce() {
        ArrayList<Double> criticalPositions = getCriticalPositions();

        double maxShearForce = 0;

        for (double position : criticalPositions) {
            double leftShearForce =
                    Math.abs(calculateShearForce(position, false));

            double rightShearForce =
                    Math.abs(calculateShearForce(position, true));

            if (leftShearForce > maxShearForce) {
                maxShearForce = leftShearForce;
            }

            if (rightShearForce > maxShearForce) {
                maxShearForce = rightShearForce;
            }
        }

        return maxShearForce;
    }
    /**
     * Calculates the maximum absolute internal bending moment
     * along the beam by evaluating critical positions and
     * interior zero-shear positions.
     *
     * @return the maximum bending moment magnitude in newton-meters
     */
    public double calculateMaxBendingMoment() {
        ArrayList<Double> criticalPositions = getCriticalPositions();
        ArrayList<Double> zeroShearPositions = getZeroShearPositions();

        double maxBendingMoment = 0;

        for (double position : criticalPositions) {
            double bendingMomentLeft =
                    Math.abs(calculateBendingMoment(position, false));

            double bendingMomentRight =
                    Math.abs(calculateBendingMoment(position, true));

            if (bendingMomentLeft > maxBendingMoment) {
                maxBendingMoment = bendingMomentLeft;
            }

            if (bendingMomentRight > maxBendingMoment) {
                maxBendingMoment = bendingMomentRight;
            }
        }

        for (double position : zeroShearPositions) {
            double bendingMoment =
                    Math.abs(calculateBendingMoment(position));

            if (bendingMoment > maxBendingMoment) {
                maxBendingMoment = bendingMoment;
            }
        }

        return maxBendingMoment;
    }
    /**
     * Checks whether the calculated support reactions satisfy
     * horizontal, vertical and rotational equilibrium.
     *
     * @return true if all equilibrium residuals are within
     *         the specified tolerance
     */
    public boolean checkEquilibrium() {
        double tolerance = 1e-6;

        double horizontalResidual = calculateReactionAx()
                + beam.getTotalForceX();

        double verticalResidual = calculateReactionAy()
                + calculateReactionBy() + beam.getTotalForceY();

        double momentResidual = calculateReactionBy()
                * beam.getLength() + beam.getTotalMomentAboutA();

        return Math.abs(horizontalResidual) <= tolerance
                && Math.abs(verticalResidual) <= tolerance
                && Math.abs(momentResidual) <= tolerance;
    }
    /**
     * Determines whether the unrestrained roller support
     * at B experiences a predicted uplift condition.
     *
     * @return true if the vertical reaction at B is
     *         significantly negative
     */
    public boolean hasSupportUplift() {
        return calculateReactionBy() < -1e-6;
    }
    /**
     * Generates the coordinates of the axial force diagram,
     * preserving discontinuities at critical positions.
     *
     * @return the ordered list of axial force diagram points
     */
    public ArrayList<DiagramPoint> generateAxialDiagram() {
        ArrayList<Double> criticalPositions = getCriticalPositions();
        ArrayList<DiagramPoint> diagramPoints = new ArrayList<>();

        for (double position : criticalPositions) {
            double axialForceLeft = calculateAxialForce(position, false);
            double axialForceRight = calculateAxialForce(position, true);

            diagramPoints.add(new DiagramPoint(position, axialForceLeft));

            if (axialForceLeft != axialForceRight) {
                diagramPoints.add(new DiagramPoint(position, axialForceRight));
            }
        }

        return diagramPoints;
    }
    /**
     * Generates the coordinates of the shear force diagram,
     * preserving discontinuities at critical positions.
     *
     * @return the ordered list of shear force diagram points
     */
    public ArrayList<DiagramPoint> generateShearDiagram() {
        ArrayList<Double> criticalPositions = getCriticalPositions();
        ArrayList<DiagramPoint> diagramPoints = new ArrayList<>();

        for (double position : criticalPositions) {
            double shearForceLeft = calculateShearForce(position, false);
            double shearForceRight = calculateShearForce(position, true);

            diagramPoints.add(new DiagramPoint(position, shearForceLeft));

            if (shearForceLeft != shearForceRight) {
                diagramPoints.add(new DiagramPoint(position, shearForceRight));
            }
        }

        return diagramPoints;
    }
    /**
     * Generates the coordinates of the bending moment diagram,
     * including intermediate sampling positions, analytical
     * zero-shear positions and discontinuities at critical positions.
     *
     * @return the ordered list of bending moment diagram points
     */
    public ArrayList<DiagramPoint> generateBendingMomentDiagram() {
        ArrayList<Double> criticalPositions = getCriticalPositions();
        ArrayList<Double> zeroShearPositions = getZeroShearPositions();
        ArrayList<Double> samplingPositions = new ArrayList<>();
        ArrayList<DiagramPoint> diagramPoints = new ArrayList<>();

        int subdivisions = 20;

        // Add critical and analytical zero-shear positions.
        samplingPositions.addAll(criticalPositions);
        samplingPositions.addAll(zeroShearPositions);

        // Generate intermediate sampling positions.
        for (int i = 0; i < criticalPositions.size() - 1; i++) {
            double x1 = criticalPositions.get(i);
            double x2 = criticalPositions.get(i + 1);

            for (int j = 1; j < subdivisions; j++) {
                double fraction = (double) j / subdivisions;
                double intermediatePosition = x1 + fraction * (x2 - x1);
                samplingPositions.add(intermediatePosition);
            }
        }

        // Sort the sampling positions.
        Collections.sort(samplingPositions);

        // Remove duplicate sampling positions.
        for (int i = samplingPositions.size() - 1; i > 0; i--) {
            if (samplingPositions.get(i).equals(
                    samplingPositions.get(i - 1))) {
                samplingPositions.remove(i);
            }
        }

        // Generate diagram points while preserving discontinuities.
        for (double position : samplingPositions) {
            double bendingMomentLeft =
                    calculateBendingMoment(position, false);
            double bendingMomentRight =
                    calculateBendingMoment(position, true);

            diagramPoints.add(new DiagramPoint(position, bendingMomentLeft));

            if (bendingMomentLeft != bendingMomentRight) {
                diagramPoints.add(
                        new DiagramPoint(position, bendingMomentRight));
            }
        }

        return diagramPoints;
    }
}
