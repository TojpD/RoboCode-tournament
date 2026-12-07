package Grupp7;

import robocode.*;
import robocode.util.Utils;
import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.io.IOException;

public class jim extends TeamRobot {
    private final ArrayList<EnemyInfo> enemies = new ArrayList<>();
    private final ArrayList<EnemyInfo> teammates = new ArrayList<>();
    private final ArrayList<String> deadTeammates = new ArrayList<>();
    private final double WALL_MARGIN = 70;
    private String targetName;
    private Point2D.Double destination;
    private Point2D.Double previousPosition;
    private long lastDestinationTime;
    private long lastHitTime = -100;
    private Point2D.Double movementCheckpoint;
    private long checkpointTime;
    private long recoveryUntil;
    private String sharedTarget;
    private long sharedTargetTime;

    @Override
    public void run() {
        initializeRound();

        while (true) {
            removeOldEnemies();
            moveToSafety();
            aimAndFire();
            shareTarget();
            if (getOthers() > 1 || !hasFreshTarget() || getRadarTurnRemaining() == 0) {
                setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
            }
            execute();
        }
    }

    private void initializeRound() {
        enemies.clear();
        teammates.clear();
        deadTeammates.clear();
        movementCheckpoint = new Point2D.Double(getX(), getY());
        checkpointTime = getTime();
        recoveryUntil = 0;
        sharedTarget = null;
        targetName = null;
        destination = null;
        previousPosition = null;
        lastDestinationTime = -100;
        lastHitTime = -100;
        setColors(Color.WHITE, Color.WHITE, Color.RED);
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        setAdjustRadarForRobotTurn(true);
        setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent event) {
        double bearing = getHeadingRadians() + event.getBearingRadians();
        if (isTeammate(event.getName())) {
            rememberRobot(teammates, event, bearing);
        } else {
            rememberRobot(enemies, event, bearing);
        }

        if (!isTeammate(event.getName()) && getOthers() == 1) {
            double radarTurn = Utils.normalRelativeAngle(bearing - getRadarHeadingRadians());
            setTurnRadarRightRadians(radarTurn * 2);
        }
    }

    private void rememberRobot(ArrayList<EnemyInfo> robots, ScannedRobotEvent event, double bearing) {
        EnemyInfo robot = findRobot(robots, event.getName());
        if (robot == null) {
            robot = new EnemyInfo();
            robots.add(robot);
        }
        double x = getX() + Math.sin(bearing) * event.getDistance();
        double y = getY() + Math.cos(bearing) * event.getDistance();
        robot.update(event.getName(), x, y, event.getHeadingRadians(), event.getVelocity(),
                event.getEnergy(), event.getDistance(), getTime());
    }

    private EnemyInfo findRobot(ArrayList<EnemyInfo> robots, String name) {
        for (EnemyInfo robot : robots) {
            if (robot.getName().equals(name)) {
                return robot;
            }
        }
        return null;
    }

    private void removeOldEnemies() {
        // går bakifrån så vi inte hoppar över någon fiende
        for (int i = enemies.size() - 1; i >= 0; i--) {
            if (getTime() - enemies.get(i).getLastSeen() > 45) {
                enemies.remove(i);
            }
        }
    }

    private boolean hasFreshTarget() {
        EnemyInfo target = findRobot(enemies, targetName);
        return target != null && getTime() - target.getLastSeen() <= 8;
    }

    // Jämför platser att köra till och väljer den som borde vara säkrast
    private void moveToSafety() {
        checkMovement();
        if (isNearWall() && getTime() >= recoveryUntil) {
            recoverFromWall();
        }
        if (getTime() < recoveryUntil) {
            moveAwayFromWall();
            return;
        }
        Point2D.Double position = new Point2D.Double(getX(), getY());
        if (destination == null || position.distance(destination) < 35
                || getTime() - lastDestinationTime >= 24) {
            Point2D.Double best = position;
            double bestRisk = Double.POSITIVE_INFINITY;
            for (int i = 0; i < 48; i++) {
                double angle = i * Math.PI * 2 / 48;
                double distance = 110 + Math.random() * 130;
                double x = getX() + Math.sin(angle) * distance;
                double y = getY() + Math.cos(angle) * distance;
                if (x < WALL_MARGIN || y < WALL_MARGIN || x > getBattleFieldWidth() - WALL_MARGIN
                        || y > getBattleFieldHeight() - WALL_MARGIN) {
                    continue;
                }
                // Kollar också risken påvägen dit
                double risk = calculateRisk(x, y) + calculatePathRisk(x, y);
                if (risk < bestRisk) {
                    bestRisk = risk;
                    best = new Point2D.Double(x, y);
                }
            }
            previousPosition = position;
            destination = best;
            lastDestinationTime = getTime();
        }

        double angle = Utils.normalRelativeAngle(Math.atan2(destination.x - getX(),
                destination.y - getY()) - getHeadingRadians());
        double distance = position.distance(destination);
        if (Math.abs(angle) > Math.PI / 2) {
            angle = Utils.normalRelativeAngle(angle + Math.PI);
            distance = -distance;
        }
        setTurnRightRadians(angle);
        setMaxVelocity(Math.abs(angle) > 0.7 ? 5 : 8);
        setAhead(distance);
    }

