package pvz.model;

import java.io.*;
import java.util.*;

/** 真正开罐、拾卡、种植和战斗，检查共用模型没有冒险波次/经济混入。 */
public final class VasebreakerTest {
    private VasebreakerTest(){ }
    public static void main(String[] args)throws Exception{
        rules();chain();win();loss();save();
        System.out.println("PASS: original 25-vase/2-green roster, random layout, single-use free packets/expiry/pause, blocked cells, jack chain, shared actual combat/victory/loss and serialized state");
    }
    private static void rules(){
        GameModel game=GameModel.vasebreaker(42);var challenge=game.getVaseChallenge();
        check(game.isNight() && game.getMowers().isEmpty() && game.getGraves().isEmpty() && game.getSunshine()==0,"夜间，无小推车、墓碑和初始阳光");
        check(challenge.vases().size()==25 && challenge.vases().stream().filter(VaseChallenge.Vase::green).count()==2,"25罐两绿罐");
        for(var type:List.of(PlantType.PEASHOOTER,PlantType.SNOW_PEA,PlantType.SQUASH)){check(challenge.vases().stream().filter(v->v.plant()==type).count()==5,"每种植物各五张");}
        for(var enemy:VaseChallenge.Enemy.values()){long count=challenge.vases().stream().filter(v->v.enemy()==enemy).count();int expected=switch(enemy){case NORMAL->6;case BUCKET->3;case JACK->1;default->0;};check(count==expected,"基础题仍六普通三铁桶一小丑");}
        check(challenge.vases().stream().allMatch(v->v.col()>=4 && (!v.green() || v.plant()!=null)),"右侧五列，绿罐只装植物");
        check(!challenge.vases().equals(GameModel.vasebreaker(43).getVaseChallenge().vases()),"不同场次布局不同");
        step(game,20);check(game.getZombies().isEmpty() && game.getSuns().isEmpty() && game.getWaves().getSpawned()==0 && game.getState()==GameState.RUNNING,"不自动出怪、掉阳光或提前获胜");
        check(!game.plant(PlantType.PEASHOOTER,0,0),"没有掉落卡不能免费凭空种植");
        var vase=challenge.vases().stream().filter(v->v.plant()==PlantType.PEASHOOTER).findFirst().orElseThrow();
        check(challenge.open(game,vase.row(),vase.col()) && !challenge.open(game,vase.row(),vase.col()),"一个罐子只能砸一次");
        check(challenge.vases().size()==25,"挥锤期间罐子仍在");step(game,.22);
        var packet=challenge.packets().get(0);check(challenge.pick(packet.x(),packet.y()),"按实际掉落位置拾卡");
        var blocked=challenge.vases().get(0);check(!game.plant(packet.type(),blocked.row(),blocked.col()) && challenge.selected()==packet,"罐子占地，失败不吞卡");
        check(!game.plant(PlantType.SNOW_PEA,0,0) && game.plant(packet.type(),0,0),"只能种所选卡，零阳光种植成功");
        check(game.getSunshine()==0 && game.getPlantCooldown(packet.type())==0 && challenge.selected()==null && challenge.packets().isEmpty(),"卡片一次性、无消费和冷却");
        vase=challenge.vases().stream().filter(v->v.plant()!=null).findFirst().orElseThrow();smash(game,vase);
        packet=challenge.packets().get(0);double age=packet.age();game.togglePause();step(game,65);check(packet.age()==age,"暂停时掉落卡不消失");game.togglePause();
        challenge.pick(packet.x(),packet.y());step(game,61);check(challenge.selected()==packet,"手中卡片保留");challenge.cancel();step(game,14.8);check(challenge.packets().contains(packet),"15秒前仍在地上");step(game,1);check(challenge.packets().isEmpty(),"地上卡片落地15秒后消失");
        check(game.getState()==GameState.RUNNING,"未砸完罐子不能获胜");
    }
    private static void chain(){
        GameModel game=GameModel.vasebreaker(7);var c=game.getVaseChallenge();var center=c.vases().get(0);
        JackInTheBoxZombie jack=new JackInTheBoxZombie(center.row(),(center.col()+.5)*GameConfig.CELL_WIDTH);
        game.addZombie(jack);int before=c.vases().size();game.explodeJack(jack);step(game,.04);
        check(c.vases().size()<before && c.shards().size()>1,"小丑爆炸连锁开周围罐子，遍历期间安全释放");
        long breaks=game.drainEvents().stream().filter(e->e==GameEvent.VASE_BREAK).count();check(breaks>1,"同时开多个罐子也保留各次碎裂音");
    }
    private static void win(){
        GameModel game=GameModel.vasebreaker(42);var c=game.getVaseChallenge();int peas=0,ice=0;
        for(var vase:List.copyOf(c.vases())){if(vase.plant()==null || vase.plant()==PlantType.SQUASH){continue;}smash(game,vase);
            var p=c.packets().get(c.packets().size()-1);c.pick(p.x(),p.y());int row=p.type()==PlantType.PEASHOOTER?peas++:ice++;check(game.plant(p.type(),row,p.type()==PlantType.PEASHOOTER?0:1),"布置共用射手");}
        ArrayList<VaseChallenge.Vase> enemies=new ArrayList<>(c.vases().stream().filter(v->v.enemy()!=null).toList());enemies.sort(Comparator.comparingInt(v->v.enemy()==VaseChallenge.Enemy.BUCKET?0:v.enemy()==VaseChallenge.Enemy.JACK?1:2));
        for(var vase:enemies){
            if(c.at(vase.row(),vase.col())==null){continue;}smash(game,vase);
            if(vase.enemy()!=VaseChallenge.Enemy.NORMAL){var squash=c.vases().stream().filter(v->v.plant()==PlantType.SQUASH).findFirst().orElseThrow();smash(game,squash);var p=c.packets().stream().filter(s->s.type()==PlantType.SQUASH).findFirst().orElseThrow();c.pick(p.x(),p.y());check(game.plant(p.type(),vase.row(),vase.col()),"用原窝瓜消灭重甲和小丑");}
            step(game,12);check(game.getState()!=GameState.LOST,"真实植物守住这一轮");
        }
        for(var vase:List.copyOf(c.vases())){smash(game,vase);}
        step(game,50);check(game.getState()==GameState.WON && game.getZombies().isEmpty() && c.vases().isEmpty(),"清空全部罐子和尸体后自然获胜");
        check(c.claim(game) && !c.claim(game),"奖杯一次领取");
    }
    private static void loss(){GameModel game=GameModel.vasebreaker(7);game.addZombie(new NormalZombie(2,GameConfig.HOUSE_ENTRY_X-1));step(game,.04);check(game.getState()==GameState.LOST,"无小推车，入屋失败");step(game,7);check(game.drainEvents().contains(GameEvent.LOSE),"沿用入屋和No失败音效");}
    private static void save()throws Exception{
        GameModel game=GameModel.vasebreaker(4);var c=game.getVaseChallenge();var v=c.vases().get(0);smash(game,v);var p=c.packets().get(0);c.pick(p.x(),p.y());
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(ObjectOutputStream out=new ObjectOutputStream(bytes)){out.writeObject(game);}
        GameModel copy;try(ObjectInputStream in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){copy=(GameModel)in.readObject();}
        var restored=copy.getVaseChallenge();check(restored.vases().size()==24 && restored.selected()==restored.packets().get(0),"序列化保留内容和所选卡引用");check(copy.plant(restored.selected().type(),0,0),"还原后可以使用同一张卡");
    }
    private static void step(GameModel game,double seconds){for(int i=0;i<(int)Math.ceil(seconds/.02);i++){game.update(.02);}}
    private static void smash(GameModel game,VaseChallenge.Vase vase){check(game.getVaseChallenge().open(game,vase.row(),vase.col()),"开始挥锤");step(game,.22);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}
