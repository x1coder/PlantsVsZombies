package pvz;
import java.util.*;
import pvz.model.*;
/** 真实布阵连续通六关；检查预览冻结、四次奖励点击及失败声音顺序。 */
public final class CampaignModelTest {
    private CampaignModelTest() { }
    public record Run(double seconds, List<GameEvent> events) { }
    public static void finishIntro(GameModel game) {
        for(int tick=0;tick<2000 && game.getState()==GameState.INTRO;tick++){
            if(game.isChoosingSeeds()){check(pvz.SeedTestSupport.confirm(game),"冒险当前已解锁卡片可确认");}game.update(.02);
        }
        check(game.getState()!=GameState.INTRO,"确认卡片后预览必须结束");
    }
    public static Run playLevel(GameModel game, boolean collectEvents) {
        finishIntro(game);List<GameEvent> events = new ArrayList<>();
        for (int tick = 0; tick < (game.isNight()?30000:20000) && game.getState() == GameState.RUNNING; tick++) {
            if(game.isPlantAvailable(PlantType.GRAVE_BUSTER) && game.getSunshine()>=275 && game.getElapsed()>75
                    && game.getPlantCooldown(PlantType.GRAVE_BUSTER)<=0){
                for(var grave:game.getGraves()){
                    if(game.getPlant(grave.row(),grave.col())==null && game.plant(PlantType.GRAVE_BUSTER,grave.row(),grave.col())){break;}
                }
            }
            if(game.isPlantAvailable(PlantType.PUFF_SHROOM) && game.getPlantCooldown(PlantType.PUFF_SHROOM)<=0){
                if(game.getLevel().getNumber()>=10){
                    for(Zombie zombie:game.getZombies()){
                        if(zombie.isAlive() && zombie.getX()>=55 && zombie.getX()<380){
                            int cell=(int)((zombie.getX()-55)/GameConfig.CELL_WIDTH);
                            // 本夹具沿用铺开阵地的策略；同种补种由专项测试覆盖，避免挤占其他路线的卡片冷却。
                            if(game.getPlant(zombie.getRow(),cell)==null && game.plant(PlantType.PUFF_SHROOM,zombie.getRow(),cell)){break;}
                        }
                    }
                }
                for(int row=0;row<5;row++){final int lane=row;if(game.getZombies().stream().anyMatch(z->z.isAlive() && z.getRow()==lane && z.getX()<570)){continue;}if(game.getPlant(row,5)==null && game.plant(PlantType.PUFF_SHROOM,row,5)){break;}}
            }
            if(game.isPlantAvailable(PlantType.FUME_SHROOM) && game.getSunshine()>=75 && game.getPlantCooldown(PlantType.FUME_SHROOM)<=0){
                Zombie target=game.getZombies().stream().filter(z->z instanceof ScreenDoorZombie && z.isAlive() && z.getX()<790).min(Comparator.comparingDouble(Zombie::getX)).orElse(null);
                if(target==null && game.getLevel().getNumber()>=12 && game.getSunshine()>=125){
                    int[] crowd=new int[5];
                    for(Zombie z:game.getZombies()){if(z.isAlive() && z.getX()>=320 && z.getX()<790){crowd[z.getRow()]++;}}
                    for(Zombie z:game.getZombies()){
                        if(z.isAlive() && z.getX()>=320 && z.getX()<790 && crowd[z.getRow()]>=2
                                && (target==null || z.getX()<target.getX())){target=z;}
                    }
                }
                if(target!=null){
                    for(int col=4;col>=0;col--){
                        // 随机大波可能把铁门推到后场，允许用75阳光把资源菇换成穿盾攻击。
                        if(col<2 && game.getPlant(target.getRow(),col) instanceof SunShroom
                                && target.getX()>(col+.5)*GameConfig.CELL_WIDTH+50){game.shovel(target.getRow(),col);}
                        if(target.getX()>(col+.5)*GameConfig.CELL_WIDTH+50 && game.getPlant(target.getRow(),col)==null && game.plant(PlantType.FUME_SHROOM,target.getRow(),col)){break;}
                    }
                }
            }
            boolean reserveWall=game.isNight() && game.getSunshine()<75 && game.getPlantCooldown(PlantType.WALL_NUT)<=0 && game.getZombies().stream().anyMatch(z->z.isAlive() && z.getX()<260);
            if(game.isNight() && !reserveWall && game.getPlantCooldown(PlantType.SUN_SHROOM)<=0 && game.getSunshine()>=25){
                for(int col=0;col<2;col++){boolean planted=false;for(int row=0;row<5;row++){
                    final int lane=row;final double danger=(col+.5)*GameConfig.CELL_WIDTH+60;
                    if(game.getZombies().stream().anyMatch(z->z.isAlive() && z.getRow()==lane && z.getX()<=danger)){continue;}
                    if(game.getPlant(row,col)==null && game.plant(PlantType.SUN_SHROOM,row,col)){planted=true;break;}
                }if(planted){break;}}
            }
            for (Sun sun : game.getSuns().toArray(new Sun[0])) { game.collectSun(sun.getX(), sun.getY()); }
            if(game.isPlantAvailable(PlantType.ICE_SHROOM) && game.getSunshine()>=75
                    && game.getPlantCooldown(PlantType.ICE_SHROOM)<=0
                    && game.getZombies().stream().filter(z->z.isAlive() && z.getX()<390).count()>=3){
                for(int row=0;row<5;row++){if(game.getPlant(row,3)==null && game.plant(PlantType.ICE_SHROOM,row,3)){break;}}
            }
            if(game.isNight() && game.getSunshine()>=25 && game.getPlantCooldown(PlantType.POTATO_MINE)<=0){
                Zombie threat=game.getZombies().stream().filter(z->z.isAlive()).min(Comparator.comparingDouble(Zombie::getX)).orElse(null);
                if(threat!=null){for(int col=7;col>=0;col--){double center=(col+.5)*GameConfig.CELL_WIDTH;if(threat.getX()-center>=240 && game.getPlant(threat.getRow(),col)==null && game.plant(PlantType.POTATO_MINE,threat.getRow(),col)){break;}}}
            }
            if(game.isNight() && game.getSunshine()>=50 && game.getPlantCooldown(PlantType.WALL_NUT)<=0){
                Zombie threat=game.getZombies().stream().filter(z->z.isAlive() && z.getX()<650).min(Comparator.comparingDouble(Zombie::getX)).orElse(null);
                if(threat!=null){
                    int row=threat.getRow(),col=Math.min(5,(int)((threat.getX()-60)/GameConfig.CELL_WIDTH));
                    if(col>=3 && game.getPlant(row,2) instanceof Peashooter && game.getPlant(row,col)==null){
                        game.plant(PlantType.WALL_NUT,row,col);
                    }else if(game.isNight() && threat.getX()>=68 && threat.getX()<260){
                        // 临门时把空位或产阳光的位置换成坚果，为补种攻击植物争取时间。
                        Plant blocker=game.getPlant(row,col);
                        if(blocker instanceof SunShroom && !game.hasGraveAt(row,col)){game.shovel(row,col);}
                        if(game.getPlant(row,col)==null){game.plant(PlantType.WALL_NUT,row,col);}
                    }
                }
            }
            if(game.isPlantAvailable(PlantType.DOOM_SHROOM) && game.getSunshine()>=125
                    && game.getPlantCooldown(PlantType.DOOM_SHROOM)==0){
                var danger=game.getZombies().stream().filter(z->z.isAlive() && z.getX()<610).toList();
                if(danger.size()>=3 || danger.stream().anyMatch(z->z.getX()<150)){
                    Zombie target=danger.stream().min(Comparator.comparingDouble(Zombie::getX)).orElseThrow();
                    int col=Math.max(0,Math.min(7,(int)(target.getX()/GameConfig.CELL_WIDTH)));
                    for(int i=col;i<=Math.min(8,col+1);i++){
                        if(game.getPlant(target.getRow(),i) instanceof PuffShroom){game.shovel(target.getRow(),i);}
                        if(game.plant(PlantType.DOOM_SHROOM,target.getRow(),i)){break;}
                    }
                }
            }
            if(game.getLevel().getNumber()>=7 && game.getSunshine()>=150 && game.getPlantCooldown(PlantType.CHERRY_BOMB)<=0){
                int bombLine=game.isNight()?370:520;
                Zombie threat=game.getZombies().stream().filter(z->z.isAlive() && z.getX()<bombLine).min(java.util.Comparator.comparingDouble(Zombie::getX)).orElse(null);
                if(threat!=null){
                    int center=Math.max(0,Math.min(8,(int)(threat.getX()/GameConfig.CELL_WIDTH)));
                    for(int col=Math.max(0,center-1);col<=Math.min(8,center+1);col++){
                        Plant blocking=game.getPlant(threat.getRow(),col);
                        if(game.isNight() && blocking!=null && !(blocking instanceof CherryBomb)){game.shovel(threat.getRow(),col);}
                        if(game.getPlant(threat.getRow(),col)==null && game.plant(PlantType.CHERRY_BOMB,threat.getRow(),col)){break;}
                    }
                }
            }
            if(game.isPlantAvailable(PlantType.CHOMPER) && game.getSunshine()>=150 && game.getPlantCooldown(PlantType.CHOMPER)<=0){
                for(Zombie zombie:game.getZombies()){
                    if(zombie.isAlive() && zombie.getX()<800
                            && (zombie instanceof FootballZombie || game.isNight() && zombie instanceof BucketheadZombie)){
                        int col=(int)((zombie.getX()-(game.isNight()?75:80))/GameConfig.CELL_WIDTH-.5);
                        if(!game.isNight()){col=Math.max(4,Math.min(7,col));}
                        if(col>=0 && col<8 && game.getPlant(zombie.getRow(),col)==null
                                && game.plant(PlantType.CHOMPER,zombie.getRow(),col)){break;}
                    }
                }
            }
            if(game.getLevel().getNumber()>=5 && game.getPlantCooldown(PlantType.WALL_NUT)<=0 && game.getSunshine()>=50){
                for(Zombie z:game.getZombies()){if((z instanceof BucketheadZombie || z instanceof ScreenDoorZombie) && z.isAlive() && game.getPlant(z.getRow(),5)==null){game.plant(PlantType.WALL_NUT,z.getRow(),5);break;}}
            }
            if (game.isPlantAvailable(PlantType.SUNFLOWER) && game.getPlantCooldown(PlantType.SUNFLOWER) <= 0 && game.getSunshine() >= Sunflower.COST) {
                for (int row = game.getLevel().getFirstRow(); row < Math.min(5, game.getLevel().getFirstRow() + (game.getLevel().getNumber()>=4 ? 5 : 2)); row++) {
                    final int lane=row;
                    if(game.getZombies().stream().anyMatch(z->z.isAlive() && z.getRow()==lane && z.getX()<=100)){continue;}
                    if (game.getPlant(row, 0) == null) { game.plantSunflower(row, 0);break; }
                }
            }
            if (game.getPlantCooldown() <= 0 && game.getSunshine() >= Peashooter.COST) {
                boolean planted = false;
                Integer[] defenseRows={0,1,2,3,4};
                if(game.isNight()){
                    double[] nearest={9999,9999,9999,9999,9999};
                    for(Zombie zombie:game.getZombies()){
                        if(zombie.isAlive()){nearest[zombie.getRow()]=Math.min(nearest[zombie.getRow()],zombie.getX());}
                    }
                    Arrays.sort(defenseRows,Comparator.comparingDouble(row->nearest[row]));
                }
                for (int col = game.isNight()?2:1; col <= (game.getLevel().getNumber()>=5?4:game.getLevel()==LevelConfig.FOURTH?3:2) && !planted; col++) {
                    for (int row : defenseRows) {
                        if (game.isRowActive(row) && game.getPlant(row, col) == null) {
                            final int activeRow=row;if(game.isNight() && game.getZombies().stream().noneMatch(z->z.isAlive() && z.getRow()==activeRow)){continue;}
                            final int lane=row,cell=col;double center=(cell+.5)*GameConfig.CELL_WIDTH;
                            if(game.getZombies().stream().anyMatch(z->z.isAlive() && z.getRow()==lane && z.getX()<center && (game.isNight() || z.getX()>=center-47))){continue;}
                            PlantType type=game.isNight()?(game.getSunshine()>=325 && game.isPlantAvailable(PlantType.REPEATER)?PlantType.REPEATER:PlantType.PEASHOOTER):game.getLevel().getNumber()>=7?col==2?PlantType.SNOW_PEA:game.isPlantAvailable(PlantType.REPEATER)?PlantType.REPEATER:PlantType.PEASHOOTER:game.getLevel()==LevelConfig.SIXTH && col==1 && row==2?PlantType.SNOW_PEA:PlantType.PEASHOOTER;
                            planted = game.plant(type,row,col);if (planted) { break; }
                        }
                    }
                }
            }
            game.update(.02);if (collectEvents) { events.addAll(game.drainEvents()); }
        }
        check(game.getState() == GameState.WON, "真实布阵必须通过第" + game.getLevel().getNumber() + "关，state="+game.getState()+"，seconds="+game.getElapsed()+"，sun="+game.getSunshine()+"，remaining="+game.getZombies().stream().map(z->z.getRow()+":"+z.getX()+"/"+z.getName()).toList());
        return new Run(game.getElapsed(), events);
    }
    public static void main(String[] args) {
        GameModel game = new GameModel(pvz.model.LevelConfig.FIRST,42L);game.startIntro();List<Double> times = new ArrayList<>();List<Long> mowerUses=new ArrayList<>();
        for (LevelConfig level : LevelConfig.values()) {
            check(game.getLevel() == level && game.getState() == GameState.INTRO, "每关先看僵尸");
            check(game.getMowers().size() == (level.hasMowers() ? level.getRowCount() : 0), "按关卡设置车");
            check(level.getPlants().size() == level.getNumber(), "每关只新增一张植物卡");
            check(!game.isLevelSelectionUnlocked() && !game.selectLevel(LevelConfig.EIGHTH),"首次完整通关前禁止选关");
            check(!game.advanceLevel() && !game.plantPeashooter(2, 0), "过场不能切关或种植");
            step(game, 3.5);check(Math.abs(game.getIntroPan() + 220) < 1e-8, "镜头右看到街道");
            check(game.getElapsed() == 0 && game.getWaves().getSpawned() == 0 && game.getSuns().isEmpty(), "过场不出怪、不产阳光");
            game.togglePause();double time = game.getIntroTime();step(game, 1);check(game.getIntroTime() == time, "暂停冻结预览");game.togglePause();
            finishIntro(game);check(game.getElapsed() == 0 && game.getSunshine() == 300, "回到草坪才计时");
            if (level.getNumber() < 3) { check(!game.plant(PlantType.CHERRY_BOMB, 2, 0), "前两关拒绝炸弹"); }
            Run run = playLevel(game, true);times.add(run.seconds());
            check(game.getDefeated() == game.getWaves().getTotalZombies()+game.getGraveSpawned(), "消灭全部僵尸");
            mowerUses.add(game.getMowers().stream().filter(mower->!mower.isReady()).count());
            check(count(run.events(), GameEvent.HUGE_WAVE) == level.getHugeWaveCount(), "每关按配置预警1至4次，第一关无大波");
            check(count(run.events(), GameEvent.FINAL_WAVE) == (level.hasHugeWaves() ? 1 : 0), "第一关无最终波提示");
            check(!game.advanceLevel() && game.isRewardPacketVisible(), "不能提前跳过草坪奖励");
            step(game, 8);check(game.getVictoryTime() == 0 && game.getVictoryFlash() == 0, "等待点击，不自动变白");
            check(game.collectRewardPacket() && !game.collectRewardPacket(), "每关奖励只领取一次");
            step(game, 3.8);double previous = 0;
            for (int i = 0; i < 100; i++) { game.update(.02);check(game.getVictoryFlash() >= previous, "白光逐渐增强");previous = game.getVictoryFlash(); }
            check(game.getVictoryFlash() > .98 && !game.isAwardVisible(), "全白前不露出奖励");step(game, .3);
            check(!game.canAdvanceLevel() && game.isAwardVisible() == (level.getReward() != null), "前两关分别奖励，淡入不可跳过");
            check(count(game.drainEvents(), GameEvent.UNLOCK) == (level.getReward() == null ? 0 : 1), "每种解锁只报告一次");
            step(game, 1);check(game.getElapsed() == run.seconds(), "奖励不推进战斗");
            if (level.next() != null) { check(game.advanceLevel(), "顺序进入下一关"); } else { check(!game.advanceLevel() && game.isLevelSelectionUnlocked(), "2-6领奖后开放选关"); }
        }
        check(game.isSunflowerUnlocked() && game.isCherryUnlocked() && game.isPotatoUnlocked(), "保留解锁");game.reset();check(game.getLevel() == LevelConfig.FOURTEENTH && game.isPlantAvailable(PlantType.DOOM_SHROOM), "重开保留当前夜间关");
        game.startNewCampaign();check(!game.isSunflowerUnlocked() && !game.isCherryUnlocked() && !game.isPotatoUnlocked(), "重新冒险清除解锁");finishIntro(game);game.drainEvents();
        game.pickShovel();check(game.drainEvents().equals(List.of(GameEvent.SHOVEL_PICK)), "拿铲独立事件");game.plantPeashooter(2, 0);game.drainEvents();check(game.shovel(2, 0), "第一关可铲植物");
        check(game.drainEvents().equals(List.of(GameEvent.SHOVEL)), "铲除事件独立");verifyTutorial();verifyLossSequence();
        check(game.isLevelSelectionUnlocked(),"重新冒险保留自由选关权限");
        System.out.println("PASS: fourteen-level campaign " + times + ", mower uses "+mowerUses+", day/night economy, thirteen clicked reward pages, locked first run, frozen intro, staged loss audio");
    }
    private static void verifyTutorial() {
        GameModel game = new GameModel(pvz.model.LevelConfig.FIRST,42L);game.start();int normals = 0;
        while (game.getState() == GameState.RUNNING) {
            game.update(.02);check(game.getMowers().isEmpty() && !game.getWaves().isHugeWaveWarning(), "第一关始终无车无大波");
            for (Zombie zombie : game.getZombies()) {
                if (!zombie.isAlive()) { continue; }check(zombie instanceof NormalZombie && zombie.getRow() == 2, "只有中间行普通僵尸");normals++;zombie.takeDamage(zombie.getHealth());
            }
        }
        check(normals == 6, "六只普通僵尸");GameModel undefended = new GameModel(pvz.model.LevelConfig.FIRST,42L);undefended.start();step(undefended, 180);check(undefended.getState() == GameState.LOST, "不防守会失败");
    }
    private static void verifyLossSequence() {
        GameModel game = new GameModel(pvz.model.LevelConfig.FIRST,42L);game.start();game.addZombie(new NormalZombie(2, GameConfig.HOUSE_ENTRY_X));game.update(.02);
        check(game.drainEvents().equals(List.of(GameEvent.DEFEAT)), "进屋先播失败音乐");double frozen = game.getElapsed();List<GameEvent> sequence = new ArrayList<>();
        for (int i = 0; i < 560; i++) { game.update(.02);sequence.addAll(game.drainEvents()); }
        check(sequence.equals(List.of(GameEvent.BRAIN_BITE, GameEvent.BRAIN_BITE, GameEvent.LOSE)), "两次吃脑后NO，各触发一次");
        check(game.isLossInteractive() && game.getElapsed() == frozen, "失败过场结束可操作，战斗冻结");
    }
    private static long count(List<GameEvent> events, GameEvent event) { return events.stream().filter(e -> e == event).count(); }
    private static void step(GameModel game, double seconds) { for (int i = 0; i < (int)Math.ceil(seconds / .02); i++) { game.update(.02); } }
    private static void check(boolean value, String message) { if (!value) { throw new AssertionError(message); } }
}
