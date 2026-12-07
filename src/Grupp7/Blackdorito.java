package Grupp7;

import robocode.HitByBulletEvent;
import robocode.HitWallEvent;
import robocode.TeamRobot;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;
import java.awt.Color;

public class Blackdorito extends TeamRobot {


    @Override
    public void run() {
        setColors(Color.BLACK, Color.BLACK, Color.BLACK);


        setTurnRadarRight(Double.POSITIVE_INFINITY);
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        setAdjustRadarForRobotTurn(true);

        //rörelse//
        setAhead(100);

        boolean movingForward = true;

        setAhead(100);

        //startar radarn//
        setTurnRadarRightRadians(Double.POSITIVE_INFINITY);

        while (true) {

            //byter riktning när roboten har åkt klart//
            if (getDistanceRemaining() == 0) {

                if (movingForward) {
                    setBack(100);
                    movingForward = false;
                } else {
                    setAhead(100);
                    movingForward = true;
                }
            }

            //startar sökningen igen när radarn slutat rotera//
            if (getRadarTurnRemaining() == 0) {
                setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
            }

            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {

        //håller scannern mot fienden som den har hittat//
        setTurnRadarRightRadians(
                2 * Utils.normalRelativeAngle(
                        e.getBearingRadians()
                                + getHeadingRadians()
                                - getRadarHeadingRadians()
                )
        );

        //siktar inte och skjuter inte mot teammates//
        if (isTeammate(e.getName())) {
            return;
        }

        //räknar ut distans till fienden//
        double gunTurn =
                e.getBearingRadians()
                        + getHeadingRadians()
                        - getGunHeadingRadians();

        //riktar pistolen mot fienden//
        setTurnGunRightRadians(Utils.normalRelativeAngle(gunTurn));

        //väljer pistol baserat på distans//
        int power;

        if (e.getDistance() < 200) {
            power = 3;
        } else if (e.getDistance() < 500) {
            power = 2;
        } else {
            power = 1;
        }

        //skjuter när pistolen är riktad mot fiende om gradern är 5-0. Math.abs som ser till att den inte går till negativ value och stannar på 0//
        if (Math.abs(getGunTurnRemaining()) < 5) {
            setFire(power);
        }
    }


    //beteende när den åker in i väggen//
    @Override
    public void onHitWall(HitWallEvent e)
    {
        if (getHeading() >= 90 && getHeading() <= 270) {
            ahead(50);
        }
        else {
            back(50);
        }

        turnRight(90);
    }



    //beteende när den blir träffad av en kula//
    @Override
    public void onHitByBullet(HitByBulletEvent e)
    {
        back(10);
    }
}