    private double calculatePathRisk(double x, double y) {
        double risk = 0;
        // Kollar fyra punkter påvägen
        for (int step = 1; step <= 4; step++) {
            double fraction = step / 5.0;
            double pathX = getX() + (x - getX()) * fraction;
            double pathY = getY() + (y - getY()) * fraction;
            risk += calculateRisk(pathX, pathY);
        }
        return risk / 4 * 0.5;
    }

    private boolean isClosestTarget(EnemyInfo enemy, double x, double y) {
        double myDistance = Point2D.distanceSq(x, y, enemy.getX(), enemy.getY());
        boolean hasOtherTarget = false;
        for (EnemyInfo other : enemies) {
            if (other == enemy || getTime() - other.getLastSeen() > 16) {
                continue;
            }
            hasOtherTarget = true;
            double otherDistance = Point2D.distanceSq(other.getX(), other.getY(),
                    enemy.getX(), enemy.getY());
            if (otherDistance <= myDistance) {
                return false;
            }
        }
        // om det bara finns bara en fiende
        return hasOtherTarget;
    }

    private double calculateRisk(double x, double y) {
        double wallDistance = Math.min(Math.min(x, getBattleFieldWidth() - x),
                Math.min(y, getBattleFieldHeight() - y));
        double risk = 0.7 / (wallDistance * wallDistance);
        for (EnemyInfo enemy : enemies) {
            double distanceSquared = Point2D.distanceSq(x, y, enemy.getX(), enemy.getY());
            double angle = Math.atan2(x - enemy.getX(), y - enemy.getY())
                    - Math.atan2(getX() - enemy.getX(), getY() - enemy.getY());
            double enemyRisk = (1 + Math.min(enemy.getEnergy(), 100) / 100)
                    * (1 + Math.abs(Math.cos(angle))) / Math.max(900, distanceSquared);
            // känner av om platsen är farligare om vi verkar vara fiendens närmaste mål
            if (getTime() - enemy.getLastSeen() <= 16 && isClosestTarget(enemy, x, y)) {
                enemyRisk *= 1.4;
            }
            risk += enemyRisk;
        }
        for (EnemyInfo teammate : teammates) {
            if (getTime() - teammate.getLastSeen() <= 16) {
                risk += 2.0 / Math.max(900, Point2D.distanceSq(x, y, teammate.getX(), teammate.getY()));
            }
        }
        if (previousPosition != null) {
            risk += 0.35 / Math.max(900, previousPosition.distanceSq(x, y));
        }
        return risk;
    }

    // Behåller samma mål tills ett annat ärbättre, så kanonen hinner sikta
    private EnemyInfo selectTarget() {
        EnemyInfo selected = findRobot(enemies, targetName);
        double bestScore = selected == null ? Double.POSITIVE_INFINITY : targetScore(selected) * 0.8;
        for (EnemyInfo candidate : enemies) {
            double score = targetScore(candidate);
            if (score < bestScore) {
                bestScore = score;
                selected = candidate;
                targetName = candidate.getName();
            }
        }
        return selected;
    }

    private double targetScore(EnemyInfo enemy) {
        double distance = Point2D.distance(getX(), getY(), enemy.getX(), enemy.getY());
        double score = distance * (0.65 + Math.min(enemy.getEnergy(), 100) / 200)
                + (getTime() - enemy.getLastSeen()) * 12;
        if (enemy == findRobot(enemies, sharedTarget) && getTime() - sharedTargetTime < 30) {
            score *= 0.7;
        }
        return score;
    }

