package pvz.model;

/** 橄榄球头盔先承受1400伤害，身体270；破盔后仍然快速前进。 */
public class FootballZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double ARMOR=1400,HEALTH=270,SPEED=32;
    private double armor=ARMOR;
    private double maximumArmor=ARMOR;
    private boolean helmetDropped;
    public FootballZombie(int row,double x){super(row,x,HEALTH,SPEED,NormalZombie.BITE_DAMAGE);}
    protected FootballZombie(int row,double x,double multiplier){
        super(row,x,HEALTH*multiplier,SPEED,NormalZombie.BITE_DAMAGE);armor=ARMOR*multiplier;maximumArmor=armor;
    }
    @Override public String getName(){return "橄榄球僵尸";}
    @Override protected String movementProfile(){return "football";}
    public double getArmor(){return armor;}
    void stripHelmet(){armor=0;helmetDropped=true;}
    public double getMaximumArmor(){return maximumArmor>0?maximumArmor:ARMOR;}
    public int getHelmetStage(){return armor<=0?3:armor<getMaximumArmor()/3?2:armor<getMaximumArmor()*2/3?1:0;}
    @Override public boolean isArmLost(){return getHealth()<=getMaxHealth()*2/3;}
    @Override public void takeDamage(double damage){
        if(damage<0){throw new IllegalArgumentException("伤害不能为负数");}
        double absorbed=Math.min(armor,damage);armor-=absorbed;super.takeDamage(damage-absorbed);
    }
    public boolean consumeHelmetDrop(){if(armor<=0 && !helmetDropped){helmetDropped=true;return true;}return false;}
}
