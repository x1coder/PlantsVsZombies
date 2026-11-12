package pvz.model;
/** 按课程要求把坚果头护甲提高到坚果植物的4000，270本体另计。 */
public class WallNutZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double ARMOR=WallNut.HEALTH,HEALTH=270;
    private double armor=ARMOR;
    private boolean dropped;
    private int durabilityRevision=2;
    private void readObject(java.io.ObjectInputStream in)throws java.io.IOException,ClassNotFoundException{
        in.defaultReadObject();
        // 老存档保留已经受伤的比例，破壳后的僵尸不会重新长出坚果。
        if(durabilityRevision<2){armor=Math.min(ARMOR,armor*ARMOR/1100);durabilityRevision=2;}
    }
    public WallNutZombie(int row,double x){this(row,x,ARMOR);}
    protected WallNutZombie(int row,double x,double defense){super(row,x,HEALTH,NormalZombie.SPEED,NormalZombie.BITE_DAMAGE);armor=defense;}
    @Override public String getName(){return "坚果墙僵尸";}
    public double getArmor(){return armor;}
    protected double maximumArmor(){return ARMOR;}
    public int getNutStage(){double maximum=maximumArmor();return armor<=0?3:armor>maximum*2/3?0:armor>maximum/3?1:2;}
    @Override public boolean isArmLost(){return getHealth()<=HEALTH*2/3;}
    public boolean consumeNutBreak(){if(armor<=0 && !dropped){dropped=true;return true;}return false;}
    @Override public void takeDamage(double damage){
        if(damage<0){throw new IllegalArgumentException("伤害不能为负");}
        // 防具与身体分别扣血；一颗子弹击破防具后，多余伤害仍要传给父类身体。
        double absorbed=Math.min(armor,damage);armor-=absorbed;super.takeDamage(damage-absorbed);
    }
}
