package pvz.model;

import java.util.List;
import pvz.model.BowlingModel.Event;
import pvz.model.BowlingModel.Nut;

/** 验证传送带与滚动的真实更新路径，再走完两次大波和结算。 */
public final class BowlingModelTest {
    private BowlingModelTest(){}

    public static void main(String[] args)throws Exception{
        conveyor();
        collisions();
        waves();
        System.out.println("PASS: Bowling conveyor motion/10 slots/pick/cancel/launch line; ricochet, armor, red blast, vault; 20 waves, two flags, mower/loss and trophy");
    }

    private static void conveyor(){
        BowlingModel game=new BowlingModel(42);
        check(game.packets().size()==1 && game.packets().get(0).nut()==Nut.WALL_NUT,"第一张为普通坚果");
        double x=game.packets().get(0).x();
        step(game,1);
        check(Math.abs(game.packets().get(0).x()-(x-25))<.01,"25像素/秒从右向左");
        int lastVisible=BowlingModel.BELT_RIGHT-3;
        check(!game.select(BowlingModel.BELT_RIGHT,30) && game.select(lastVisible,30),"只可选取带上可见部分");
        check(!game.launch(281,227) && game.selected()!=null,"红线后禁止发球且保留选择");
        game.togglePause();double time=game.elapsed();step(game,1);
        check(game.elapsed()==time && !game.launch(120,227),"暂停冻结传送带和投球");
        game.togglePause();game.cancelSelection();
        check(!game.launch(120,227),"右键取消不消费卡");
        check(game.select(lastVisible,30) && game.launch(120,227) && game.selected()==null && game.packets().isEmpty(),
                "合法投球消耗唯一卡片");
        for(int i=0;i<2600 && game.state()==GameState.RUNNING;i++){game.update();zombies(game).clear();}
        check(game.packets().size()==BowlingModel.CAPACITY && game.packets().stream().anyMatch(p->p.nut()==Nut.EXPLODE_O_NUT)
                && game.packets().stream().anyMatch(p->p.nut()==Nut.WALL_NUT),"十张上限和两种坚果");
    }

    private static void collisions()throws Exception{
        BowlingModel game=new BowlingModel(21);
        ConeheadZombie cone=new ConeheadZombie(0,315);
        NormalZombie next=new NormalZombie(1,455);
        zombies(game).add(cone);zombies(game).add(next);
        give(game,Nut.WALL_NUT);
        check(game.select(112,30) && game.launch(240,130),"顶行投球");
        step(game,.23);
        check(cone.getArmor()==0 && cone.getHealth()==cone.getMaxHealth(),"撞掉路障同时保留身体血量");
        step(game,.7);
        check(!next.isAlive() && !game.coins().isEmpty(),"顶行撞击后转入下一行，连击落银币");
        var coin=game.coins().get(0);
        check(game.collect(coin.x(),coin.y()) && game.coinsCollected()==10,"拾取连击奖币");

        BucketheadZombie bucket=new BucketheadZombie(3,310);
        bucket.hitByBowlingNut();check(bucket.getArmor()==200 && bucket.isAlive(),"铁桶第一击凹陷");
        bucket.hitByBowlingNut();check(bucket.getArmor()==0 && bucket.isAlive(),"铁桶第二击脱落");
        bucket.hitByBowlingNut();check(!bucket.isAlive(),"第三击击倒");
        NewspaperZombie paper=new NewspaperZombie(0,500);
        paper.hitByBowlingNut();check(paper.getPaper()==0 && paper.getHealth()==paper.getMaxHealth(),"坚果先打破报纸");
        PoleVaultingZombie pole=new PoleVaultingZombie(1,540);
        check(pole.beginBowlingVault() && !pole.hasPole(),"撑杆越过滚球");
        pole.advanceBowling(.45);
        check(pole.isAirborne() && pole.getX()==540,"原地腾空让滚球穿过");

        BowlingModel red=new BowlingModel(7);
        for(int row=0;row<5;row++){zombies(red).add(new BucketheadZombie(row,327));}
        give(red,Nut.EXPLODE_O_NUT);
        check(red.select(112,30) && red.launch(240,330),"爆炸坚果使用同一投球入口");
        step(red,.55);
        check(zombies(red).size()==2 && red.deaths().size()==3 && red.balls().isEmpty() && red.bursts().size()==1
                && red.drainEvents().contains(Event.EXPLODE),"红坚果首撞爆炸，击中相邻三行，边缘以外安全");
    }

    private static void waves(){
        BowlingModel game=new BowlingModel(9);
        int flags=0,huge=0,finish=0,lastWave=0;
        for(int i=0;i<45000 && game.state()==GameState.RUNNING;i++){
            game.update();
            if(game.wave()!=lastWave){
                flags+=(int)game.zombies().stream().filter(z->z instanceof FlagZombie && z.isAlive()).count();
                lastWave=game.wave();
            }
            for(Zombie z:game.zombies()){if(z.isAlive()){z.takeDamage(Double.MAX_VALUE);}}
            for(Event e:game.drainEvents()){
                if(e==Event.HUGE){
                    huge++;check(game.warning() && !game.finalWarning(),"先单独显示大波预警");
                }
                if(e==Event.FINAL){
                    finish++;check(!game.warning() && game.finalWarning() && game.wave()==20,
                            "最后一批入场时再显示最后一波");
                }
            }
        }
        check(game.state()==GameState.WON && game.wave()==20 && huge==2 && finish==1 && flags==2,
                "两面旗帜、一次最后一波，清完才胜利");
        BowlingModel loss=new BowlingModel(2);
        zombies(loss).add(new NormalZombie(2,20));step(loss,.25);
        check(loss.mowers().get(2).state()==BowlingModel.MowerState.MOVING && loss.state()==GameState.RUNNING,
                "同一行有小推车拦住");
        step(loss,3);zombies(loss).add(new NormalZombie(2,-46));step(loss,.02);
        check(loss.state()==GameState.LOST,"小推车耗尽后进房才失败");
    }

    @SuppressWarnings("unchecked")
    private static List<Zombie> zombies(BowlingModel game){
        try {var field=BowlingModel.class.getDeclaredField("zombies");field.setAccessible(true);return (List<Zombie>)field.get(game);}
        catch(ReflectiveOperationException error){throw new IllegalStateException(error);}
    }
    @SuppressWarnings("unchecked")
    private static void give(BowlingModel game,Nut nut)throws Exception{
        var field=BowlingModel.class.getDeclaredField("packets");field.setAccessible(true);
        var cards=(List<BowlingModel.Packet>)field.get(game);
        cards.clear();cards.add(new BowlingModel.Packet(nut,91));
    }
    private static void step(BowlingModel game,double time){for(int i=0;i<Math.round(time/BowlingModel.STEP);i++){game.update();}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
