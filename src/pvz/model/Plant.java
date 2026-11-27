package pvz.model;

/** 植物基类：封装所有植物共有的格子坐标和生命值。 */
public abstract class Plant implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final int row;
    private final int col;
    private double maxHealth;
    private double health;
    private double animationTime;
    private boolean awakeByCoffee;
    private CoffeeBean coffee;
    private boolean carried,grabbedByBungee;
    public final boolean isCarried(){return carried;}
    final void setCarried(boolean value){carried=value;}
    public final boolean isHeldByBungee(){return grabbedByBungee || carried;}
    final void setGrabbedByBungee(boolean value){grabbedByBungee=value;}
    public boolean isOffGround(){return carried;}
    public boolean blocksZombies(){return !isOffGround();}
    private Imitater imitation;
    private boolean imitated;
    public final boolean isTransforming(){return imitation!=null;}
    public final boolean isImitated(){return imitated;}
    public final Imitater getImitation(){return imitation;}
    final void imitate(){imitation=new Imitater(row,col,getType());imitated=true;}
    /** 返回true时本帧仍在变身；目标植物的攻击、地雷准备和咖啡计时都尚未开始。 */
    final boolean updateImitation(double seconds,GameModel game){
        if(imitation==null){return false;}
        imitation.update(seconds,game);
        if(imitation.getAnimationTime()>=Imitater.TRANSFORM_SECONDS){
            imitation=null;shouldSleep(game);game.recordEvent(game.isWaterRow(row)?GameEvent.PLANT_WATER:GameEvent.IMITATER_MORPH);
            if(getType()==PlantType.CHERRY_BOMB || getType()==PlantType.JALAPENO){game.recordEvent(GameEvent.BOMB_ARM);}
            if(getType()==PlantType.GRAVE_BUSTER){game.recordEvent(GameEvent.GRAVE_CHOMP);}
            if(getType()==PlantType.PLANTERN){game.recordEvent(GameEvent.PLANTERN);}
        }
        return true;
    }

    protected Plant(int row, int col, double maxHealth) {
        this.row = row;
        this.col = col;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    public final int getRow() { return row; }
    public final int getCol() { return col; }
    public final double getX() { return (col + 0.5) * GameConfig.CELL_WIDTH; }
    public int getColumnSpan(){return 1;}
    /** 大型两格植物从右侧接触啃食；左格仍是保存与更新的唯一锚点。 */
    public final double getContactX(){return getX()+(getColumnSpan()-1)*GameConfig.CELL_WIDTH;}
    public final double getHealth() { return imitation==null?health:imitation.getHealth(); }
    public final double getMaxHealth() { return imitation==null?maxHealth:imitation.getMaxHealth(); }
    /** 数值调整后读取旧存档时，保持已损失的生命比例，不给受伤植物直接回满血。 */
    protected final double rescaleMaxHealth(double value){
        if(value<=0){throw new IllegalArgumentException("最大生命必须大于零");}
        double ratio=value/maxHealth;health=Math.min(value,health*ratio);maxHealth=value;return ratio;
    }
    public final boolean isAlive() { return getHealth() > 0; }
    /** 受伤且仍在格子里的植物可用同种卡牌换新；变身、离地和被蹦极抓住时不能换。 */
    public final boolean canReplace(){return isAlive() && getHealth()<getMaxHealth() && !isTransforming() && !isOffGround() && !isHeldByBungee();}
    /** 从本株种下时开始计时，后来种下的植物不会追随全场统一相位。 */
    public final double getAnimationTime() { return animationTime; }
    public final void advanceAnimation(double seconds) { animationTime += seconds; }
    /** 胜利后收尾动作；一次性武器可完成动作，资源植物不再生产。 */
    public void updateAmbient(double seconds, GameModel game) { }
    /** 返回true表示植物自行处理（例如樱桃不被碾压、成熟地雷引爆），否则留下压扁残影。 */
    public boolean onDriveOver(GameModel game){return false;}
    /** 点火或蓄力中的一次性植物能完成效果。休眠的蘑菇和未完成变身的模仿者仍可被攻击。 */
    final boolean protectsFuse(GameModel game){
        return !isTransforming() && switch(getType()){
            case CHERRY_BOMB, JALAPENO -> true;
            case ICE_SHROOM, DOOM_SHROOM -> !sleepsIn(game);
            default -> false;
        };
    }

    public final boolean isAsleep(){return asleep;}
    private boolean asleep;
    final boolean sleepsIn(GameModel game){return getType().isMushroom() && !game.isNight() && !awakeByCoffee;}
    protected final boolean shouldSleep(GameModel game){return asleep=sleepsIn(game);}
    public final CoffeeBean getCoffee(){return coffee;}
    final void addCoffee(){coffee=new CoffeeBean(row,col);}
    final void inheritCoffee(Plant base){awakeByCoffee=base.awakeByCoffee;coffee=base.coffee;}
    final void updateCoffee(double seconds,GameModel game){
        if(coffee!=null){
            if(coffee.updateImitation(seconds,game)){return;}
            coffee.update(seconds,game);
            if(coffee.getAnimationTime()>=CoffeeBean.WAKE_AT){awakeByCoffee=true;coffee=null;}
        }
    }

    public final void takeDamage(double damage) {
        if (damage < 0) { throw new IllegalArgumentException("伤害不能为负数"); }
        if(imitation!=null){imitation.takeDamage(damage);}else{health = Math.max(0, health - damage);}
    }

    public abstract String getName();
    public abstract PlantType getType();

    // 每种植物自己实现行为。主循环不需要知道它具体是哪一种植物。
    public abstract void update(double seconds, GameModel game);
}
