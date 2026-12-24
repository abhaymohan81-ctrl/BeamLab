public abstract class Load {

    public abstract double getForceX();

    public abstract double getForceY();

    public abstract double getMomentAboutA();

    public abstract double getStartPosition();

    public abstract double getEndPosition();

    public abstract double getForceXBefore(double position);

    public abstract double getForceYBefore(double position);

    public abstract double getMomentAboutCut(double position);
}