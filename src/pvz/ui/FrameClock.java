package pvz.ui;

/** 绘图偶尔变慢时仍用20ms小步更新；不因Timer合并事件而把整个游戏拖慢。 */
final class FrameClock {
    private static final long STEP=20_000_000L,MAX_LAG=STEP*6;
    private long previous=Long.MIN_VALUE,remaining;
    double renderFraction(){return remaining/(double)STEP;}
    int advance(long now,boolean active){
        if(previous==Long.MIN_VALUE){previous=now;return 0;}
        long elapsed=Math.max(0,now-previous);previous=now;
        if(!active){remaining=0;return 0;}
        remaining=Math.min(MAX_LAG,remaining+elapsed);int steps=(int)(remaining/STEP);remaining-=steps*STEP;return steps;
    }
}
