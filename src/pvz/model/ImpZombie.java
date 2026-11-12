package pvz.model;
/** 巨人投出的小鬼：空中越过植物，落地后恢复独立移动与啃食。 */
public final class ImpZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=270,LAND_SECONDS=.25;
    private double startX,endX,flightSeconds,flightAge,landAge,startAltitude;
    private boolean flying,landing;
    public ImpZombie(int row,double x){super(row,x,HEALTH,13,NormalZombie.BITE_DAMAGE);}
    public static ImpZombie thrown(GargantuarZombie source,double targetX){
        ImpZombie imp=new ImpZombie(source.getRow(),source.getX()+ActorGeometry.impReleaseX());imp.startAltitude=ActorGeometry.impReleaseAltitude();imp.startX=imp.getX();imp.endX=Math.min(imp.startX-40,targetX);
        imp.flightSeconds=Math.max(.65,Math.min(1.8,(imp.startX-imp.endX)/300));imp.flying=true;imp.inheritChill(source);return imp;
    }
    @Override public String getName(){return "小鬼僵尸";}
    @Override protected String movementProfile(){return "imp";}
    @Override public double getProjectileRadius(){return 17;}
    @Override public double getAttackReach(){return 38;}
    @Override public boolean isArmLost(){return getHealth()<=HEALTH*2/3;}
    @Override public boolean isAirborne(){return flying;}
    public boolean isLanding(){return landing;}
    public double getFlightProgress(){return flightSeconds<=0?0:Math.min(1,flightAge/flightSeconds);}
    public double getLandProgress(){return Math.min(.999999,landAge/LAND_SECONDS);}
    public double getAltitude(){double p=getFlightProgress();return flying?(startAltitude==0?88:startAltitude)*(1-p)+4*125*p*(1-p):0;}
    @Override public void update(double seconds,GameModel game){
        if(flying){advanceChill(seconds);flightAge+=seconds;setX(startX+(endX-startX)*getFlightProgress());if(flightAge>=flightSeconds){flying=false;landing=true;landAge=0;}return;}
        if(landing){landAge+=advanceChill(seconds);if(landAge>=LAND_SECONDS){landing=false;}return;}super.update(seconds,game);
    }
}
