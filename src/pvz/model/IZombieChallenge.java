package pvz.model;

import java.io.Serializable;
import java.util.*;

/** 原版“我是僵尸”第一题：纸板阵地、三种僵尸、150阳光和五个脑子。战斗复用GameModel。 */
public final class IZombieChallenge implements Serializable {
    private static final long serialVersionUID=1L;
    public static final int PLANT_COLUMNS=4,INITIAL_SUN=150;
    public static final double BRAIN_X=-35,BRAIN_HEALTH=70;
    public enum Card {
        NORMAL("普通僵尸",50),BUCKET("铁桶僵尸",125),FOOTBALL("橄榄球僵尸",175);
        private final String name;private final int cost;
        Card(String name,int cost){this.name=name;this.cost=cost;}
        public String getName(){return name;}public int getCost(){return cost;}
        public Zombie create(int row,double x){return switch(this){case NORMAL->new NormalZombie(row,x,270);case BUCKET->new BucketheadZombie(row,x);case FOOTBALL->new FootballZombie(row,x);};}
    }
    private final Random random;
    private final double[] brains={70,70,70,70,70},biteSound=new double[5];
    private final IdentityHashMap<Plant,Integer> sunReleased=new IdentityHashMap<>();
    private Card selected;
    private boolean claimed;
    private String message="选择僵尸卡片，放到红线右侧，吃掉五个脑子！";
    IZombieChallenge(long seed){random=new Random(seed);}
    void populate(Plant[][] plants){
        plants[2][3]=new Sunflower(2,3);plants[3][3]=new Sunflower(3,3);
        ArrayList<Integer> cells=new ArrayList<>();for(int row=0;row<5;row++){for(int col=0;col<4;col++){if(plants[row][col]==null){cells.add(row*4+col);}}}Collections.shuffle(cells,random);
        ArrayList<PlantType> types=new ArrayList<>();for(int i=0;i<7;i++){types.add(PlantType.SUNFLOWER);}for(int i=0;i<3;i++){types.add(PlantType.SQUASH);}for(int i=0;i<6;i++){types.add(PlantType.PEASHOOTER);}for(int i=0;i<2;i++){types.add(PlantType.SNOW_PEA);}
        for(int i=0;i<cells.size();i++){int cell=cells.get(i);plants[cell/4][cell%4]=types.get(i).create(cell/4,cell%4);}
        for(Plant[] lane:plants){for(Plant p:lane){if(p==null){continue;}p.rescaleMaxHealth(300);if(p instanceof Sunflower){sunReleased.put(p,0);}}}
    }
    public Card getSelected(){return selected;}public String getMessage(){return message;}
    public boolean isClaimed(){return claimed;}public boolean claim(GameModel game){if(game.getState()!=GameState.WON || claimed){return false;}claimed=true;return true;}
    public int getBrainsEaten(){int count=0;for(double brain:brains){if(brain<=0){count++;}}return count;}
    public double getBrainHealth(int row){return brains[row];}
    public boolean select(Card card,GameModel game){if(game.getState()!=GameState.RUNNING){return false;}if(game.getSunshine()<card.cost){message="阳光不足，需要"+card.cost+"阳光。";return false;}selected=card;message=card.name+"：点击红线右侧的格子放置。";return true;}
    public void cancel(){selected=null;}
    public boolean deploy(GameModel game,int row,int col){
        if(game.getState()!=GameState.RUNNING || selected==null){return false;}
        if(row<0 || row>=5 || col<4 || col>=9){message="僵尸只能放在红线右侧。";return false;}
        if(!game.spendZombieSun(selected.cost)){message="阳光不足。";return false;}
        game.addZombie(selected.create(row,col*GameConfig.CELL_WIDTH+20));selected=null;game.recordEvent(GameEvent.PLANT);message="从向日葵获取更多阳光，突破每一条路线。";return true;
    }
    boolean eatBrain(Zombie zombie,double seconds,GameModel game){
        int row=zombie.getRow();if(brains[row]<=0 || zombie.getX()>BRAIN_X+zombie.getAttackReach() || !zombie.isEnemy()){return false;}
        double acting=zombie.eatBrainPose(seconds);brains[row]=Math.max(0,brains[row]-acting*100);biteSound[row]-=acting;
        if(brains[row]<=0){zombie.stopEating();game.recordEvent(GameEvent.PLANT_EATEN);message="已吃掉"+getBrainsEaten()+" / 5 个脑子！";}
        else if(biteSound[row]<=0){game.recordEvent(GameEvent.BRAIN_BITE);biteSound[row]=.3;}return true;
    }
    void releaseSun(GameModel game){
        for(var entry:sunReleased.entrySet()){
            Plant p=entry.getKey();int total=p.isAlive()?(int)((p.getMaxHealth()-p.getHealth())/40):8;
            for(int i=entry.getValue();i<total;i++){game.addIZombieSun(p,0);}entry.setValue(total);
        }
    }
    void finishTick(GameModel game){
        for(Zombie z:game.getZombies()){if(brains[z.getRow()]<=0 && z.getX()<-120){z.leaveIZombieField();}}
        if(getBrainsEaten()==5){game.finishIZombie(true);return;}if(game.liveZombiesUpTo(1)>0){return;}
        int funds=game.getSunshine();for(Sun sun:game.getSuns()){if(!sun.isExpired()){funds+=sun.getValue();}}for(SunPickup pickup:game.getSunPickups()){funds+=pickup.getValue();}
        if(funds<50 && game.getEffects().stream().noneMatch(VisualEffect::isZombieDeath)){message="没有可用僵尸和足够阳光，重新布置一次吧。";game.finishIZombie(false);}
    }
}
