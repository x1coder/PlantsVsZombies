package pvz.model;

import java.io.*;
import java.util.Random;

/** 验证抛物线、落地、独立时钟和存档连续性，而非只看静态图。 */
public final class SunMotionTest {
    private SunMotionTest(){ }
    public static void main(String[] args)throws Exception {
        Plant plant=new Sunflower(2,2);Sun sun=Sun.fromPlant(plant,23,new Random(12),false);
        double startY=sun.getY(),initialScale=sun.getScale();sun.update(.1);
        check(sun.getY()<startY,"植物阳光先抛起");check(sun.getScale()>initialScale,"从小到大出现");
        sun.update(1);double ground=sun.getY();sun.update(.7);check(sun.getY()==ground,"落地后不下沉");
        Sun fine=Sun.fromPlant(plant,0,new Random(7),true),coarse=Sun.fromPlant(plant,0,new Random(7),true);
        for(int i=0;i<100;i++){fine.update(.02);}coarse.update(2);
        check(Math.abs(fine.getX()-coarse.getX())<1e-8 && Math.abs(fine.getY()-coarse.getY())<1e-8,"不同帧率具有相同落点");
        Sun moving=Sun.fromPlant(plant,0,new Random(9),true);moving.update(.13);
        var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(moving);}
        Sun loaded;try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){loaded=(Sun)in.readObject();}
        moving.update(.17);loaded.update(.17);check(moving.getX()==loaded.getX() && moving.getY()==loaded.getY() && moving.getScale()==loaded.getScale(),"存档恢复抛落位置和成长进度");
        Sun sky=new Sun(100,200);sky.update(1);check(sky.getY()==41,"天空阳光保持匀速下落");
        GameModel game=GameModel.iZombie(42);for(int i=0;i<8;i++){game.addIZombieSun(plant,0);}
        double lo=Double.MAX_VALUE,hi=-Double.MAX_VALUE;for(Sun dropped:game.getSuns()){dropped.update(.25);lo=Math.min(lo,dropped.getX());hi=Math.max(hi,dropped.getX());}
        check(hi-lo>5,"被啃出的阳光沿独立轨迹散落");
        sun.update(6.3);check(sun.isExpired(),"保留阳光过期消失规则");
        System.out.println("PASS: original-style sun arc/growth/sky fall, stable ground, frame-rate independence, bite scatter, expiry and serialized continuation");
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}
