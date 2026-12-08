package Grupp7;
import robocode.*;


public class PewPew extends TeamRobot {
    //Roboten vi följer
    private String trackEnemy = null;
    //Hur många varv av scanner där vi inte har sett målet
    private int noScan = 0;
    //Hur många gånger PewPew blivit träffad av fiende
    private int hitCount = 0;

    public void run() {
        //Body, gun och radar gör sig individuellt
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForRobotTurn(true);
        setAdjustRadarForGunTurn(true);

        while (true) {
            avoidWall();
            if (trackEnemy == null) {
                setTurnRadarRight(Double.POSITIVE_INFINITY);
                turnRight(90);//letar efter mål
            } else {
                noScan++;
                if (noScan > 5) { //Om den inte hittat målet på 5 försök så letar den efter nytt
                    trackEnemy = null;
                }
                execute();
            }
        }
    }

    //True om roboten är inom marginalen för väggen
    public boolean isNearWall(double margin) {
        return getX() < margin
                || getY() < margin
                || getX() > getBattleFieldWidth() - margin
                || getY() > getBattleFieldHeight() - margin;
    }

    //Vänder sig ifrån väggen om den är inom 40px
    public void avoidWall() {
        if (isNearWall(40)) {
            turnRight(90);
            ahead(80);
        }

    }



    //Vrider kanon mot mål
    public void aimGun(double bearing) {
        setTurnGunRight(Math.IEEEremainder(getHeading() + bearing - getGunHeading(), 360));
        //Vinkel till fienden minus kanonens riktning = hur mycket kanonen ska vridas
        //IEEEremainder gör så att den vrids den korta vägen (350 blir -10)
    }
    //Håller radarn låst på fienden
    public void lockRadar(double bearing) {
        //Gånger 2 gör att radarn svänger lite förbi fienden och ser den varje tick
        setTurnRadarRight(2 * Math.IEEEremainder(getHeading() + bearing - getRadarHeading(), 360));
    }

    //Väljer vilken typ av skott som ska användas och ser till att energy inte töms
    public double fireMode(double distance) {
        if (getEnergy() < 5) {
            return 0.6; // Skjuter lättare skott när energi är låg för att inte bli disabled
        }
        if (distance < 100) {
            return 3;
        }
        return 1;
    }

    //ökar farten om vi är nära och kör mot mål
    public double ramSpeed(double distance) {
        if (distance < 200) {
            return 8;
        }
        return 5;
    }

    //Scannar efter mål att följa
    public void onScannedRobot(ScannedRobotEvent e) {
        if (isTeammate(e.getName())) { //Skjuter inte på polare
            return;
        }
        if (trackEnemy == null) {
            trackEnemy = e.getName();  //Börjar följa en fiende
        }
        if (!e.getName().equals(trackEnemy)) { //Ignorerar fiender om inte namnet är det vi följer
            return;
        }
        noScan = 0;
        lockRadar(e.getBearing()); //Radarn följer målet
        aimGun(e.getBearing());    //Kanonen siktar på målet
        if (Math.abs(getGunTurnRemaining()) < 10) { //Skjuter bara när kanonen nästan pekar på målet
            setFire(fireMode(e.getDistance()));
        }
        if (hitCount < 3) { //Efter 3 träffar så kör vi i full fart. Bestäms i onHitByBullet
            setMaxVelocity((ramSpeed(e.getDistance())));
        }
        setAhead(100);
        if (!isNearWall(40)) { //Nära väggen låter vi avoidWall styra
            setTurnRight(e.getBearing());              //Body vänder mot målet
        }
    }

    public void onHitByBullet(HitByBulletEvent e) {
        if (isTeammate(e.getName())){
            return;
        }
        hitCount++;
        if (hitCount>=3) {
            setMaxVelocity(8); //Efter att ha blivit träffad 3 gånger så kör den i maxfart
        }
        }

    public void onHitRobot(HitRobotEvent e) {
        if (isTeammate(e.getName())) { //Inte bråka med polarn
            back(40);
            turnLeft(90);
        } else {
            trackEnemy = e.getName(); //Följer fienden vi kört in i
            noScan = 0;
            lockRadar(e.getBearing());
            aimGun(e.getBearing());
            setAhead(50);

        }
    }

    public void onHitWall(HitWallEvent e) {
        back(50);
        avoidWall();
    }

    public void onRobotDeath (RobotDeathEvent e) {
        if (e.getName().equals(trackEnemy)) {
            trackEnemy = null;
        }
    }
}
