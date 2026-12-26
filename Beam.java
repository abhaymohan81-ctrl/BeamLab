import java.util.ArrayList;

/**
 * Represents a simply supported beam subjected to point loads,
 * applied moments and distributed loads.
 *
 * @author Abhay Mohan
 * @version 1.0
 */
public class Beam {
    private final double length;
    private final ArrayList<Load> loads;

    /**
     * Constructs a beam with a specified length and no initial loads.
     *
     * @param length the length of the beam in meters
     * @throws IllegalArgumentException if the length is invalid
     */
    public Beam(double length) {
        if (!Double.isFinite(length) || length <= 0) {
            throw new IllegalArgumentException(
                    "Length must be finite and positive.");
        }

        this.length = length;
        this.loads = new ArrayList<>();
    }

    /**
     * Returns the length of the beam.
     *
     * @return the beam length in meters
     */
    public double getLength() {
        return length;
    }

    /**
     * Adds a load to the beam.
     *
     * @param load the load to be added
     * @throws IllegalArgumentException if the load is null or
     *                                  positioned outside the beam, or if resultants overflow
     */
    public void addLoad(Load load) {
        if (load == null) {
            throw new IllegalArgumentException("Load cannot be null.");
        }

        double start = load.getStartPosition();
        double end = load.getEndPosition();

        if (!Double.isFinite(start) || !Double.isFinite(end)
                || start < 0 || end > length || start > end) {
            throw new IllegalArgumentException(
                    "Load must be within the beam length.");
        }

        // Reject loads whose individual or combined resultants overflow double.
        // Validate before mutating the list, so previously valid loads remain intact.
        if (!Double.isFinite(load.getForceX())
                || !Double.isFinite(load.getForceY())
                || !Double.isFinite(load.getMomentAboutA())
                || !Double.isFinite(getTotalForceX() + load.getForceX())
                || !Double.isFinite(getTotalForceY() + load.getForceY())
                || !Double.isFinite(getTotalMomentAboutA() + load.getMomentAboutA())) {
            throw new IllegalArgumentException(
                    "Load resultants exceed the numerical range.");
        }

        loads.add(load);
    }

    /**
     * Returns a defensive copy of the beam's loads.
     *
     * @return a copy of the list of loads
     */
    public ArrayList<Load> getLoads() {
        return new ArrayList<>(loads);
    }

    /**
     * Calculates the net horizontal applied force.
     *
     * @return the horizontal force in newtons
     */
    public double getTotalForceX() {
        double forceX = 0;

        for (Load load : loads) {
            forceX += load.getForceX();
        }

        return forceX;
    }

    /**
     * Calculates the net vertical applied force.
     *
     * @return the vertical force in newtons
     */
    public double getTotalForceY() {
        double forceY = 0;

        for (Load load : loads) {
            forceY += load.getForceY();
        }

        return forceY;
    }

    /**
     * Calculates the total applied moment about the left end.
     * Counterclockwise moments are positive.
     *
     * @return the total moment in newton-meters
     */
    public double getTotalMomentAboutA() {
        double moment = 0;

        for (Load load : loads) {
            moment += load.getMomentAboutA();
        }

        return moment;
    }

    /**
     * Removes the load at the specified index.
     *
     * @param index the index of the load to remove
     * @throws IllegalArgumentException if the index is invalid
     */
    public void removeLoad(int index) {
        if (index < 0 || index >= this.loads.size()) {
            throw new IllegalArgumentException(
                    "Invalid load index.");
        }

        this.loads.remove(index);
    }

    /**
     * Removes all loads from the beam.
     */
    public void clearLoads() {
        this.loads.clear();
    }

    /**
     * Returns the number of loads applied to the beam.
     *
     * @return the number of applied loads
     */
    public int getLoadCount() {
        return this.loads.size();
    }

}