    // fortsatt sväng om fienden svänger jämnt, annars rak körning
    private void aimAndFire() {
        EnemyInfo enemy = selectTarget();
        if (enemy == null || isTeammate(enemy.getName())) {
            return;
        }
        double distance = Point2D.distance(getX(), getY(), enemy.getX(), enemy.getY());
        double power = chooseBulletPower(enemy, distance);
        double bulletSpeed = Rules.getBulletSpeed(power);
        Point2D.Double predicted = predictTarget(enemy, bulletSpeed);
        double aimAngle = Math.atan2(predicted.x - getX(), predicted.y - getY());
        double gunTurn = Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians());
        setTurnGunRightRadians(gunTurn);
        double tolerance = Math.atan2(14, Math.max(1, distance));
        if (getGunHeat() == 0 && Math.abs(gunTurn) < tolerance
                && getTime() - enemy.getLastSeen() <= 8 && getEnergy() > power + 0.5
                && isFiringLaneClear(distance, bulletSpeed)) {
            setFire(power);
        }
    }

    private double chooseBulletPower(EnemyInfo enemy, double distance) {
        double power = Math.min(3, 450 / Math.max(1, distance));
        power = Math.min(power, Math.max(0.1, getEnergy() / 18));
        // Sparar energi om tex ett svagare skott räcker för att slå ut fienden
        double finishingPower = enemy.getEnergy() <= 4 ? enemy.getEnergy() / 4 : (enemy.getEnergy() + 2) / 6;
        return Math.max(0.1, Math.min(power, finishingPower));
    }

    private Point2D.Double predictTarget(EnemyInfo enemy, double bulletSpeed) {
        double predictedX = enemy.getX();
        double predictedY = enemy.getY();
        double heading = enemy.getHeading();
        double turnRate = enemy.getTurnRate();
        double maxTurn = Rules.getTurnRateRadians(enemy.getVelocity());
        turnRate = Math.max(-maxTurn, Math.min(maxTurn, turnRate));
        long age = Math.max(0, getTime() - enemy.getLastSeen());
        for (int tick = 1; tick <= age + 120; tick++) {
            heading += turnRate;
            predictedX += Math.sin(heading) * enemy.getVelocity();
            predictedY += Math.cos(heading) * enemy.getVelocity();
            if (predictedX < 18 || predictedY < 18 || predictedX > getBattleFieldWidth() - 18
                    || predictedY > getBattleFieldHeight() - 18) {
                // Stannar den beräknade positionen vid väggen eftersom vi inte vet hur fienden kör sen
                predictedX = Math.max(18, Math.min(getBattleFieldWidth() - 18, predictedX));
                predictedY = Math.max(18, Math.min(getBattleFieldHeight() - 18, predictedY));
                break;
            }
            if (tick > age && (tick - age) * bulletSpeed >= Point2D.distance(getX(), getY(), predictedX, predictedY)) {
                break;
            }
        }
        return new Point2D.Double(predictedX, predictedY);
    }

    @Override
    public void onRobotDeath(RobotDeathEvent event) {
        enemies.remove(findRobot(enemies, event.getName()));
        teammates.remove(findRobot(teammates, event.getName()));
        if (isTeammate(event.getName()) && !deadTeammates.contains(event.getName())) {
            deadTeammates.add(event.getName());
        }
        if (event.getName().equals(targetName)) {
            targetName = null;
        }
        destination = null;
    }

    @Override
    public void onHitWall(HitWallEvent event) {
        recoverFromWall();
    }

    @Override
    public void onHitRobot(HitRobotEvent event) {
        double escapeAngle = getHeadingRadians() + event.getBearingRadians() + Math.PI;
        destination = new Point2D.Double(
                Math.max(WALL_MARGIN, Math.min(getBattleFieldWidth() - WALL_MARGIN, getX() + Math.sin(escapeAngle) * 120)),
                Math.max(WALL_MARGIN, Math.min(getBattleFieldHeight() - WALL_MARGIN, getY() + Math.cos(escapeAngle) * 120)));
        lastDestinationTime = getTime();
    }

    @Override
    public void onHitByBullet(HitByBulletEvent event) {
        if (getTime() - lastHitTime > 12) {
            destination = null;
            lastHitTime = getTime();
        }
    }

    private boolean isNearWall() {
        return getX() < WALL_MARGIN || getY() < WALL_MARGIN
                || getX() > getBattleFieldWidth() - WALL_MARGIN
                || getY() > getBattleFieldHeight() - WALL_MARGIN;
    }

    // Väljer mitten som mål för att komma bort från väggen
    private void recoverFromWall() {
        destination = new Point2D.Double(getBattleFieldWidth() / 2, getBattleFieldHeight() / 2);
        recoveryUntil = getTime() + 30;
        movementCheckpoint = new Point2D.Double(getX(), getY());
        checkpointTime = getTime();
    }

    private void moveAwayFromWall() {
        // Siktar körningen mot mitten även om en träff har nollställt destinationen
        double angle = Utils.normalRelativeAngle(Math.atan2(getBattleFieldWidth() / 2 - getX(),
                getBattleFieldHeight() / 2 - getY()) - getHeadingRadians());
        double direction = 1;
        if (Math.abs(angle) > Math.PI / 2) {
            angle = Utils.normalRelativeAngle(angle + Math.PI);
            direction = -1;
        }
        setTurnRightRadians(angle);
        setMaxVelocity(4);
        // Väntar med att köra tills vi har vänt åt rätt håll
        setAhead(Math.abs(angle) < 0.2 ? direction * 100 : 0);
    }

    private void checkMovement() {
        if (getTime() - checkpointTime < 16 || getTime() < recoveryUntil) {
            return;
        }
        if (movementCheckpoint.distance(getX(), getY()) < 8 && Math.abs(getDistanceRemaining()) > 30) {
            recoverFromWall();
        }
        movementCheckpoint = new Point2D.Double(getX(), getY());
        checkpointTime = getTime();
    }

    // Kollar hela kulans väg så en miss inte träffar en lagkamrat bakom fienden
    private boolean isFiringLaneClear(double targetDistance, double bulletSpeed) {
        String[] names = getTeammates();
        if (names == null) {
            return true;
        }
        for (String name : names) {
            if (deadTeammates.contains(name)) {
                continue;
            }
            EnemyInfo teammate = findRobot(teammates, name);
            if (teammate == null || getTime() - teammate.getLastSeen() > 8) {
                return false;
            }
            if (couldHitTeammate(teammate, targetDistance, bulletSpeed)) {
                return false;
            }
        }
        return true;
    }

    private boolean couldHitTeammate(EnemyInfo teammate, double targetDistance, double bulletSpeed) {
        double angle = getGunHeadingRadians();
        double x = getX();
        double y = getY();
        int turns = (int) Math.ceil(Math.hypot(getBattleFieldWidth(), getBattleFieldHeight()) / bulletSpeed) + 2;
        for (int tick = 1; tick <= turns; tick++) {
            double nextX = x + Math.sin(angle) * bulletSpeed;
            double nextY = y + Math.cos(angle) * bulletSpeed;
            double age = getTime() - teammate.getLastSeen() + tick + 1;
            // Tar höjd för hur långt lagkamraten kan hinna köra, även om den byter riktning
            double margin = 36 + Rules.MAX_VELOCITY * age;
            margin += tick * bulletSpeed * Math.atan2(14, Math.max(1, targetDistance));
            if (Line2D.ptSegDist(x, y, nextX, nextY, teammate.getX(), teammate.getY()) <= margin) {
                return true;
            }
            x = nextX;
            y = nextY;
            if (x < -36 || y < -36 || x > getBattleFieldWidth() + 36 || y > getBattleFieldHeight() + 36) {
                break;
            }
        }
        return false;
    }

    private void shareTarget() {
        if (targetName == null || getTime() % 20 != 0 || getTeammates() == null) {
            return;
        }
        try {
            broadcastMessage("TARGET " + targetName);
        } catch (IOException exception) {
            out.println("Kunde inte dela mål: " + exception.getMessage());
        }
    }

    @Override
    public void onMessageReceived(MessageEvent event) {
        if (isTeammate(event.getSender()) && event.getMessage() instanceof String) {
            String message = (String) event.getMessage();
            if (message.startsWith("TARGET ") && !isTeammate(message.substring(7))) {
                sharedTarget = message.substring(7);
                sharedTargetTime = getTime();
            }
        }
    }
}
