package pvz.model;
/** 用户指定的生存强化变种：报纸三倍、本体十倍；继承原读报的盾牌与破报愤怒。 */
public final class RedEyeNewspaperZombie extends NewspaperZombie {
    private static final long serialVersionUID=1L;
    public RedEyeNewspaperZombie(int row,double x){super(row,x,HEALTH*10,PAPER*3);}
    @Override public String getName(){return "红眼读报僵尸";}
    @Override public double getMaxPaper(){return PAPER*3;}
}
