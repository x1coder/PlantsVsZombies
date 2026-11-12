package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.*;
import java.util.*;
import pvz.model.*;

/** 可复用同一编译后的基准测试，对照上一版 class；不以时间阈值作为通关断言。 */
public final class CobRenderBenchmark {
    @SuppressWarnings("unchecked")
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();
        GameModel game=GameModel.survival(42);
        GamePanel panel=new GamePanel(game,assets,()->{});
        var draw=GamePanel.class.getDeclaredMethod("drawEntities",Graphics2D.class);draw.setAccessible(true);
        var field=GameModel.class.getDeclaredField("effects");field.setAccessible(true);
        var list=(java.util.List<VisualEffect>)field.get(game);
        BufferedImage screen=new BufferedImage(1800,960,BufferedImage.TYPE_INT_RGB);
        int count=args.length==0?4:Integer.parseInt(args[0]);
        int firing=args.length<2?0:Integer.parseInt(args[1]);
        var plantField=GameModel.class.getDeclaredField("plants");plantField.setAccessible(true);
        var plants=(Plant[][])plantField.get(game);
        var actionAge=CobCannon.class.getDeclaredField("age");actionAge.setAccessible(true);
        CobCannon[] cannons=new CobCannon[firing];
        for(int i=0;i<firing;i++){
            var cannon=new CobCannon(i,2);
            plants[i][2]=cannons[i]=cannon;
            for(int tick=0;tick<315;tick++){cannon.update(.02,game);}
            cannon.aim(540,205);
        }
        var shotField=GameModel.class.getDeclaredField("cobProjectiles");shotField.setAccessible(true);
        var flying=(java.util.List<CobProjectile>)shotField.get(game);
        CobProjectile[] shots=new CobProjectile[24];
        for(int j=0;j<shots.length;j++){
            shots[j]=new CobProjectile(new CobCannon(3,j%4),240+j%4*145,135+j%3*95);
            shots[j].update(j%2==0?j*.008:1.45+j*.015);
        }
        long[] samples=new long[600];
        for(int n=-250;n<samples.length;n++){
            list.clear();
            for(int i=0;i<count;i++){
                VisualEffect fx=new VisualEffect(VisualEffect.Kind.COB_EXPLOSION,220+i*170,i+1,PlantType.COB_CANNON).atY(118+i*105);
                fx.update((Math.floorMod(n+i*5,30)+.2)/60);list.add(fx);
            }
            flying.clear();for(int i=0;i<count;i++){flying.add(shots[Math.floorMod(n+i*5,shots.length)]);}
            for(int i=0;i<firing;i++){actionAge.setDouble(cannons[i],(Math.floorMod(n+i*9,72)+.3)*CobCannon.FIRE_SECONDS/72);}
            Graphics2D g=screen.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.scale(1.5,1.5);
            long start=System.nanoTime();draw.invoke(panel,g);long elapsed=System.nanoTime()-start;
            g.dispose();if(n>=0){samples[n]=elapsed;}
        }
        Arrays.sort(samples);
        System.out.printf(Locale.ROOT,"%d shells + %d impacts + %d firing cannons, 150%%: median %.3fms, P95 %.3fms%n",count,count,firing,samples[300]/1e6,samples[570]/1e6);
    }
}
