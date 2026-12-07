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
        while (true){
        avoidWall();
        if (trackEnemy == null) {
            turnRight (45); //Snurrar för att hitta mål
        }else{
            ahead(30); //Kör frammåt
            noScan++;
            if (noScan > 6) { //Om den inte hittat målet på 6 försök så letar den efter nytt
                trackEnemy = null;
            }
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

    //Vänder sig ifrån väggen om den är inom 60px
    public void avoidWall(){
        if (isNearWall(60)){
            turnRight(90);
            IO.println("Undvek väggen");
        }

    }

        //Väljer vilken typ av skott som ska användas och ser till att energy inte töms
    public double fireMode (double distance){
        if (getEnergy()<10){
            return 0.6; // Skjuter lättare skott när energi är låg för att inte bli disabled
        }
        if (distance < 100){
            return 3;
        }
        return 1;
    }

    //Scannar efter mål att följa
    public void onScannedRobot (ScannedRobotEvent e) {
        if (isTeammate(e.getName())) { //Skjuter inte på polare
            return;
        }
        if (trackEnemy == null) {
            trackEnemy = e.getName();  //Börjar följa en fiende
            IO.println("Följer " + trackEnemy);
        }
        if (!e.getName().equals(trackEnemy)) { //Ignorerar fiender om inte namnet är det vi följer
            return;
        }
        noScan = 0;
        //Gun och Radar följer Body så allt snurrar i ett
        turnRight(e.getBearing());
        fire(fireMode(e.getDistance()));
        ahead (30);
        if(Math.random() < 0.5){ //50% chans att den svänger höger eller vänster
            IO.println("Höger");
         turnRight(20);
        } else {
            IO.println("Vänster");
            turnLeft(20);
        }
        avoidWall();

    }

    public void onHitByBullet(HitByBulletEvent e) {
        if (hitCount >= 3) { //Byter mål om vi blir träffade mer än 3 gånger
            trackEnemy = e.getName();
            noScan = 0;
            hitCount = 0;
            turnRight(e.getBearing()); //Vänder robot mot nytt mål
            IO.println("Träffad av " + trackEnemy + " byter mål");
        }
    }

    public void onHitRobot(HitRobotEvent e){
        IO.println("Rammade " + e.getName());
        if (isTeammate(e.getName())){ //Inte bråka med polarn
            back(40);
            turnLeft(90);
        }else{
            trackEnemy = e.getName(); //Följer fienden vi kört in i
            turnRight(e.getBearing()); //Vänder allt emot fienden
            fire(3);
            }
        }

    public void onHitWall (HitWallEvent e){
        back(30);
        IO.println("Körde in i väggen");
        avoidWall();
    }

 }
