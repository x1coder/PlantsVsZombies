package pvz.ui;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 泳池六行的点击、层叠规则、水路出怪与一百天完整结算。 */
public final class PoolSurvivalTest {
    private static final List<PlantType> DECK=List.of(PlantType.LILY_PAD,PlantType.PEASHOOTER,PlantType.SUNFLOWER,
            PlantType.REPEATER,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.TORCHWOOD,PlantType.GATLING_PEA);
    private PoolSurvivalTest(){ }

    public static void main(String[] args)throws Exception{
        if(args.length>0 && args[0].equals("natural")){naturalMatch(args.length>1?Long.parseLong(args[1]):42);return;}
        GameModel game=GameModel.poolSurvival(42);
        check(game.isPool() && game.getBoardRows()==6 && game.getSurvivalRounds()==100,"独立六行一百天地图");
        check(game.getMowers().size()==6 && game.isWaterRow(2) && game.isWaterRow(3),"中间两条水道，每行有清道车");
        GameAssets assets=new GameAssets();
        check(assets.pool.hasBackground() && assets.has(GameAssets.Key.LILY_CARD) && assets.pool.hasSwimmers(),"打包泳池和原版游泳素材");
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1740,1020);
        check(Math.abs((panel.fieldViewX(100)-panel.fieldViewX(0))*game.actorWidthScale()
                -(panel.fieldViewY(100)-panel.fieldViewY(0)))<1,"泳池角色等比投影，列间距由背景独立换算");
        for(int row:new int[]{0,2,4,6}){
            check(panel.fieldViewY(row*GameConfig.CELL_HEIGHT)==PoolArt.bank(row),"背景边界与种植格对齐");
        }
        game.startIntro();step(game,3.6);
        for(PlantType type:DECK){
            var packet=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));
            tap(panel,packet.x+18,packet.y+23);
        }
        // 十槽版本需要补齐其余两张，继续通过真实鼠标选择，而非沿用旧八槽夹具。
        for(PlantType extra:game.getSelectablePlants()){
            if(game.getBankPlants().size()==game.getRequiredSeedCount()){break;}
            if(extra==PlantType.IMITATER || game.getBankPlants().contains(extra)){continue;}
            var packet=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(extra));tap(panel,packet.x+18,packet.y+23);
        }
        tap(panel,SeedChooserArt.START.x+65,SeedChooserArt.START.y+20);step(game,4);
        check(!game.plant(PlantType.LILY_PAD,5,0) && !game.plantPeashooter(2,0),"陆地拒绝莲叶，空水格拒绝射手");
        tapCard(panel,0);tapCell(panel,2,1);
        tapCard(panel,1);tapCell(panel,2,1);
        check(game.getLilyPad(2,1)!=null && game.getPlant(2,1) instanceof Peashooter && game.getSunshine()==175,"放大后实际点卡种植两层");
        check(game.drainEvents().stream().filter(e->e==GameEvent.PLANT_WATER).count()==2,"两次落水音效");
        tapCard(panel,2);tapCell(panel,5,1);
        check(game.getPlant(5,1) instanceof Sunflower,"最下面一行可点");
        ConeheadZombie target=new ConeheadZombie(2,560);game.addZombie(target);step(game,3.0);
        check(target.getArmor()<ConeheadZombie.ARMOR,"水路真实射击命中");
        Zombie entering=new BucketheadZombie(3,GameConfig.POOL_ENTRY_X+.1);game.addZombie(entering);
        check(!game.isSwimming(entering),"从右岸走到池边");
        step(game,.12);
        check(game.isSwimming(entering) && entering.getWaterEntryAge()<.4
                && game.drainEvents().stream().filter(e->e==GameEvent.ZOMBIE_SPLASH).count()==1,"入水时只播放一次独立水声");
        double swimAge=entering.getSwimTime();
        game.togglePause();step(game,.3);
        check(entering.getSwimTime()==swimAge,"暂停冻结游泳动作");
        game.togglePause();step(game,.5);
        check(entering.getWaterEntryAge()>=.4 && entering.getSwimTime()>swimAge
                && !game.drainEvents().contains(GameEvent.ZOMBIE_SPLASH),"入水结束后持续游泳，水声不重复");
        capture(panel);
        int bottomX=panel.fieldViewX(1.5*GameConfig.CELL_WIDTH), bottomY=panel.fieldViewY(5*GameConfig.CELL_HEIGHT+5);
        move(panel,bottomX,bottomY);
        BufferedImage beforeShovel=render(panel);
        panel.selectShovel();
        BufferedImage withShovel=render(panel);
        int changed=0;
        for(int y=(bottomY-42)*3/2;y<(bottomY-9)*3/2;y++){
            for(int x=(bottomX-12)*3/2;x<(bottomX+39)*3/2;x++){
                if(beforeShovel.getRGB(x,y)!=withShovel.getRGB(x,y)){changed++;}
            }
        }
        check(changed>100,"末排光标处画出铲子，预览像素出现在高亮格之外");
        ImageIO.write(withShovel,"png",Path.of("out/pool-last-row-shovel.png").toFile());
        tap(panel,bottomX,panel.fieldViewY(game.getBoardHeight()-2));
        check(game.getPlant(5,1)==null && !panel.isShovelSelected(),"点击最下面一排底边铲除");
        game=restore(game);game.togglePause();
        check(game.isPool() && game.getLilyPad(2,1)!=null && game.getPlant(2,1) instanceof Peashooter,"双层读档与地图独立");
        check(game.shovel(2,1) && game.getPlant(2,1)==null && game.getLilyPad(2,1)!=null,"先铲上层");
        Zombie eater=new NormalZombie(2,game.getLilyPad(2,1).getX()+20);game.addZombie(eater);step(game,.02);
        check(eater.isEating() && game.getLilyPad(2,1).getHealth()==LilyPad.HEALTH-NormalZombie.BITE_DAMAGE,"空莲叶受到每口30点伤害");
        check(game.shovel(2,1) && game.getLilyPad(2,1)==null,"可铲掉空莲叶");
        NormalZombie swimmer=new NormalZombie(3,12);game.addZombie(swimmer);step(game,.2);
        check(!swimmer.isAlive() && game.getMowers().get(3).isMoving(),"水路清道车只清理本行");
        step(game,4.5);
        check(game.plant(PlantType.LILY_PAD,3,2),"另一条水道可种");
        finishRounds(game);
        migrateTenDaySave();
        cannonOnTwoLilyPads(assets);
        // ui参数仅检查画面/完整100关状态流；无参数及natural参数仍运行普通资源通关挑战。
        if(args.length==0 || !args[0].equals("ui")){naturalMatch(42);}
        System.out.println("PASS: pool UI at 150%, aligned lanes, bottom shovel, swimming, layered plant and shot, old save, 100 days and one final flag");
    }

    private static void cannonOnTwoLilyPads(GameAssets assets)throws Exception{
        GameModel pool=GameModel.poolSurvival(27);
        pool.startIntro();step(pool,3.6);
        for(PlantType type:List.of(PlantType.LILY_PAD,PlantType.KERNEL_PULT,PlantType.COB_CANNON,PlantType.PEASHOOTER,
                PlantType.SUNFLOWER,PlantType.MELON_PULT,PlantType.WALL_NUT,PlantType.CHERRY_BOMB)){pool.toggleSeed(type);}
        check(pvz.SeedTestSupport.confirm(pool),"选入莲叶、玉米投手和加农炮");step(pool,4);
        set(pool,"sunshine",1800);
        GamePanel panel=new GamePanel(pool,assets,()->{});panel.setSize(1740,1020);
        for(int col=7;col<=8;col++){
            tapCard(panel,0);tapCell(panel,3,col);
            tapCard(panel,1);tapCell(panel,3,col);
            if(col==7){step(pool,8);}
        }
        tapCard(panel,2);tapCell(panel,3,8);
        check(pool.getPlant(3,7) instanceof CobCannon && pool.getPlant(3,8)==pool.getPlant(3,7),"点击最右的投手升级，炮仍以左格为起点");
        check(pool.getLilyPad(3,7)!=null && pool.getLilyPad(3,8)!=null,"升级保留两片莲叶");
        int wheelToLeaf = panel.plantDrawY(PlantType.COB_CANNON,3,7) - panel.plantDrawY(PlantType.LILY_PAD,3,7);
        for(int frame=0;frame<100;frame++){
            check(panel.plantDrawY(PlantType.LILY_PAD,3,7)==panel.plantDrawY(PlantType.LILY_PAD,3,8)
                    && panel.plantDrawY(PlantType.COB_CANNON,3,7)-panel.plantDrawY(PlantType.LILY_PAD,3,7)==wheelToLeaf,
                    "两片底座和炮车的接触点同步浮动");
            pool.update(.02);
        }
        ImageIO.write(render(panel),"png",Path.of("out/pool-cannon-on-lilies.png").toFile());
        panel.selectShovel();tapCell(panel,3,8);
        check(pool.getPlant(3,7)==null && pool.getLilyPad(3,7)!=null && pool.getLilyPad(3,8)!=null,"右格铲掉整台炮并保留两片底座");
    }

    private static void finishRounds(GameModel game){
        LilyPad keep=game.getLilyPad(3,2);
        int finalWarnings=0,hugeWarnings=0,clearNotices=0,scheduled=0,previous=0;
        boolean[] spawnedWater=new boolean[6];boolean[] spawnedLane=new boolean[6];
        for(int day=1;day<=game.getSurvivalRounds();day++){
            check(game.getSurvivalRound()==day && game.getLilyPad(3,2)==keep,"新一轮保留阵地");
            if(game.getState()==GameState.INTRO){
                step(game,3.6);check(pvz.SeedTestSupport.confirm(game),"保留八张选卡");step(game,4);
            }
            int count=game.getWaves().getTotalZombies();
            int baseline=java.util.Arrays.stream(GameModel.survivalWaveCounts(day)).sum();
            int minimum=baseline+3*GameModel.survivalHugeWaves(day)+day/3;
            check(count>previous && count>=minimum && count<=minimum+3,"每日随机增加名额并逐轮递增");
            previous=count;scheduled+=count;
            for(int frame=0;frame<90000 && game.getState()==GameState.RUNNING;frame++){
                for(Zombie zombie:game.getZombies()){
                    if(!zombie.isAlive()){continue;}
                    spawnedLane[zombie.getRow()]=true;
                    if(game.isWaterRow(zombie.getRow())){
                        spawnedWater[zombie.getRow()]=true;
                        check(zombie instanceof NormalZombie || zombie instanceof ConeheadZombie
                                || zombie instanceof BucketheadZombie || zombie instanceof FlagZombie || zombie instanceof BalloonZombie
                                || zombie instanceof BungeeZombie || zombie instanceof DolphinRiderZombie
                                || zombie instanceof SnorkelZombie,"水路允许泳圈、气球、蹦极、海豚和潜水僵尸");
                    }
                    zombie.takeDamage(Double.MAX_VALUE);
                }
                game.update(.02);
                var events=game.drainEvents();if(events.contains(GameEvent.FINAL_WAVE)){finalWarnings++;}if(events.contains(GameEvent.HUGE_WAVE)){if(game.getWaves().isHugeWaveWarning()){hugeWarnings++;}else{clearNotices++;}}
            }
        }
        for(boolean spawned:spawnedLane){check(spawned,"六行都能出怪");}
        int expectedWarnings=java.util.stream.IntStream.rangeClosed(1,game.getSurvivalRounds()).map(GameModel::survivalHugeWaves).sum();
        check(spawnedWater[2] && spawnedWater[3] && scheduled>6896 && hugeWarnings==expectedWarnings && clearNotices==game.getSurvivalRounds() && finalWarnings==1 && game.isRewardPacketVisible()
                && game.collectRewardPacket(),"第一百天独立奖杯与最终波，数量="+scheduled
                +"，提示="+finalWarnings+"，状态="+game.getState()+"，生成="+game.getWaves().getSpawned());
    }

    private static void migrateTenDaySave()throws Exception{
        GameModel old=GameModel.poolSurvival(9);old.start();old.plantSunflower(5,1);
        set(old,"survivalRevision",20);set(old,"survivalRound",10);set(old,"state",GameState.WON);
        GameModel resumed=restore(old);
        check(resumed.getSurvivalRound()==11 && resumed.getPlant(5,1) instanceof Sunflower
                && resumed.getState()==GameState.PAUSED,"旧十天通关保留阵地续第十一天");
    }
    private static void set(GameModel game,String name,Object value)throws Exception{
        var field=GameModel.class.getDeclaredField(name);field.setAccessible(true);field.set(game,value);
    }

    private static GameModel restore(GameModel game)throws Exception{
        Path file=Path.of("out/pool-model-test.dat");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(game,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){return store.load().orElseThrow().model();}
    }
    private static void naturalMatch(long seed){
        GameModel game=GameModel.poolSurvival(seed);game.startIntro();
        for(int tick=0;tick<2000000 && game.getState()!=GameState.WON && game.getState()!=GameState.LOST;tick++){
            if(game.getState()==GameState.INTRO){
                step(game,3.6);
                if(game.getBankPlants().isEmpty()){for(PlantType type:DECK){game.toggleSeed(type);}}
                if(game.getSurvivalRound()==8){game.toggleSeed(PlantType.PEASHOOTER);game.toggleSeed(PlantType.SUNFLOWER);game.toggleSeed(PlantType.MELON_PULT);game.toggleSeed(PlantType.WINTER_MELON);}
                if(game.getSurvivalRound()==14){game.toggleSeed(PlantType.WALL_NUT);game.toggleSeed(PlantType.CATTAIL);}
                if(game.getSurvivalRound()>=14){
                    boolean plainMelon=false;for(int row=0;row<6;row++){plainMelon|=game.getPlant(row,4) instanceof MelonPult;}
                    for(PlantType type:game.getBankPlants().toArray(new PlantType[0])){game.toggleSeed(type);}
                    // 每天按现有阵地换卡：补西瓜底座与升级冰瓜分日进行，始终只带八张。
                    int day=game.getSurvivalRound();
                    boolean artillery=day%3!=0;
                    boolean restoreAirDefense=java.util.stream.IntStream.range(2,4)
                            .anyMatch(row->!(game.getPlant(row,3) instanceof Cattail));
                    PlantType[] cards;
                    if(day>=22 && (day-22)%5==0){
                        cards=new PlantType[]{PlantType.LILY_PAD,PlantType.KERNEL_PULT,PlantType.COB_CANNON,
                                PlantType.TALL_NUT,PlantType.MELON_PULT,PlantType.WINTER_MELON,
                                PlantType.JALAPENO,restoreAirDefense?PlantType.CATTAIL:PlantType.REPEATER};
                    }else if(day>=WaveManager.CONTINUOUS_HORDE_DAY){
                        cards=new PlantType[]{PlantType.LILY_PAD,restoreAirDefense?PlantType.CATTAIL:PlantType.REPEATER,PlantType.WINTER_MELON,
                                PlantType.JALAPENO,PlantType.TALL_NUT,PlantType.MELON_PULT,
                                PlantType.DOOM_SHROOM,PlantType.COFFEE_BEAN};
                    }else{
                        cards=new PlantType[]{PlantType.LILY_PAD,PlantType.REPEATER,PlantType.GATLING_PEA,
                                PlantType.CATTAIL,PlantType.TALL_NUT,plainMelon?PlantType.WINTER_MELON:PlantType.MELON_PULT,
                                artillery?PlantType.DOOM_SHROOM:PlantType.TORCHWOOD,
                                artillery?PlantType.COFFEE_BEAN:PlantType.CHERRY_BOMB};
                    }
                    for(PlantType card:cards){game.toggleSeed(card);}
                }
                check(pvz.SeedTestSupport.confirm(game),"正常资源挑战选卡");
                step(game,4);continue;
            }
            for(Sun sun:game.getSuns().toArray(new Sun[0])){game.collectSun(sun.getX(),sun.getY());}
            boolean dense=game.getSurvivalRound()>=WaveManager.CONTINUOUS_HORDE_DAY;
            useBacklineCannons(game);
            pvz.SurvivalModelTest.deployDoom(game);
            if(game.isPlantAvailable(PlantType.JALAPENO) && game.getPlantCooldown(PlantType.JALAPENO)==0){
                Zombie urgent=game.getZombies().stream().filter(z->z.isAlive() && !z.isUnderground() && z.getX()<220
                        && (z.getHealth()>300 || z.getX()<75)).min(java.util.Comparator.comparingDouble(Zombie::getX)).orElse(null);
                if(urgent!=null){
                    for(int col=8;col>=0;col--){if(supportedPlant(game,PlantType.JALAPENO,urgent.getRow(),col)){break;}}
                }
            }
            for(PlacedLadder ladder:game.getLadders().toArray(new PlacedLadder[0])){
                if(game.getPlantCooldown(PlantType.CHERRY_BOMB)==0 && game.getSunshine()>=CherryBomb.COST && supportedPlant(game,PlantType.CHERRY_BOMB,ladder.getRow(),8)){break;}
                if(game.getSurvivalRound()>=20 && game.getPlantCooldown(PlantType.TALL_NUT)==0 && game.getSunshine()>=TallNut.COST){game.shovel(ladder.getRow(),ladder.getCol());supportedPlant(game,PlantType.TALL_NUT,ladder.getRow(),ladder.getCol());}
            }
            Zombie threat=game.getZombies().stream().filter(z->z.isAlive() && z.getX()<570)
                    .min(java.util.Comparator.comparingDouble(Zombie::getX)).orElse(null);
            if(threat!=null && game.getPlantCooldown(PlantType.CHERRY_BOMB)==0){
                int col=Math.max(0,Math.min(8,(int)(threat.getX()/GameConfig.CELL_WIDTH)));
                for(int at=col;at>=Math.max(0,col-1);at--){
                    if(supportedPlant(game,PlantType.CHERRY_BOMB,threat.getRow(),at)){break;}
                }
            }
            for(int offset=0;offset<6;offset++){
                // 修补从不同的行开始，不能让全局冷却一直被上面几行抢走。
                int row=(offset+tick/37)%6;final int lane=row;
                if(game.getSurvivalRound()>=14 && game.isWaterRow(row)){
                    if(game.getPlant(row,1) instanceof Peashooter){game.shovel(row,1);}
                    supportedPlant(game,PlantType.CATTAIL,row,1);
                }
                if(game.getSurvivalRound()>=18 && game.isWaterRow(row)){
                    if(game.getPlant(row,3) instanceof Torchwood){game.shovel(row,3);}
                    supportedPlant(game,PlantType.CATTAIL,row,3);
                    if(game.getSurvivalRound()>=20){
                        if(game.getPlant(row,0) instanceof Sunflower){game.shovel(row,0);}
                        supportedPlant(game,PlantType.CATTAIL,row,0);
                    }
                }
                if(game.getZombies().stream().noneMatch(z->z.isAlive() && z.getRow()==lane && z.getX()<100)){
                    supportedPlant(game,PlantType.SUNFLOWER,row,0);
                }
                if(game.getSurvivalRound()>=14 && !game.isWaterRow(row)){
                    if(game.getPlant(row,0) instanceof Sunflower && game.getPlantCooldown(PlantType.TALL_NUT)==0 && game.getSunshine()>=TallNut.COST){game.shovel(row,0);}
                    supportedPlant(game,PlantType.TALL_NUT,row,0);
                }
                supportedPlant(game,PlantType.PEASHOOTER,row,1);
                supportedPlant(game,PlantType.REPEATER,row,2);
                if(game.getSunshine()>=225){supportedPlant(game,PlantType.TORCHWOOD,row,3);}
                if(game.getSunshine()>=450){
                    if(game.getSurvivalRound()<8){supportedPlant(game,PlantType.REPEATER,row,4);}
                    if(game.getPlant(row,2) instanceof Repeater){game.plant(PlantType.GATLING_PEA,row,2);}
                }
                if(game.getSurvivalRound()>=5 && game.getSunshine()>=650){
                    if(!dense){supportedPlant(game,PlantType.REPEATER,row,5);}
                    supportedPlant(game,PlantType.TORCHWOOD,row,6);
                    for(int col:new int[]{4,5}){
                        if(game.getPlant(row,col) instanceof Repeater){game.plant(PlantType.GATLING_PEA,row,col);}
                    }
                    supportedPlant(game,PlantType.WALL_NUT,row,7);
                }
                if(game.getSurvivalRound()>=8){
                    if(game.getSunshine()>=500 && game.getPlantCooldown(PlantType.MELON_PULT)==0 && (game.getPlant(row,4) instanceof Peashooter || game.getPlant(row,4) instanceof Repeater || game.getPlant(row,4) instanceof GatlingPea)){game.shovel(row,4);}
                    supportedPlant(game,PlantType.MELON_PULT,row,4);
                    if(game.getPlant(row,4) instanceof MelonPult){game.plant(PlantType.WINTER_MELON,row,4);}
                }
                if(dense && game.getSunshine()>=800){
                    // 扎实的范围火力比单条豌豆射线更能扛住新的混编大队。
                    for(int col:new int[]{1,5,6}){
                        if(col==1 && game.isWaterRow(row)){continue;}
                        Plant base=game.getPlant(row,col);
                        if(base instanceof Repeater && game.getPlantCooldown(PlantType.MELON_PULT)==0){game.shovel(row,col);}
                        supportedPlant(game,PlantType.MELON_PULT,row,col);
                        if(game.getPlant(row,col) instanceof MelonPult){game.plant(PlantType.WINTER_MELON,row,col);}
                    }
                }
                if(game.getSurvivalRound()>=20 && java.util.stream.IntStream.range(0,6).filter(r->!game.isWaterRow(r)).allMatch(r->game.getPlant(r,0) instanceof TallNut)){
                    if(game.getPlant(row,7) instanceof WallNut && game.getPlantCooldown(PlantType.TALL_NUT)==0 && game.getSunshine()>=TallNut.COST){game.shovel(row,7);}
                    supportedPlant(game,PlantType.TALL_NUT,row,7);
                }
            }
            game.update(.02);game.drainEvents();
        }
        check(game.getState()==GameState.WON && game.getSurvivalRound()==game.getSurvivalRounds(),
                "正常资源一百天通关，状态="+game.getState()+"，第"+game.getSurvivalRound()+"天，remaining="+game.getZombies().stream().filter(z->z.getX()<150).map(z->z.getClass().getSimpleName()+":"+z.getRow()+"@"+z.getX()+"/"+z.getHealth()).toList()+", board="+java.util.stream.IntStream.range(0,6).mapToObj(row->java.util.stream.IntStream.range(0,9).mapToObj(col->game.getPlant(row,col)==null?"-":game.getPlant(row,col).getType().name()).toList()).toList());
        System.out.println("PASS: natural-resource pool survival, all forty days");
    }
    private static void useBacklineCannons(GameModel game){
        if(game.getSurvivalRound()<22){return;}
        boolean preparing=game.isPlantAvailable(PlantType.COB_CANNON);
        for(int row=2;row<=3;row++){
            Plant plant=game.getPlant(row,0);
            if(plant instanceof CobCannon cannon){
                if(cannon.isReady() && game.getCobProjectiles().isEmpty()){
                    fireAtMostUrgentCluster(game,cannon);
                }
            }else if(preparing && game.getSunshine()>1000){
                for(int col=0;col<=1;col++){
                    if(game.getPlant(row,col) instanceof Cattail && game.getPlantCooldown(PlantType.KERNEL_PULT)==0){
                        game.shovel(row,col);
                    }
                    supportedPlant(game,PlantType.KERNEL_PULT,row,col);
                }
                if(game.getPlant(row,0) instanceof KernelPult && game.getPlant(row,1) instanceof KernelPult){
                    game.plant(PlantType.COB_CANNON,row,0);
                }
            }
        }
    }
    private static void fireAtMostUrgentCluster(GameModel game,CobCannon cannon){
        var threats=game.getZombies().stream().filter(z->z.isAlive() && !z.isUnderground() && z.getX()<590).toList();
        Zombie target=null;
        double best=2.5;
        for(Zombie candidate:threats){
            double score=candidate.getX()<180?3:candidate.getX()<320?1:0;
            for(Zombie other:threats){
                if(Math.abs(other.getRow()-candidate.getRow())<=1 && Math.abs(other.getX()-candidate.getX())<112){
                    score+=other instanceof GargantuarZombie?2.2:other instanceof FootballZombie?1.3:.65;
                }
            }
            if(score>best){target=candidate;best=score;}
        }
        if(target!=null){
            double x=Math.max(0,target.getX()-(target.isEating()?0:target.getMovementSpeed()*1.8));
            game.fireCobCannon(cannon,x,(target.getRow()+.5)*GameConfig.CELL_HEIGHT);
        }
    }
    private static boolean supportedPlant(GameModel game,PlantType type,int row,int col){
        if(game.getPlant(row,col)!=null || game.getPlantCooldown(type)>0){return false;}
        if(game.isWaterRow(row) && game.getLilyPad(row,col)==null
                && (game.getSunshine()<type.getCost()+LilyPad.COST || !game.plant(PlantType.LILY_PAD,row,col))){return false;}
        return game.plant(type,row,col);
    }
    private static void capture(GamePanel panel)throws Exception{
        ImageIO.write(render(panel),"png",Path.of("out/pool-survival.png").toFile());
    }
    private static BufferedImage render(GamePanel panel){
        BufferedImage frame=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=frame.createGraphics();panel.paint(g);g.dispose();
        return frame;
    }
    private static void tapCard(GamePanel panel,int slot){tap(panel,GamePanel.CARD_X+slot*GamePanel.CARD_SPACING+20,GamePanel.CARD_Y+28);}
    private static void tapCell(GamePanel panel,int row,int col){
        tap(panel,panel.fieldViewX((col+.5)*GameConfig.CELL_WIDTH),panel.fieldViewY((row+.5)*GameConfig.CELL_HEIGHT));
    }
    private static void tap(GamePanel panel,int x,int y){
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/GamePanel.WIDTH,
                y*panel.getHeight()/GamePanel.HEIGHT,1,false,MouseEvent.BUTTON1));
    }
    private static void move(GamePanel panel,int x,int y){
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_MOVED,0,0,x*panel.getWidth()/GamePanel.WIDTH,
                y*panel.getHeight()/GamePanel.HEIGHT,0,false,MouseEvent.NOBUTTON));
    }
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean ok,String label){if(!ok){throw new AssertionError(label);}}
}
