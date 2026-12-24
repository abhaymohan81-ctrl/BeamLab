/**
 * Represents a uniformly distributed load applied to a beam.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class DistributedLoad extends Load {
    private final double intensity;
    private final double startPosition;
    private final double endPosition;
    private final double angle;

    /**
     * Constructs a uniformly distributed load.
     *
     * @param intensity the load intensity in newtons per meter
     * @param startPosition the starting position in meters
     * @param endPosition the ending position in meters
     * @param angle the counterclockwise angle from positive x in degrees
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public DistributedLoad(double intensity, double startPosition,
                           double endPosition, double angle) {
        if (!Double.isFinite(intensity)
                || !Double.isFinite(startPosition)
                || !Double.isFinite(endPosition)
                || !Double.isFinite(angle)) {
            throw new IllegalArgumentException(
                    "All parameters must be finite numbers.");
        }

        if (intensity < 0) {
            throw new IllegalArgumentException(
                    "Intensity must be nonnegative.");
        }

        if (startPosition < 0 || endPosition < 0) {
            throw new IllegalArgumentException(
                    "Start and end positions must be nonnegative.");
        }

        if (startPosition >= endPosition) {
            throw new IllegalArgumentException(
                    "Start position must be less than end position.");
        }

        this.intensity = intensity;
        this.startPosition = startPosition;
        this.endPosition = endPosition;
        this.angle = ((angle % 360) + 360) % 360;
    }

    /**
     * Returns the load intensity.
     *
     * @return the intensity in newtons per meter
     */
    public double getIntensity() {
        return intensity;
    }

    /**
     * Returns the starting position of the load.
     *
     * @return the starting position in meters
     */
    @Override
    public double getStartPosition() {
        return startPosition;
    }

    /**
     * Returns the ending position of the load.
     *
     * @return the ending position in meters
     */
    @Override
    public double getEndPosition() {
        return endPosition;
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
     * Calculates the total horizontal force.
     *
     * @return the horizontal force in newtons
     */
    @Override
    public double getForceX() {
        double length = endPosition - startPosition;
        return intensity * length
                * Math.cos(Math.toRadians(angle));
    }

    /**
     * Calculates the total vertical force.
     *
     * @return the vertical force in newtons
     */
    @Override
    public double getForceY() {
        double length = endPosition - startPosition;
        return intensity * length
                * Math.sin(Math.toRadians(angle));
    }

    /**
     * Calculates the external moment about support A.
     *
     * @return the signed moment in newton-meters
     */
    @Override
    public double getMomentAboutA() {
        double centroid = (startPosition + endPosition) / 2.0;
        return getForceY() * centroid;
    }

    /**
     * Calculates the loaded length included before the section cut.
     *
     * @param position the section cut position in meters
     * @return the included loaded length in meters
     */
    private double getLoadedLengthBefore(double position) {
        return Math.max(0,
                Math.min(position, endPosition) - startPosition);
    }

    /**
     * Calculates the horizontal force included in the left section.
     *
     * @param position the section cut position in meters
     * @return the horizontal force in newtons
     */
    @Override
    public double getForceXBefore(double position) {
        double length = getLoadedLengthBefore(position);
        return intensity * length
                * Math.cos(Math.toRadians(angle));
    }

    /**
     * Calculates the vertical force included in the left section.
     *
     * @param position the section cut position in meters
     * @return the vertical force in newtons
     */
    @Override
    public double getForceYBefore(double position) {
        double length = getLoadedLengthBefore(position);
        return intensity * length
                * Math.sin(Math.toRadians(angle));
    }

    /**
     * Calculates the external moment about the section cut.
     *
     * @param position the section cut position in meters
     * @return the signed moment in newton-meters
     */
    @Override
    public double getMomentAboutCut(double position) {
        double length = getLoadedLengthBefore(position);

        if (length == 0) {
            return 0;
        }

        double centroid = startPosition + length / 2.0;
        double momentArm = centroid - position;

        return getForceYBefore(position) * momentArm;
    }
}