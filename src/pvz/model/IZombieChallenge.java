package pvz.model;

import java.io.Serializable;
import java.util.*;

/** 我是僵尸1.0、2.0与3.0混编题，卡片、纸板阵地和脑子规则封装于此，战斗共用GameModel。 */
public final class IZombieChallenge implements Serializable {
    private static final long serialVersionUID=1L;
    public static final int PLANT_COLUMNS=4,INITIAL_SUN=150;
    public static final double BRAIN_X=-35,BRAIN_HEALTH=70;
    public enum Card {
        NORMAL("普通僵尸",50),BUCKET("铁桶僵尸",125),FOOTBALL("橄榄球僵尸",175),
        CONE("路障僵尸",75),POLE("撑杆跳僵尸",75),DOOR("铁门僵尸",100),LADDER("扶梯僵尸",150),JACK("小丑僵尸",125),PAPER("读报僵尸",75),POGO("跳跳僵尸",200),DANCER("舞王僵尸",350),GARGANTUAR("伽刚特尔",300);
        private final String name;private final int cost;
        Card(String name,int cost){this.name=name;this.cost=cost;}
        public String getName(){return name;}public int getCost(){return cost;}
        public Zombie create(int row,double x){return switch(this){case NORMAL->new NormalZombie(row,x,270);case BUCKET->new BucketheadZombie(row,x);case FOOTBALL->new FootballZombie(row,x);case CONE->new ConeheadZombie(row,x);case POLE->new PoleVaultingZombie(row,x);
            case DOOR->new ScreenDoorZombie(row,x);case LADDER->new LadderZombie(row,x);case JACK->new JackInTheBoxZombie(row,x);case PAPER->new NewspaperZombie(row,x);case POGO->new PogoZombie(row,x);case DANCER->new DancingZombie(row,x);case GARGANTUAR->new GargantuarZombie(row,x);};}
    }
    private static final List<Card> BASIC_CARDS=List.of(Card.NORMAL,Card.BUCKET,Card.FOOTBALL),ADVANCED_CARDS=List.of(Card.NORMAL,Card.BUCKET,Card.FOOTBALL,Card.CONE,Card.POLE,Card.DOOR,Card.LADDER,Card.JACK),EXPERT_CARDS=List.of(Card.values());
    private static final Set<PlantType> REAR_DEFENDERS=EnumSet.of(PlantType.TALL_NUT,PlantType.MELON_PULT,PlantType.WINTER_MELON,
            PlantType.GATLING_PEA,PlantType.GLOOM_SHROOM,PlantType.THREEPEATER,PlantType.STARFRUIT,PlantType.CHOMPER);
    private final int version;
    /** 旧存档没有version字段，默认仍是基础题。 */
    public int version(){return version>=1 && version<=3?version:1;}
    public String name(){return version()==1?"我是僵尸":"我是僵尸"+version()+".0";}
    public int initialSun(){return version()==3?300:INITIAL_SUN;}
    public int plantColumns(){return version()==3?6:version()==2?5:PLANT_COLUMNS;}
    public List<Card> cards(){return version()==3?EXPERT_CARDS:version()==2?ADVANCED_CARDS:BASIC_CARDS;}
    private final Random random;
    private final double[] brains={70,70,70,70,70},biteSound=new double[5];
    private final IdentityHashMap<Plant,Integer> sunReleased=new IdentityHashMap<>();
    private Card selected;
    private boolean claimed;
    private String message="选择僵尸卡片，放到红线右侧，吃掉五个脑子！";
    IZombieChallenge(long seed){this(seed,1);}
    IZombieChallenge(long seed,int version){if(version<1 || version>3){throw new IllegalArgumentException("我是僵尸版本必须为1、2或3");}this.version=version;random=new Random(seed);}
    void populate(Plant[][] plants){
        int columns=plantColumns();
        // 基础/2.0保留原两株前沿目标；3.0每路前两株为向日葵，后排随机且明显更强。
        if(version()==3){for(int r=0;r<5;r++){for(int col=4;col<6;col++){plants[r][col]=new Sunflower(r,col);}}}else{int first=version()==2?1:2;plants[first][columns-1]=new Sunflower(first,columns-1);plants[3][columns-1]=new Sunflower(3,columns-1);}
        ArrayList<Integer> cells=new ArrayList<>();for(int row=0;row<5;row++){for(int col=0;col<columns;col++){if(plants[row][col]==null){cells.add(row*columns+col);}}}Collections.shuffle(cells,random);
        ArrayList<PlantType> types=new ArrayList<>();
        if(version()==3){
            // 六列混编更厚阵地；每路保留两株前沿向日葵，新增克制关系全部来自公共植物。
            types.addAll(Collections.nCopies(4,PlantType.SUNFLOWER));
            types.addAll(List.of(PlantType.PEASHOOTER,PlantType.SNOW_PEA,PlantType.SQUASH,PlantType.REPEATER,
                    PlantType.WALL_NUT,PlantType.MAGNET_SHROOM,PlantType.SPLIT_PEA,PlantType.CACTUS,
                    PlantType.TALL_NUT,PlantType.MELON_PULT,PlantType.WINTER_MELON,PlantType.GATLING_PEA,
                    PlantType.GLOOM_SHROOM,PlantType.THREEPEATER,PlantType.STARFRUIT,PlantType.CHOMPER));
        }else if(version()==2){
            types.addAll(Collections.nCopies(8,PlantType.SUNFLOWER));types.addAll(Collections.nCopies(3,PlantType.PEASHOOTER));
            types.addAll(Collections.nCopies(2,PlantType.SNOW_PEA));types.addAll(Collections.nCopies(2,PlantType.SQUASH));types.addAll(Collections.nCopies(2,PlantType.REPEATER));
            types.addAll(List.of(PlantType.WALL_NUT,PlantType.MAGNET_SHROOM,PlantType.KERNEL_PULT,PlantType.FUME_SHROOM,PlantType.SPLIT_PEA,PlantType.CACTUS));
        }else{
            types.addAll(Collections.nCopies(7,PlantType.SUNFLOWER));types.addAll(Collections.nCopies(3,PlantType.SQUASH));
            types.addAll(Collections.nCopies(6,PlantType.PEASHOOTER));types.addAll(Collections.nCopies(2,PlantType.SNOW_PEA));
        }
        // 后排随机安排强力防守，避免忧郁菇直接贴住前沿，开局无法获取资源。
        if(version()==3){types.sort(Comparator.comparingInt(type->REAR_DEFENDERS.contains(type)?0:1));}
        for(PlantType type:types){int index=0;if(version()==3 && REAR_DEFENDERS.contains(type)){while(cells.get(index)%columns>=3){index++;}}
            int cell=cells.remove(index);plants[cell/columns][cell%columns]=type.create(cell/columns,cell%columns);
        }
        for(Plant[] lane:plants){for(Plant p:lane){if(p==null){continue;}
            // 纸板攻击植物仍为300生命；2.0坚果保留阻挡耐久，撑杆和扶梯有实际用途。
            if(!(p instanceof WallNut) && !(p instanceof TallNut)){p.rescaleMaxHealth(300);}if(p instanceof Sunflower){sunReleased.put(p,0);}
        }}
    }
    public Card getSelected(){return selected;}public String getMessage(){return message;}
    public boolean isClaimed(){return claimed;}public boolean claim(GameModel game){return !claimed && game.collectPuzzleReward();}
    void markClaimed(){claimed=true;}
    public int getBrainsEaten(){int count=0;for(double brain:brains){if(brain<=0){count++;}}return count;}
    public double getBrainHealth(int row){return brains[row];}
    public boolean select(Card card,GameModel game){if(game.getState()!=GameState.RUNNING){return false;}if(card==null || !cards().contains(card)){message="这个版本没有这张僵尸卡。";return false;}if(game.getSunshine()<card.cost){message="阳光不足，需要"+card.cost+"阳光。";return false;}selected=card;message=card.name+"：点击红线右侧的格子放置。";return true;}
    public void cancel(){selected=null;}
    public boolean deploy(GameModel game,int row,int col){
        if(game.getState()!=GameState.RUNNING || selected==null){return false;}
        if(row<0 || row>=5 || col<plantColumns() || col>=9){message="僵尸只能放在红线右侧。";return false;}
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
