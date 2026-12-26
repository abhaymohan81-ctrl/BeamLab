/**
 * Common contract for loads on a horizontal beam in the x-y plane.
 * Forces use newtons, moments use newton-meters, and positions use meters
 * measured from support A. Rightward, upward and counterclockwise are positive.
 * Concrete loads supply their own full and partial resultants; the solver
 * controls whether concentrated loads at a section cut are included.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public abstract class Load {

    /**
     * Returns the total horizontal force.
     *
     * @return the signed horizontal force in newtons
     */
    public abstract double getForceX();

    /**
     * Returns the total vertical force.
     *
     * @return the signed vertical force in newtons
     */
    public abstract double getForceY();

    /**
     * Returns the external moment about the left support.
     *
     * @return the signed moment in newton-meters
     */
    public abstract double getMomentAboutA();

    /**
     * Returns the first position occupied by the load.
     *
     * @return the start position in meters
     */
    public abstract double getStartPosition();

    /**
     * Returns the last position occupied by the load.
     *
     * @return the end position in meters
     */
    public abstract double getEndPosition();

    /**
     * Returns the horizontal force acting on the left section.
     *
     * @param position the cut position in meters
     * @return the signed horizontal force in newtons
     */
    public abstract double getForceXBefore(double position);

    /**
     * Returns the vertical force acting on the left section.
     *
     * @param position the cut position in meters
     * @return the signed vertical force in newtons
     */
    public abstract double getForceYBefore(double position);

    /**
     * Returns the external moment of the left-section load about its cut.
     * A concentrated couple retains its sign regardless of moment arm.
     *
     * @param position the cut position in meters
     * @return the signed external moment in newton-meters
     */
    public abstract double getMomentAboutCut(double position);

    /**
     * Normalizes a finite angle without adding 360 to positive small angles.
     *
     * @param angle the finite angle in degrees
     * @return the equivalent direction in [0, 360)
     */
    protected static double normalizeAngle(double angle) {
        double normalized = angle % 360.0;
        if (normalized < 0.0) {
            normalized += 360.0;
        }
        // Rounding a very small negative angle may yield exactly 360.
        return normalized == 360.0 || normalized == 0.0 ? 0.0 : normalized;
    }

    /**
     * Calculates the cosine of a normalized engineering angle.
     * Exact cardinal directions avoid artificial perpendicular forces.
     *
     * @param angle the angle in degrees, normalized to [0, 360)
     * @return the horizontal direction component
     */
    protected static double directionX(double angle) {
        if (angle == 90.0 || angle == 270.0) {
            return 0.0;
        }
        return Math.cos(Math.toRadians(angle));
    }

    /**
     * Calculates the sine of a normalized engineering angle.
     * Exact cardinal directions avoid artificial perpendicular forces.
     *
     * @param angle the angle in degrees, normalized to [0, 360)
     * @return the vertical direction component
     */
    protected static double directionY(double angle) {
        if (angle == 0.0 || angle == 180.0) {
            return 0.0;
        }
        return Math.sin(Math.toRadians(angle));
    }
}
