package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import pvz.model.*;
/** 同一机器比较改动前后：首次资源准备与25株植物的稳态重绘。 */
public final class StartupPerformanceTest {
    public static void main(String[] args)throws Exception{
        long start=System.nanoTime();GameAssets assets=new GameAssets();double load=(System.nanoTime()-start)/1e6;
        GameModel game=new GameModel(LevelConfig.FIFTH,42L);game.start();
        Field f=GameModel.class.getDeclaredField("plants");f.setAccessible(true);Plant[][] plants=(Plant[][])f.get(game);
        for(int row=0;row<5;row++){for(int col=0;col<5;col++){plants[row][col]=col==0?new Sunflower(row,col):new Peashooter(row,col);}}
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        BufferedImage canvas=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);long[] times=new long[60];
        for(int i=0;i<times.length;i++){start=System.nanoTime();Graphics2D g=canvas.createGraphics();panel.paint(g);g.dispose();times[i]=System.nanoTime()-start;game.update(.02);}
        double first=times[0]/1e6;java.util.Arrays.sort(times);
        System.out.printf(java.util.Locale.ROOT,"PERF assets %.2f ms, first frame %.2f ms, 25 plants median %.2f ms p95 %.2f ms%n",load,first,times[30]/1e6,times[57]/1e6);
    }
}
