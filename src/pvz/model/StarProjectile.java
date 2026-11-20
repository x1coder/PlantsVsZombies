package pvz.model;

/** 五角星按原版30度斜向飞行，扫过整段路径找最近碰撞，低帧率也不会穿过僵尸。 */
public final class StarProjectile implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private static final double SPEED=300;
    private static final double[][] DIRECTIONS={{-1,0},{0,1},{0,-1},{Math.cos(Math.PI/6),.5},{Math.cos(Math.PI/6),-.5}};
    private double x,y,age;
    private final double vx,vy;
    private boolean finished;
    StarProjectile(Starfruit plant,int direction,GameModel game){
        x=game.plantVisualX(plant.getType(),plant.getRow(),plant.getCol());
        y=(plant.getRow()+.5)*GameConfig.CELL_HEIGHT+game.plantVisualOffset(plant.getType(),plant.getRow(),plant.getCol())+4;
        vx=DIRECTIONS[direction][0]*SPEED;vy=DIRECTIONS[direction][1]*SPEED;
    }
    public double getX(){return x;}public double getY(){return y;}
    public boolean isFinished(){return finished;}
    public double getAngle(){return age*4;}
    static boolean hasTarget(Starfruit plant,GameModel game){
        for(int i=0;i<5;i++){
            StarProjectile ray=new StarProjectile(plant,i,game);
            for(Zombie zombie:game.getZombies()){
                if(canHit(zombie) && intersection(ray.x,ray.y,ray.vx*5,ray.vy*5,zombie,game)<=1){return true;}
            }
        }return false;
    }
    private static boolean canHit(Zombie zombie){return zombie.isEnemy() && !zombie.isAirborne() && !zombie.isUnderground() && zombie.canBeHitByStraightShot();}
    private static double intersection(double x,double y,double dx,double dy,Zombie zombie,GameModel game){
        double min=0,max=1;
        double ground=game.zombieVisualBaseline(zombie.getRow());
        double height=zombie instanceof GargantuarZombie?165:zombie instanceof ImpZombie?70:95;
        for(int axis=0;axis<2;axis++){
            double origin=axis==0?x:y,delta=axis==0?dx:dy;
            double low=axis==0?zombie.getX()-zombie.getProjectileRadius()-5:ground-height;
            double high=axis==0?zombie.getX()+zombie.getProjectileRadius()+5:ground-4;
            if(Math.abs(delta)<1e-9){if(origin<low || origin>high){return Double.POSITIVE_INFINITY;}}
            else{
                double first=(low-origin)/delta,last=(high-origin)/delta;
                min=Math.max(min,Math.min(first,last));max=Math.min(max,Math.max(first,last));
                if(min>max){return Double.POSITIVE_INFINITY;}
            }
        }return min;
    }
    void update(double seconds,GameModel game){
        double dx=vx*seconds,dy=vy*seconds,best=Double.POSITIVE_INFINITY;Zombie target=null;
        int first=Math.max(0,(int)(Math.min(y,y+dy)/GameConfig.CELL_HEIGHT)-1);
        int last=Math.min(game.getBoardRows()-1,(int)(Math.max(y,y+dy)/GameConfig.CELL_HEIGHT)+2);
        for(int row=first;row<=last;row++){for(Zombie zombie:game.zombiesInRow(row)){
            if(!canHit(zombie)){continue;}double at=intersection(x,y,dx,dy,zombie,game);
            if(at<best){best=at;target=zombie;}
        }}
        if(target!=null){
            boolean metal=target instanceof BucketheadZombie bucket && bucket.getArmor()>0
                    || target instanceof LadderZombie ladder && ladder.hasLadder()
                    || target instanceof DiggerZombie digger && digger.getArmor()>0
                    || vx>=0 && target instanceof ScreenDoorZombie door && door.getShield()>0;
            boolean plastic=target instanceof ConeheadZombie cone && cone.getArmor()>0
                    || target instanceof FootballZombie football && football.getArmor()>0;
            boolean paper=vx>=0 && target instanceof NewspaperZombie newspaper && newspaper.getPaper()>0;
            // 向左的星星从背面击中，绕过铁门/报纸，头盔仍能吸收伤害。
            if(vx<0){target.hitByLobbed(20,false);}else{target.hitByProjectile(20,false);}
            game.recordEvent(target instanceof Zomboni || target instanceof CatapultZombie?GameEvent.VEHICLE_HIT:
                    metal?GameEvent.METAL_HIT:plastic?GameEvent.PLASTIC_HIT:paper?GameEvent.PAPER_HIT:GameEvent.HIT);finished=true;
        }
        x+=dx;y+=dy;age+=seconds;
        if(age>5 || x<-100 || x>GameConfig.LAWN_WIDTH+100 || y<-100 || y>game.getBoardHeight()+100){finished=true;}
    }
}
