package pvz.model;
/** 小丑摇盒行走，随机倒计时后开盒；在爆炸前被击败就不会炸掉植物。 */
public final class JackInTheBoxZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=500,SPEED=32,POP_SECONDS=1.1;
    private double fuse,openingAge=-1;
    private boolean surprised,exploded,boxLost;
    public JackInTheBoxZombie(int row,double x){this(row,x,19);}
    public JackInTheBoxZombie(int row,double x,double fuse){super(row,x,HEALTH,SPEED,NormalZombie.BITE_DAMAGE);this.fuse=fuse;}
    @Override public String getName(){return "小丑僵尸";}
    @Override protected String movementProfile(){return "jack";}
    @Override public boolean isArmLost(){return getHealth()<=HEALTH*2/3;}
    public boolean isOpening(){return openingAge>=0;}
    public boolean hasBox(){return !boxLost;}
    @Override public double getSpeed(){return boxLost?NormalZombie.SPEED:SPEED;}
    void stripBox(){boxLost=true;}
    public double getOpeningProgress(){return Math.min(.999999,Math.max(0,openingAge)/(16.0/28));}
    public double getFuse(){return fuse;}
    public boolean hasExploded(){return exploded;}
    @Override public void update(double seconds,GameModel game){
        if(boxLost){super.update(seconds,game);return;}
        if(isOpening()){
            openingAge+=advanceChill(seconds);stopEating();
            if(!surprised && openingAge>=.3){surprised=true;game.recordEvent(GameEvent.JACK_SURPRISE);}
            if(openingAge>=POP_SECONDS && !exploded){exploded=true;game.explodeJack(this);devour();}return;
        }
        fuse-=seconds;if(fuse<=0){openingAge=0;stopEating();game.recordEvent(GameEvent.JACK_POP);return;}super.update(seconds,game);
    }
}
