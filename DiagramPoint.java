/**
 * Represents a coordinate on an internal force or bending
 * moment diagram.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class DiagramPoint {
    private final double position;
    private final double value;

    /**
     * Constructs a diagram point with a position and value.
     *
     * @param position the position along the beam in meters
     * @param value the internal force or bending moment
     * @throws IllegalArgumentException if the coordinates are invalid
     */
    public DiagramPoint(double position, double value) {
        if (!Double.isFinite(position) || position < 0
                || !Double.isFinite(value)) {
            throw new IllegalArgumentException(
                    "Position must be finite and nonnegative, "
                    + "and value must be finite.");
        }

        this.position = position;
        this.value = value;
    }

    /**
     * Returns the position along the beam.
     *
     * @return the position in meters
     */
    public double getPosition() {
        return position;
    }

    /**
     * Returns the internal force or bending moment value.
     *
     * @return the diagram value in newtons or newton-meters
     */
    public double getValue() {
        return value;
    }
}
