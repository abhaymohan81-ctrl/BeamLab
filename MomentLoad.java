/**
 * Represents a concentrated moment applied to a beam.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class MomentLoad extends Load {
    private final double moment;
    private final double position;

    /**
     * Constructs an applied moment at a specified position.
     *
     * @param moment the signed moment in newton-meters
     * @param position the distance from the left end in meters
     * @throws IllegalArgumentException if either parameter is invalid
     */
    public MomentLoad(double moment, double position) {
        if (!Double.isFinite(moment)) {
            throw new IllegalArgumentException(
                    "Moment must be a finite number.");
        }

        if (!Double.isFinite(position) || position < 0.0) {
            throw new IllegalArgumentException(
                    "Position must be finite and nonnegative.");
        }

        this.moment = moment;
        this.position = position;
    }

    /**
     * Returns the signed applied moment.
     *
     * @return the moment in newton-meters
     */
    public double getMoment() {
        return moment;
    }

    /**
     * Returns the position of the applied moment.
     *
     * @return the position in meters
     */
    public double getPosition() {
        return position;
    }

    /**
     * Returns the horizontal force component.
     *
     * @return zero, since a pure moment produces no net force
     */
    @Override
    public double getForceX() {
        return 0;
    }

    /**
     * Returns the vertical force component.
     *
     * @return zero, since a pure moment produces no net force
     */
    @Override
    public double getForceY() {
        return 0;
    }

    /**
     * Calculates the external moment about support A.
     *
     * @return the signed moment in newton-meters
     */
    @Override
    public double getMomentAboutA() {
        return moment;
    }

    /**
     * Returns the starting position of the moment.
     *
     * @return the position in meters
     */
    @Override
    public double getStartPosition() {
        return position;
    }

    /**
     * Returns the ending position of the moment.
     *
     * @return the position in meters
     */
    @Override
    public double getEndPosition() {
        return position;
    }

    /**
     * Returns the horizontal force included in the left section.
     *
     * @param position the section cut position in meters
     * @return zero
     */
    @Override
    public double getForceXBefore(double position) {
        return 0;
    }

    /**
     * Returns the vertical force included in the left section.
     *
     * @param position the section cut position in meters
     * @return zero
     */
    @Override
    public double getForceYBefore(double position) {
        return 0;
    }

    /**
     * Calculates the external moment about the section cut.
     *
     * @param position the section cut position in meters
     * @return the signed moment if included, otherwise zero
     */
    @Override
    public double getMomentAboutCut(double position) {
        if (position < this.position) {
            return 0;
        }
        return moment;
    }
}
