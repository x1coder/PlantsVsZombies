package pvz.model;

/** 地刺的紫卡升级：生命与每次伤害翻倍，每轮扎两次，可承受十八次重击。 */
public final class Spikerock extends Spikeweed {
    private static final long serialVersionUID=1L;
    public static final int HEALTH=900, DAMAGE=40, HEAVY_DAMAGE=50;
    public static final int HEAVY_HITS=HEALTH/HEAVY_DAMAGE, STAGE_HITS=HEAVY_HITS/3;
    private int heavyHits;
    public Spikerock(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "地刺王";}
    @Override public PlantType getType(){return PlantType.SPIKEROCK;}
    @Override public int getAttackDamage(){return DAMAGE;}
    public int getDamageStage(){return Math.min(2,heavyHits/STAGE_HITS);}
    public void absorbHeavyHit(){heavyHits++;takeDamage(HEAVY_DAMAGE);}
    private void readObject(java.io.ObjectInputStream input)throws java.io.IOException,ClassNotFoundException{
        input.defaultReadObject();
        // 旧版为450生命、每三击换外观，按比例迁移生命和重击记录，保留受损阶段。
        heavyHits=(int)Math.round(heavyHits*rescaleMaxHealth(HEALTH));
    }
}
