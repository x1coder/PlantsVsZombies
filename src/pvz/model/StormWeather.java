package pvz.model;

import java.io.Serializable;
import java.util.Random;

/** 4-10暴风雨：独立天气时钟，不占用发卡/出怪随机数，也不在绘制时改变模型。 */
public final class StormWeather implements Serializable {
    private static final long serialVersionUID=1L;
    private final Random random;
    private int pattern=2,counter=100,tick;
    private double remainder;
    public StormWeather(long seed){random=new Random(seed);}
    public int counter(){return counter;}
    public int pattern(){return pattern;}
    public double elapsed(){return tick/100.0+remainder;}

    /** 原版100Hz天气计数，1.5秒为一段闪电；暂停只推进到本次闪电结束，不推进战斗。 */
    public void update(double seconds,boolean paused,boolean playing,GameModel game){
        remainder+=seconds;
        while(remainder>=.01){
            remainder-=.01;
            if(paused && (counter==1 || pattern==1 && counter==150)){
                counter=1;continue;
            }
            tick++;counter--;
            if(counter==300 && (pattern==1 || pattern==2) || counter==150 && (pattern==1 || pattern==3)){
                game.recordEvent(GameEvent.STORM_THUNDER);
            }
            if(counter<=0){
                if(!playing){counter=150;pattern=3;}
                else{counter=150+300+random.nextInt((random.nextBoolean()?400:750)-300+1);pattern=1+random.nextInt(3);}
            }
        }
    }
    private int flashTime(){
        if(pattern==1 && counter<300){return counter>150?counter-150:counter;}
        if(pattern==2 && counter<300){return counter/2;}
        return pattern==3 && counter<150?counter:-1;
    }
    private int intensity(){return pattern==1 && counter<=150?92:255;}
    /** 黑幕与白闪分开叠加，短暂照亮后逐渐回到全黑；每60毫秒小幅闪烁。 */
    public int darkness(){
        int time=flashTime();if(time<0){return 255;}
        int flicker=(int)((tick/6*1103515245L+12345 >>>16)&63)-32;
        return Math.max(0,Math.min(255,255-(int)Math.round(intensity()*time/150.0)+flicker));
    }
    public int whiteness(){int time=flashTime();return time<0?0:(int)Math.round(intensity()*Math.max(0,(time-75)/75.0));}
}
