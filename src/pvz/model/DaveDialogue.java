package pvz.model;

import java.util.List;
import java.util.Properties;

/** 戴夫的对话状态机：独立于战斗时间，语音、动作和当前页都可以随存档恢复。 */
public final class DaveDialogue implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public enum Scene { BOWLING, NIGHT, POOL, BOSS, VASE, STORM }
    public enum State { ENTERING, SPEAKING, WAITING, LEAVING, DONE }
    public enum Voice { SHORT, LONG, EXTRA, CRAZY }
    public record Line(String text,Voice voice){ }
    public static final double ENTER_SECONDS=18.0/24,LEAVE_SECONDS=15.0/24;
    private static final Properties VOICES=new Properties();
    static{try(var input=DaveDialogue.class.getResourceAsStream("/audio/dave.properties")){if(input!=null){VOICES.load(input);}}catch(java.io.IOException error){System.err.println("戴夫语音时长不可用，将使用动作时长。");}}
    private final Scene scene;
    private State state=State.ENTERING;
    private int page;
    private double age,elapsed;
    public DaveDialogue(Scene scene){this.scene=java.util.Objects.requireNonNull(scene);}
    public Scene scene(){return scene;}
    public State state(){return state;}
    public int page(){return page;}
    public double age(){return age;}
    public boolean done(){return state==State.DONE;}
    public boolean showsBubble(){return state==State.SPEAKING || state==State.WAITING;}
    public Line line(){return lines(scene).get(page);}
    public int variant(){return 1+(scene.ordinal()+page)%3;}
    public String voiceFile(){return switch(line().voice()){
        case SHORT->"crazydaveshort"+variant();case LONG->"crazydavelong"+variant();
        case EXTRA->"crazydaveextralong"+variant();case CRAZY->"crazydavecrazy";
    };}
    private double talkSeconds(){return switch(line().voice()){case SHORT->9.0/12;case LONG->18.0/12;case EXTRA->31.0/12;case CRAZY->36.0/12;};}
    public double voiceSeconds(){return Double.parseDouble(VOICES.getProperty(voiceFile()+".seconds",Double.toString(talkSeconds())));}
    public String action(){return switch(state){
        case ENTERING->"enter";case LEAVING,DONE->"leave";
        case SPEAKING->age>=talkSeconds()?"idle":switch(line().voice()){case SHORT->"smalltalk";case LONG->"mediumtalk";case EXTRA->"blahblah";case CRAZY->"crazy";};
        case WAITING->"idle";
    };}
    public double phase(){return action().equals("idle")?elapsed/(21.0/12):Math.min(.999999,age/(state==State.ENTERING?ENTER_SECONDS:state==State.LEAVING || state==State.DONE?LEAVE_SECONDS:talkSeconds()));}
    public void update(double seconds){
        if(done() || !Double.isFinite(seconds) || seconds<=0){return;}
        elapsed+=seconds;age+=seconds;
        if(state==State.ENTERING && age>=ENTER_SECONDS){state=State.SPEAKING;age=0;}
        else if(state==State.SPEAKING && age>=Math.max(talkSeconds(),voiceSeconds())){state=State.WAITING;age=0;}
        else if(state==State.LEAVING && age>=LEAVE_SECONDS){state=State.DONE;}
    }
    public void next(){
        if(state==State.ENTERING){state=State.SPEAKING;age=0;return;}
        if(!showsBubble()){return;}
        if(page+1<lines(scene).size()){page++;state=State.SPEAKING;}else{state=State.LEAVING;}
        age=0;
    }
    public void skip(){state=State.DONE;}
    /** 小游戏的对话属于全局记录，不能让返回冒险后的关卡被另一个模式的待播对话卡住。 */
    boolean blocks(GameModel game){return !done() && (scene==Scene.NIGHT && !game.isSurvival() && game.getLevel()==LevelConfig.NINTH || scene==Scene.POOL && game.isPool() || scene==Scene.STORM && game.getLawnChallenge()!=null && game.getLawnChallenge().isStormNight());}
    public static Scene introScene(GameModel game){
        if(game.getState()!=GameState.INTRO){return null;}
        return levelScene(game);
    }
    /** 从大厅继续第一关也会触发；领奖或失败画面不重新插入教学。 */
    public static Scene levelScene(GameModel game){
        if(game.getState()!=GameState.INTRO && game.getState()!=GameState.RUNNING){return null;}
        if(game.getLawnChallenge()!=null){return game.getLawnChallenge().isStormNight()?Scene.STORM:null;}
        if(!game.isSurvival() && game.getLevel()==LevelConfig.NINTH){return Scene.NIGHT;}
        return game.isPool() && game.getSurvivalRound()==1?Scene.POOL:null;
    }
    /** 中文教学按本项目已有规则适配；形象、动作、咕哝语音使用原版素材。 */
    public static List<Line> lines(Scene scene){return switch(scene){
        case STORM->List.of(new Line("怎么突然变得这么黑？",Voice.LONG),new Line("这可不是个好兆头。",Voice.SHORT),
                new Line("唉，希望你能平安度过这个夜晚！",Voice.LONG));
        case BOWLING->List.of(new Line("你好，邻居！",Voice.SHORT),new Line("我是疯狂戴夫！",Voice.SHORT),
                new Line("今天玩点特别的：坚果保龄球。",Voice.LONG),new Line("从传送带拿坚果，放到发射线左侧，让它滚向僵尸。",Voice.EXTRA),new Line("因为我疯狂！",Voice.CRAZY));
        case NIGHT->List.of(new Line("太阳下山了，蘑菇们该上班了。",Voice.LONG),
                new Line("阳光菇能在夜里产生阳光。白天种下的蘑菇会睡觉。",Voice.EXTRA),new Line("夜间不会掉落天空阳光，先照顾好你的阳光来源。",Voice.EXTRA));
        case POOL->List.of(new Line("看，院子里多了个泳池。",Voice.LONG),
                new Line("普通植物要先种在莲叶上。海蘑菇和缠绕海草可以直接种进水里。",Voice.EXTRA),new Line("水里也会有僵尸，别漏掉中间两条路线。",Voice.LONG));
        case BOSS->List.of(new Line("他来了，准备好！",Voice.SHORT),new Line("这会是一场恶战。",Voice.SHORT),
                new Line("等他低下头，再攻击驾驶舱。",Voice.LONG),new Line("寒冰菇能冻住他、熄灭火球；火爆辣椒能消除同路冰球。",Voice.EXTRA));
        case VASE->List.of(new Line("瞧瞧这些罐子！",Voice.SHORT),new Line("砸开它们，里面可能是植物，也可能是僵尸。",Voice.LONG),
                new Line("绿罐子里一定有植物。拿起掉落的植物卡，再放到空地上。",Voice.EXTRA),new Line("砸完所有罐子，消灭所有僵尸。动手吧！",Voice.LONG));
    };}
}
