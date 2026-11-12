package pvz.model;
/** 生存第5天起：头盔和本体都为普通橄榄球的4倍，保留跑步、断臂与啃食。 */
public final class BlackFootballZombie extends FootballZombie {
    private static final long serialVersionUID=1L;
    public BlackFootballZombie(int row,double x){super(row,x,4);}
    @Override public String getName(){return "黑橄榄球僵尸";}
}
