package Grupp7;

import robocode.*;

public class Stitch extends TeamRobot {

    private static final double WALL_MARGIN = 70;

    // Minnesvariabler
    private int direction = 1;
    private int hitsTaken = 0;

    // Mållåsning
    private String targetName = null;

    public void run() {
        // Radar, kanon och kropp kan röra sig oberoende
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);

        while (true) {
            // Så fort vi inte har ett låst mål: svep 360 grader för att hitta ett
            if (targetName == null) {
                setTurnRadarRight(360);
            }

            moveSafely();
            execute();
        }
    }

    public void onScannedRobot(ScannedRobotEvent event) {
        if (isTeammate(event.getName())) {
            return;
        }

        // Lås första fienden
        if (targetName == null) {
            targetName = event.getName();
        }

        // Ignorera andra fiender när ett mål finns
        if (!event.getName().equals(targetName)) {
            return;
        }

        lockRadar(event);
        aimGun(event);

        double gunTurn = normalizeAngle(getHeading() + event.getBearing() - getGunHeading());
        // Skjut bara när man kan förvänta sig en träff
        if (Math.abs(gunTurn) < 10) {
            fire(getFirePower(event.getDistance()));
        }

        attackTarget(event);
    }

    public void onRobotDeath(RobotDeathEvent event) {
        if (targetName != null && targetName.equals(event.getName())) {
            targetName = null;
        }
    }

    public void onHitByBullet(HitByBulletEvent event) {
        hitsTaken++;
        // Byt håll efter varannan träff
        if (hitsTaken % 2 == 0) {
            direction *= -1;
        }
        dodgeBullet(event.getBearing());
    }

    public void onHitRobot(HitRobotEvent event) {
        if (!isTeammate(event.getName())) {
            fire(3);
        }
        direction *= -1;
        setBack(80);
    }

    public void onHitWall(HitWallEvent event) {
        avoidWall();
    }

    // Normaliserar vinkel till intervallet
    private double normalizeAngle(double angle) {
        while (angle > 180) {
            angle -= 360;
        }
        while (angle < -180) {
            angle += 360;
        }
        return angle;
    }
    // Returnerar true om roboten är nära en vägg
    private boolean isNearWall() {
        return getX() < WALL_MARGIN
                || getX() > getBattleFieldWidth() - WALL_MARGIN
                || getY() < WALL_MARGIN
                || getY() > getBattleFieldHeight() - WALL_MARGIN;
    }
    // Anpassar skottstyrkan
    private double getFirePower(double distance) {
        if (getEnergy() < 20) {
            return 1.0;
        }
        if (distance < 150) {
            return 3.0;
        }
        if (distance < 350) {
            return 2.0;
        }
        return 1.0;
    }
    // Håller radarn låst på målet
    private void lockRadar(ScannedRobotEvent event) {
        double radarTurn = normalizeAngle(getHeading() + event.getBearing() - getRadarHeading());
        setTurnRadarRight(radarTurn * 2);
    }
    // Riktar kanonen mot fienden
    private void aimGun(ScannedRobotEvent event) {
        double gunTurn = normalizeAngle(getHeading() + event.getBearing() - getGunHeading());
        setTurnGunRight(gunTurn);
    }
    // Rör sig snett mot målet och runt det beroende på avstånd
    private void attackTarget(ScannedRobotEvent event) {
        if (isNearWall()) {
            avoidWall();
            return;
        }
        double distance = event.getDistance();
        double offsetAngle;

        if (distance > 350) {
            // Rör sig tydligt snett framåt mot målet
            offsetAngle = 35;
        } else if (distance > 180) {
            // Måttlig vinkel in mot målet
            offsetAngle = 65;
        } else {
            // Nära: rör sig mer i sidled runt målet
            offsetAngle = 90;
        }
        double turnAmount = normalizeAngle(event.getBearing() + (offsetAngle * direction));
        setTurnRight(turnAmount);

        if (distance > 200) {
            setAhead(120 * direction);
        } else {
            setAhead(60 * direction);
        }
    }
    // Normal rörelse när inget mål finns
    private void moveSafely() {
        if (isNearWall()) {
            avoidWall();
            return;
        }
        setTurnRight(25 * direction);
        setAhead(100 * direction);
    }
    // Undviker inkommande eld
    private void dodgeBullet(double bearing) {
        double turnAngle = 90 - bearing;
        if (Math.abs(turnAngle) < 45) {
            turnAngle = (turnAngle >= 0) ? 60 : -60;
        }
        setTurnRight(turnAngle);
        if (!isNearWall()) {
            setAhead(100 * direction);
        } else {
            avoidWall();
        }
    }
    // Tar sig bort från väggen
    private void avoidWall() {
        setBack(100);
        direction *= -1;
        setTurnRight(90);
        setAhead(150);
    }
}