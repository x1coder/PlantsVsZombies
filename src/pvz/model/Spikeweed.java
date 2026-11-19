package pvz.model;

/** 地刺占一个地面格，僵尸经过时整格承受伤害。 */
public class Spikeweed extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=100, DAMAGE=20;
    public static final double COOLDOWN=7.5;
    private double cooldown;
    private boolean attacking;
    private double actionAge;
    private boolean damageApplied;
    private boolean secondDamageApplied;
    public double getActionAge(){return attacking?actionAge:-1;}

    public Spikeweed(int row,int col){this(row,col,300);}
    protected Spikeweed(int row,int col,int health){super(row,col,health);}
    @Override public String getName(){return "地刺";}
    @Override public PlantType getType(){return PlantType.SPIKEWEED;}
    public int getAttackDamage(){return DAMAGE;}
    @Override public boolean blocksZombies(){return isTransforming() && super.blocksZombies();}

    @Override public void update(double seconds,GameModel game){
        cooldown=Math.max(0,cooldown-seconds);
        advanceAttack(seconds,game);
        if(attacking || cooldown>0){return;}
        for(Zombie zombie:game.zombiesInRow(getRow())){
            if(canPrick(zombie)){
                // 先抬刺，再在0.25秒处伤害脚下目标；没人经过时保持原静止图。
                attacking=true;actionAge=0;damageApplied=false;secondDamageApplied=false;cooldown=1;
                game.recordEvent(GameEvent.SHOOT);
                return;
            }
        }
    }

    private boolean canPrick(Zombie zombie){
        return zombie.isAlive() && !zombie.isAirborne() && !zombie.isUnderground()
                && !(zombie instanceof Zomboni) && !(zombie instanceof CatapultZombie)
                && Math.abs(zombie.getX()-getX())<=GameConfig.CELL_WIDTH*.5;
    }

    private void advanceAttack(double seconds,GameModel game){
        if(!attacking){return;}
        actionAge+=seconds;
        if(!damageApplied && actionAge>=(this instanceof Spikerock?.31:.25)){
            damageApplied=true;
            prick(game);
        }
        if(this instanceof Spikerock && !secondDamageApplied && actionAge>=.67){secondDamageApplied=true;prick(game);}
        if(actionAge>=1){attacking=false;}
    }

    private void prick(GameModel game){
        boolean hit=false;
        for(Zombie zombie:game.zombiesInRow(getRow())){
            if(canPrick(zombie)){
                zombie.hitByFumes(getAttackDamage());
                hit=true;
            }
        }
        if(hit){game.recordEvent(GameEvent.HIT);}
    }

    @Override public void updateAmbient(double seconds,GameModel game){
        // 收尾只播放完已有动作，不给胜利画面重新启动攻击。
        if(attacking){actionAge+=seconds;if(actionAge>=1){attacking=false;}}
    }
}
