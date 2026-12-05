package pvz.model;

/** 小游戏共用领奖时间轴。原版100次更新/秒：350帧移动、400帧放大，最后200帧淡出。 */
public final class PuzzleReward implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public enum Kind { TROPHY, NOTE_DAY, NOTE_NIGHT, SEA_SHROOM, NOTE_ROOF }
    private final Kind kind;
    private final boolean goldCoins;
    private double age,collectAge;
    private boolean collected;
    public PuzzleReward(Kind kind,boolean goldCoins){this.kind=kind;this.goldCoins=goldCoins;}
    public Kind kind(){return kind;}
    public boolean isNote(){return kind==Kind.NOTE_DAY || kind==Kind.NOTE_NIGHT || kind==Kind.NOTE_ROOF;}
    public boolean isPlant(){return kind==Kind.SEA_SHROOM;}
    public boolean goldCoins(){return goldCoins;}
    public double age(){return age;}
    public double collectAge(){return collectAge;}
    public boolean collected(){return collected;}
    public double transitionSeconds(){return isNote()?5:6;}
    public boolean pageVisible(){return collected && collectAge>=transitionSeconds();}
    public boolean interactive(){return collected && collectAge>=transitionSeconds()+1.8;}
    public boolean collect(){if(collected){return false;}collected=true;collectAge=0;return true;}
    /** 返回true的唯一一帧播放lightfill；纸条按原版黑场转入，不播放这段白光音效。 */
    public boolean update(double seconds){
        age+=seconds;if(!collected){return false;}
        double before=collectAge;collectAge+=seconds;
        return !isNote() && before<3 && collectAge>=3;
    }
    public double travel(){double p=Math.min(1,collectAge/3.5);return 1-(1-p)*(1-p);}
    public double scale(){double p=Math.min(1,collectAge/4);return 1.01+p*p*(3-2*p)*.99;}
    public double fade(){return collected?Math.max(0,Math.min(1,(collectAge-(transitionSeconds()-2))/2)):0;}
    public double revealFade(){return pageVisible()?Math.max(0,1-(collectAge-transitionSeconds())/1.8):0;}
}
