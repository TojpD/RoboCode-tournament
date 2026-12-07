package Grupp7;

import robocode.util.Utils;

// Sparar det min robot senast såg av en anna robot och uppdaterar samma objekt nästa gång
public class EnemyInfo {
    private String name;
    private double x;
    private double y;
    private double heading;
    private double velocity;
    private double energy;
    private double distance;
    private long seen;
    private double turnRate;
    private int steadyTurns;

    public void update(String name, double x, double y, double heading, double velocity,
                       double energy, double distance, long seen) {
        // Hoppar över gamla scanningar och sånt vi redan har sparat
        if (this.name != null && seen <= this.seen) {
            return;
        }
        updateTurnRate(heading, velocity, seen);
        this.name = name;
        this.x = x;
        this.y = y;
        this.heading = heading;
        this.velocity = velocity;
        this.energy = energy;
        this.distance = distance;
        this.seen = seen;
    }

    private void updateTurnRate(double heading, double velocity, long seen) {
        long elapsed = seen - this.seen;
        if (name == null || elapsed > 16 || Math.abs(velocity) < 0.1
                || velocity * this.velocity <= 0) {
            turnRate = 0;
            steadyTurns = 0;
            return;
        }

        // Räknar svängen över 0 grader tex 350 till 10 blir 20 grader
        double measuredTurn = Utils.normalRelativeAngle(heading - this.heading) / elapsed;
        if (Math.abs(measuredTurn) > Math.toRadians(10)) {
            turnRate = 0;
            steadyTurns = 0;
            return;
        }
        if (steadyTurns > 0 && Math.abs(measuredTurn - turnRate) < Math.toRadians(1)) {
            steadyTurns = Math.min(steadyTurns + 1, 3);
            turnRate = (turnRate + measuredTurn) / 2;
        } else {
            steadyTurns = 1;
            turnRate = measuredTurn;
        }
    }

    public double getTurnRate() {
        // Använder svängen först när vi har mätt ungefär samma sväng två gånger
        if (steadyTurns < 2) {
            return 0;
        }
        return turnRate;
    }

    public String getName() {
        return name;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getHeading() {
        return heading;
    }

    public double getVelocity() {
        return velocity;
    }

    public double getEnergy() {
        return energy;
    }

    public double getDistance() {
        return distance;
    }

    public long getLastSeen() {
        return seen;
    }
}
