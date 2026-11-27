package pvz.model;

import java.util.Properties;

/** 从原车身图集连接点换算车头、前轮与爆炸中心，各地图沿用同一套部件坐标。 */
public final class VehicleGeometry {
    public static final double TIRE_DELAY=2.8;
    private static final Properties DATA=new Properties();
    static{try(var in=VehicleGeometry.class.getResourceAsStream("/graphics/VehicleDeaths/vehicles.properties")){if(in!=null){DATA.load(in);}}catch(java.io.IOException e){System.err.println("车辆连接点不可用");}}
    private VehicleGeometry(){ }
    private static double number(String type,String name,double fallback){return Double.parseDouble(DATA.getProperty(type+"."+name,""+fallback));}
    public static String type(Zombie z){return z instanceof CatapultZombie?"catapult":"zamboni";}
    public static double front(Zombie z,GameModel g){return number(type(z),"front.x",-65)*scale(z,g);}
    public static double tire(Zombie z,GameModel g){return number(type(z),"tire.x",-48)*scale(z,g);}
    public static double width(Zombie z,GameModel g){return number(type(z),"crush.width",35)*scale(z,g);}
    private static double scale(Zombie z,GameModel g){return ActorGeometry.zombieSize(z)*(g.isRoof()?ActorGeometry.ROOF_ZOMBIE_SCALE*GameConfig.CELL_WIDTH/(double)PlantPlacement.ROOF_CELL_WIDTH:ActorGeometry.ZOMBIE_SCALE*g.actorWidthScale());}
    public static ActorGeometry.Offset explosion(String type){return new ActorGeometry.Offset(number(type,"explosion.x",0),number(type,"explosion.y",-48));}
}
