package pvz.model;

/** 一次性吹风植物：半秒后吹走全场气球，持续吹风后自行消失。 */
public final class Blover extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=100;
    public static final double COOLDOWN=7.5, BLOW_AT=.5, LIFETIME=2.5, CLEAR_FOG_SECONDS=40;
    private double age;
    private boolean blown;
    public Blover(int row,int col){super(row,col,300);}
    @Override public String getName(){return "三叶草";}
    @Override public PlantType getType(){return PlantType.BLOVER;}
    public double getAge(){return age;}
    @Override public void update(double seconds,GameModel game){
        age+=seconds;
        if(!blown && age>=BLOW_AT){blown=true;game.blowAwayBalloons();}
        if(age>=LIFETIME){takeDamage(getHealth());}
    }
    @Override public void updateAmbient(double seconds,GameModel game){update(seconds,game);}
}
