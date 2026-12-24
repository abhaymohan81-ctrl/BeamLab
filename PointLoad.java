/**
 * Represents a two-dimensional point load applied to a beam.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class PointLoad extends Load {
    private final double magnitude;
    private final double position;
    private final double angle;

    /**
     * Constructs a point load with a specified direction.
     *
     * @param magnitude the force magnitude in newtons
     * @param position the distance from the left end in meters
     * @param angle the counterclockwise angle from positive x in degrees
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public PointLoad(double magnitude, double position, double angle) {
        if (!Double.isFinite(magnitude) || magnitude < 0) {
            throw new IllegalArgumentException(
                    "Magnitude must be finite and nonnegative.");
        }

        if (!Double.isFinite(position) || position < 0) {
            throw new IllegalArgumentException(
                    "Position must be finite and nonnegative.");
        }

        if (!Double.isFinite(angle)) {
            throw new IllegalArgumentException(
                    "Angle must be finite.");
        }

        this.magnitude = magnitude;
        this.position = position;
        this.angle = ((angle % 360) + 360) % 360;
    }

    /**
     * Returns the force magnitude.
     *
     * @return the magnitude in newtons
     */
    public double getMagnitude() {
        return magnitude;
    }

    /**
     * Returns the position of the load.
     *
     * @return the position in meters
     */
    public double getPosition() {
        return position;
    }

    /**
     * Returns the normalized angle of the load.
     *
     * @return the angle in degrees
     */
    public double getAngle() {
        return angle;
    }

    /**
     * Calculates the horizontal force component.
     *
     * @return the horizontal force in newtons
     */
    @Override
    public double getForceX() {
        return magnitude * Math.cos(Math.toRadians(angle));
    }

    /**
     * Calculates the vertical force component.
     *
     * @return the vertical force in newtons
     */
    @Override
    public double getForceY() {
        return magnitude * Math.sin(Math.toRadians(angle));
    }

    /**
     * Calculates the external moment about support A.
     *
     * @return the signed moment in newton-meters
     */
    @Override
    public double getMomentAboutA() {
        return getForceY() * position;
    }

    /**
     * Returns the starting position of the load.
     *
     * @return the position in meters
     */
    @Override
    public double getStartPosition() {
        return position;
    }

    /**
     * Returns the ending position of the load.
     *
     * @return the position in meters
     */
    @Override
    public double getEndPosition() {
        return position;
    }

    /**
     * Calculates the horizontal force included in the left section.
     *
     * @param position the section cut position in meters
     * @return the horizontal force in newtons
     */
    @Override
    public double getForceXBefore(double position) {
        if (position >= this.position) {
            return getForceX();
        } else {
            return 0;
        }
    }

    /**
     * Calculates the vertical force included in the left section.
     *
     * @param position the section cut position in meters
     * @return the vertical force in newtons
     */
    @Override
    public double getForceYBefore(double position) {
        if (position >= this.position) {
            return getForceY();
        } else {
            return 0;
        }
    }

    /**
     * Calculates the external moment about the section cut.
     *
     * @param position the section cut position in meters
     * @return the signed moment in newton-meters
     */
    @Override
    public double getMomentAboutCut(double position) {
        if (position >= this.position) {
            return getForceY() * (this.position - position);
        } else {
            return 0;
        }
    }
}