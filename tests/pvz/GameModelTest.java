package pvz;

import pvz.model.*;

/** 无需 JUnit。真实推进模型，验证课设关键规则，而不是只检查方法能否调用。 */
public final class GameModelTest {
    private static int passed;

    private GameModelTest() { }

    public static void main(String[] args) {
        initialStateAndPlacement();
        insufficientSun();
        pauseAndReset();
        sunshineLifecycle();
        shootingAndCollision();
        sweptCollisionHitsOnlyNearest();
        zombieEatingAndPlantRemoval();
        soundEvents();
        sunflowersAndIndependentCooldowns();
        halfHealthAndEffects();
        mixedWaves();
        rapidSunCollection();
        coneDamageStages();
        sunFadeAndEatingPause();
        naturalLoss();
        completeWin();
        mowerRescueAndReuse();
        shovelRules();
        plantActionTiming();
        originalSunMotion();
        frontZombieShieldsFollowers();
        houseEntryAndSynchronizedFlags();
        System.out.println("PASS: " + passed + " scenario groups");
    }

    private static void coneDamageStages() {
        GameModel game = running();
        ConeheadZombie zombie = new ConeheadZombie(2, 600);
        game.addZombie(zombie);
        check(zombie.getConeStage() == 0, "完整路障");
        zombie.takeDamage(40);
        check(zombie.getConeStage() == 0, "还未跨第一阈值不掉块");
        zombie.takeDamage(20); step(game, .02);
        check(zombie.getConeStage() == 1 && zombie.getHealth() == 100, "切换第一张受损图，本体仍满血");
        check(game.getEffects().isEmpty(), "路障中途受损只换图，不切片掉落");
        zombie.takeDamage(40); step(game, .02);
        check(zombie.getConeStage() == 2 && zombie.hasCone(), "第二张受损图仍有护甲");
        check(game.getEffects().isEmpty(), "重度破损仍不分块掉帽");
        zombie.takeDamage(40); step(game, .02);
        check(zombie.getConeStage() == 3 && !zombie.hasCone() && zombie.getHealth() == 100, "护甲耗尽后转普通");
        check(game.getEffects().stream().filter(e -> e.getKind() == VisualEffect.Kind.CONE_DROP).count() == 1,
                "最后的破损帽整体只掉一次");
        step(game, .1);
        check(game.getEffects().size() == 1, "不重复掉帽");
        passed++;
    }

    private static void sunFadeAndEatingPause() {
        GameModel game = running();
        Zombie zombie = new FlagZombie(1, 500);
        game.addZombie(zombie); step(game, WalkMotion.STRIDE / zombie.getSpeed());
        check(Math.abs(500 - zombie.getX() - zombie.getSpeed() * game.getElapsed()) < .3,
                "原版动作曲线的完整步行周期平均速度仍为13像素/秒");
        double position = zombie.getX(), phase = zombie.getWalkPhase();
        game.togglePause(); step(game, 2);
        check(zombie.getX() == position && zombie.getWalkPhase() == phase, "暂停同时冻结位置和动作相位");
        GameModel eating = running();
        eating.plantPeashooter(2, 1);
        Zombie blocked = new NormalZombie(2, eating.getPlant(2, 1).getX() + 47);
        eating.addZombie(blocked); step(eating, .2);
        check(blocked.isEating() && Math.abs(blocked.getX() - eating.getPlant(2, 1).getX() - 47) < 1e-8,
                "啃食时不再前进");
        Sun[] suns = {new Sun(100, 100), Sun.fromPlant(new Sunflower(0, 0))};
        for (Sun sun : suns) {
            sun.update(Sun.LIFETIME - Sun.FADE_SECONDS);
            check(sun.getOpacity() == 1 && !sun.isExpired(), "淡出前完整显示");
            sun.update(1);
            check(Math.abs(sun.getOpacity() - .5) < .001, "天空/向日葵阳光最后2秒都淡出");
            sun.update(1);
            check(sun.isExpired() && sun.getOpacity() == 0, "8秒到期透明并移除");
        }
        GameModel garden = running(); garden.plantSunflower(2, 0); step(garden, 6.2);
        Sun plantSun = garden.getSuns().stream().filter(s -> s.getValue() == 25).findFirst().orElseThrow();
        step(garden, Sun.LIFETIME - 1.3);
        float alpha = plantSun.getOpacity();
        check(alpha > 0 && alpha < 1, "向日葵阳光在场景中进入淡出期");
        garden.togglePause(); step(garden, 5);
        check(plantSun.getOpacity() == alpha, "暂停时阳光淡出也冻结");
        garden.togglePause(); step(garden, 2);
        check(!garden.getSuns().contains(plantSun), "向日葵阳光到期同样从场景移除");
        check(garden.getSuns().stream().noneMatch(s -> s.getValue() == 25), "旧阳光到期早于下一次产出，不会重叠掩盖消失");
        passed++;
    }

    private static void initialStateAndPlacement() {
        GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L);
        check(game.getState() == GameState.READY, "初始状态应为准备");
        check(!game.plantPeashooter(0, 0), "开始前不能种植");
        step(game, 10);
        check(game.getElapsed() == 0, "准备阶段不计时");
        game.start();
        step(game, 0.5);
        check(game.getState() == GameState.RUNNING, "开局空场不能直接判胜");
        check(!game.plantPeashooter(-1, 0), "拒绝越界种植");
        check(!game.plantPeashooter(5, 9), "拒绝右下越界");
        check(game.plantPeashooter(0, 0), "合法种植成功");
        check(game.getPlant(0, 0) instanceof Peashooter, "基类数组保存具体子类");
        check(game.getSunshine() == 200, "种植正确扣费");
        check(!game.plantPeashooter(0, 0), "拒绝重复占格");
        check(!game.plantPeashooter(1, 0), "冷却期间不能种植");
        check(game.getSunshine() == 200, "失败不扣阳光");
        step(game, 4.1);
        check(game.plantPeashooter(1, 0), "冷却完毕恢复种植");
        passed++;
    }

    private static void insufficientSun() {
        GameModel game = running();
        for (int row = 0; row < 3; row++) {
            check(game.plantPeashooter(row, 0), "前三株可用初始阳光种植");
            step(game, 4.1);
        }
        check(game.getSunshine() == 0, "初始阳光耗尽");
        check(!game.plantPeashooter(3, 0), "不收集阳光时无法继续种植");
        check(game.getPlant(3, 0) == null, "失败没有生成植物");
        passed++;
    }

    private static void pauseAndReset() {
        GameModel game = running();
        game.plantPeashooter(0, 0);
        step(game, 9);
        check(game.plantPeashooter(1, 0), "暂停前再次种植，确保正在冷却");
        double time = game.getElapsed();
        double cooldown = game.getPlantCooldown();
        Zombie zombie = game.getZombies().get(0);
        double x = zombie.getX();
        Sun sun = game.getSuns().get(0);
        double y = sun.getY();
        game.togglePause();
        step(game, 20);
        check(game.getElapsed() == time && game.getPlantCooldown() == cooldown, "暂停冻结时间和冷却");
        check(zombie.getX() == x && sun.getY() == y, "暂停冻结僵尸和阳光");
        check(!game.collectSun(sun.getX(), sun.getY()), "暂停不能收集阳光");
        check(!game.plantPeashooter(1, 1), "暂停不能种植");
        game.togglePause();
        step(game, 0.1);
        check(zombie.getX() < x, "继续后恢复移动");
        game.reset();
        check(game.getState() == GameState.READY && game.getElapsed() == 0, "重置时间和状态");
        check(game.getZombies().isEmpty() && game.getProjectiles().isEmpty() && game.getSuns().isEmpty(), "重置实体");
        check(game.getPlant(0, 0) == null && game.getSunshine() == 300, "重置植物和阳光");
        check(game.getWaves().getSpawned() == 0 && game.getDefeated() == 0, "重置波次和击杀数");
        passed++;
    }

    private static void sunshineLifecycle() {
        GameModel game = running();
        step(game, 4.1);
        check(game.getSuns().size() == 1, "自动生成首个阳光");
        Sun sun = game.getSuns().get(0);
        check(game.collectSun(sun.getX(), sun.getY()), "点击收集");
        check(game.getSunshine() == 350 && game.getSuns().isEmpty(), "收集增加50并移除");
        check(!game.collectSun(sun.getX(), sun.getY()), "不能重复收集");
        step(game, 5);
        Sun expiring = game.getSuns().get(0);
        step(game, 14.1);
        check(!game.getSuns().contains(expiring), "阳光超时移除");
        passed++;
    }

    private static void shootingAndCollision() {
        GameModel game = running();
        game.plantPeashooter(2, 1);
        Zombie target = new NormalZombie(2, 600);
        Zombie otherRow = new NormalZombie(3, 600);
        game.addZombie(target);
        game.addZombie(otherRow);
        step(game, 0.1);
        check(game.getProjectiles().isEmpty() && ((Peashooter) game.getPlant(2, 1)).isShooting(), "先播放蓄力动作，不提前出现子弹");
        step(game, .2);
        check(game.getProjectiles().size() == 1, "吐出时刻只产生一颗真实豌豆");
        step(game, 7);
        check(!target.isAlive(), "5颗豌豆击败100生命僵尸");
        check(otherRow.getHealth() == NormalZombie.HEALTH, "不能命中其他行");
        check(!game.getZombies().contains(target) && game.getDefeated() == 1, "死亡移除并计数");
        passed++;
    }

    private static void sweptCollisionHitsOnlyNearest() {
        GameModel game = running();
        Zombie near = new NormalZombie(0, 200);
        Zombie far = new NormalZombie(0, 210);
        game.addZombie(far);
        game.addZombie(near);
        game.addProjectile(new Projectile(0, 170));
        game.update(0.1);
        check(near.getHealth() == 80 && far.getHealth() == 100, "子弹区间碰撞只命中最近目标");
        check(game.getProjectiles().isEmpty(), "命中后子弹移除");
        game.addProjectile(new Projectile(1, GameConfig.LAWN_WIDTH + 99));
        game.update(0.1);
        check(game.getProjectiles().isEmpty(), "越界子弹移除");
        passed++;
    }

    private static void zombieEatingAndPlantRemoval() {
        GameModel game = running();
        check(game.plantPeashooter(0, 2), "种植被啃食的植物");
        Plant plant = game.getPlant(0, 2);
        Zombie zombie = new NormalZombie(0, plant.getX() + 47);
        game.addZombie(zombie);
        step(game, 0.1);
        check(zombie.isEating() && plant.getHealth() == Peashooter.HEALTH-NormalZombie.BITE_DAMAGE, "接触后停下并啃食30点");
        check(!game.drainEvents().contains(GameEvent.PLANT_EATEN), "未吃完时不能触发吞噬音效");
        double x = zombie.getX();
        step(game, 4.1);
        check(game.getPlant(0, 2) == null, "4次啃食后植物死亡并移除");
        check(game.drainEvents().contains(GameEvent.PLANT_EATEN), "最后一口触发吞噬完成音效");
        step(game, 0.2);
        check(zombie.getX() < x && !zombie.isEating(), "植物死亡后恢复移动");
        check(!game.drainEvents().contains(GameEvent.PLANT_EATEN), "吃完后不重复触发吞噬音效");
        GameModel lastBite = running();
        lastBite.plantSunflower(0, 1);
        lastBite.getPlant(0, 1).takeDamage(76);
        lastBite.addZombie(new NormalZombie(0, lastBite.getPlant(0, 1).getX() + 47));
        lastBite.drainEvents();
        step(lastBite, 0.02);
        java.util.List<GameEvent> finalMouth = lastBite.drainEvents();
        check(finalMouth.contains(GameEvent.PLANT_EATEN) && !finalMouth.contains(GameEvent.BITE),
                "最后一口单独播放吞噬，不能叠加普通啃食");
        GameModel blocked = running();
        blocked.addZombie(new NormalZombie(1, 141));
        Zombie overlap = blocked.getZombies().get(0);
        check(blocked.plantPeashooter(1, 1) && blocked.getSunshine() == 200, "允许在僵尸经过的空格种植");
        step(blocked, 0.1);
        check(overlap.isEating() && overlap.getX() == 141, "重叠种植后原地啃食，不向右瞬移");
        check(blocked.getPlant(1, 1).getHealth() == Peashooter.HEALTH-NormalZombie.BITE_DAMAGE, "重叠植物实际受到啃食伤害");
        GameModel alreadyPassed = running();
        Zombie behind = new NormalZombie(0, 47);
        alreadyPassed.addZombie(behind);
        check(alreadyPassed.plantPeashooter(0, 2), "僵尸后方空格也能种植");
        step(alreadyPassed, 0.1);
        check(!behind.isEating() && behind.getX() < 47, "完全经过的植物不让僵尸回头");
        passed++;
    }

    private static void naturalLoss() {
        GameModel game = running();
        step(game, 190);
        check(game.getState() == GameState.LOST, "无防守时小推车用完，后续僵尸仍会突破失败");
        check(game.drainEvents().contains(GameEvent.LOSE), "失败应报告结束音效事件");
        double time = game.getElapsed();
        step(game, 5);
        check(game.getElapsed() == time, "失败后停止更新");
        passed++;
    }

    private static void completeWin() {
        GameModel game = running();
        check(game.plantSunflower(0, 0), "先布置资源植物");
        // 用真实资源、卡片冷却和收集接口布置五行，不跳过出怪或强制设置胜利。
        for (int i = 0; i<30000 && game.getState() == GameState.RUNNING; i++) {
            for (Sun sun : game.getSuns().toArray(new Sun[0])) { game.collectSun(sun.getX(), sun.getY()); }
            if (game.getPlant(1, 0) == null && game.getPlantCooldown(PlantType.SUNFLOWER) <= 0
                    && game.getSunshine() >= Sunflower.COST) { game.plantSunflower(1, 0); }
            if (game.getPlantCooldown() <= 0 && game.getSunshine() >= Peashooter.COST) {
                boolean planted = false;
                for (int col = 1; col <= 2 && !planted; col++) {
                    for (int row = 0; row < GameConfig.ROWS; row++) {
                        if (game.getPlant(row, col) == null && game.plantPeashooter(row, col)) { planted = true; break; }
                    }
                }
            }
            game.update(GameConfig.TICK_SECONDS);
        }
        check(game.getState() == GameState.WON, "合法布阵能赢下完整三波");
        check(game.getWaves().getSpawned() == game.getWaves().getTotalZombies() && game.getDefeated() == game.getWaves().getTotalZombies(), "30只全部生成并消灭");
        check(game.getZombies().isEmpty(), "胜利时场上为空");
        check(game.getMowers().stream().allMatch(LawnMower::isReady), "正常布阵可用植物通关，不依赖小推车代打");
        check(!game.drainEvents().contains(GameEvent.WIN) && game.isRewardPacketVisible(), "先掉落卡片，音乐等待点击");
        check(game.collectRewardPacket() && game.drainEvents().contains(GameEvent.WIN), "点击卡片报告胜利音乐事件");
        double time = game.getElapsed();
        step(game, 5);
        check(game.getElapsed() == time, "胜利后停止更新");
        System.out.printf(java.util.Locale.ROOT, "Full match victory at %.2f simulated seconds%n", time);
        passed++;
    }

    private static GameModel running() { GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L); game.start(); return game; }

    private static void sunflowersAndIndependentCooldowns() {
        GameModel game = running();
        check(game.plantPeashooter(0, 0), "射手种植成功");
        check(game.plantSunflower(1, 0), "向日葵不受射手冷却影响");
        check(game.getPlant(1, 0) instanceof Sunflower && game.getSunshine() == 150, "向日葵扣50阳光");
        check(!game.plantSunflower(1, 1), "向日葵自己的冷却生效");
        step(game, 6.1);
        Sun produced = game.getSuns().stream().filter(sun -> sun.getValue() == 25).findFirst().orElseThrow();
        check(game.getSunshine() == 150, "向日葵产阳光但不自动入账");
        check(produced.getY() > 0 && game.collectSun(produced.getX(), produced.getY()), "植物阳光从植物附近产生且可收集");
        check(game.getSunshine() == 175, "向日葵阳光实际增加25");
        step(game, 10.1);
        check(game.getSuns().stream().filter(sun -> sun.getValue() == 25).count() == 1, "10秒后再次产阳光");
        double time = game.getElapsed();
        int count = game.getSuns().size();
        game.togglePause();
        step(game, 20);
        check(game.getElapsed() == time && game.getSuns().size() == count, "暂停时向日葵停止生产");
        game.reset();
        check(game.getPlantCooldown(PlantType.SUNFLOWER) == 0, "重开清除所有卡片冷却");
        passed++;
    }

    private static void halfHealthAndEffects() {
        GameModel game = running();
        Zombie zombie = new NormalZombie(0, 300);
        zombie.takeDamage(49);
        check(!zombie.isArmLost(), "高于半血时双臂完整");
        zombie.takeDamage(1);
        check(zombie.isArmLost(), "生命恰好半血时缺臂");
        game.addZombie(zombie);
        step(game, 0.1);
        check(game.getEffects().stream().filter(e -> e.getKind() == VisualEffect.Kind.ARM_DROP).count() == 1,
                "掉臂特效只创建一次");
        zombie.takeDamage(100);
        step(game, 0.1);
        check(game.getZombies().isEmpty() && game.getDefeated() == 1, "死亡立即退出碰撞列表并计数");
        VisualEffect death = game.getEffects().stream()
                .filter(e -> e.getKind() == VisualEffect.Kind.ZOMBIE_DEATH).findFirst().orElseThrow();
        double age = death.getAge();
        check(death.wasArmLost() && death.getPoseTime() > 0, "死亡效果保存最后的姿态状态与动画时间");
        game.togglePause();
        step(game, 5);
        check(death.getAge() == age, "暂停冻结死亡特效");
        game.togglePause();
        step(game, 2);
        check(game.getEffects().isEmpty(), "特效播放完成自动移除");
        ConeheadZombie cone = new ConeheadZombie(1, 500);
        cone.takeDamage(120);
        check(cone.getArmor() == 20 && cone.getHealth() == 100 && !cone.isArmLost(),
                "护甲先承伤，本体满血，帽子受损不应让本体掉臂");
        cone.takeDamage(20);
        check(!cone.hasCone() && cone.getHealth() == 100 && cone.getMaxHealth() == 100,
                "破甲后是完整的100血本体");
        check(cone.getName().equals("普通僵尸") && cone.getSpeed() == NormalZombie.SPEED,
                "名称与速度均转为普通僵尸");
        cone.takeDamage(40);
        check(!cone.isArmLost(), "本体60生命不能提前掉臂");
        cone.takeDamage(10);
        check(cone.isArmLost(), "本体降至50才掉臂");
        cone.takeDamage(50);
        check(!cone.isAlive(), "140护甲加100生命总耐久240");
        ConeheadZombie overflow = new ConeheadZombie(2, 600);
        overflow.takeDamage(150);
        check(overflow.getArmor() == 0 && overflow.getHealth() == 90, "溢出护甲的伤害准确传递给本体");
        GameModel broken = running();
        broken.addZombie(overflow);
        step(broken, 0.02);
        check(broken.getEffects().stream().filter(e -> e.getKind() == VisualEffect.Kind.CONE_DROP).count() == 1,
                "帽子只掉落一次");
        check(broken.drainEvents().contains(GameEvent.ARMOR_BREAK), "破甲音效事件生效");
        step(broken, 0.02);
        check(!broken.drainEvents().contains(GameEvent.ARMOR_BREAK), "破甲不重复报告");
        game.reset();
        check(game.getEffects().isEmpty(), "重开清空特效");
        GameModel simultaneous = running();
        simultaneous.addZombie(new NormalZombie(0, GameConfig.HOUSE_ENTRY_X)); // 已走到房屋入口
        Zombie alsoDead = new NormalZombie(1, 400);
        alsoDead.takeDamage(100);
        simultaneous.addZombie(alsoDead);
        step(simultaneous, 0.02);
        check(simultaneous.getState() == GameState.LOST && simultaneous.getDefeated() == 1
                && !simultaneous.getZombies().contains(alsoDead), "突破与死亡同帧时仍应正确清理尸体");
        passed++;
    }

    private static void mixedWaves() {
        GameModel game = running();
        int normal = 0, cone = 0, flag = 0, warning = 0, finalSound = 0;
        int[] waveCounts = new int[game.getWaves().getWaveCount()];
        double[] flagTimes = new double[game.getWaves().getHugeWaveCount()], followerTimes = new double[flagTimes.length];
        java.util.Arrays.fill(flagTimes,-1);java.util.Arrays.fill(followerTimes,-1);
        boolean[] leaderFirst = new boolean[flagTimes.length];
        for (int i = 0; i<30000 && game.getState() == GameState.RUNNING; i++) {
            game.update(GameConfig.TICK_SECONDS);
            for (GameEvent event : game.drainEvents()) {
                if (event == GameEvent.HUGE_WAVE) { warning++; }
                if (event == GameEvent.FINAL_WAVE) { finalSound++; }
            }
            for (Zombie zombie : game.getZombies()) {
                if (!zombie.isAlive()) { continue; }
                int wave = game.getWaves().getCurrentWave();
                if (wave >= 2 && waveCounts[wave - 1] == 0) { leaderFirst[wave - 2] = zombie instanceof FlagZombie; }
                if (zombie instanceof FlagZombie) { flag++;flagTimes[wave - 2] = game.getElapsed();check(wave >= 2, "两次大波各有旗帜"); }
                else if (zombie instanceof ConeheadZombie) { cone++; } else { normal++; }
                if (wave >= 2 && waveCounts[wave - 1] == 1) { followerTimes[wave - 2] = game.getElapsed(); }
                waveCounts[wave - 1]++;
                double armor = zombie instanceof ConeheadZombie ? ((ConeheadZombie) zombie).getArmor() : 0;
                zombie.takeDamage(zombie.getHealth() + armor); // 该组只测出怪，通关另外走真实攻击。
            }
        }
        check(normal>0 && cone>0 && normal+cone+flag==30 && flag==1, "第三关30只，普通/路障随机混编和1旗帜");
        check(java.util.Arrays.equals(waveCounts, new int[]{5, 25}), "第三关前奏5只、最终大波25只");
        for (int i = 0; i < flagTimes.length; i++) {
            check(leaderFirst[i] && followerTimes[i] - flagTimes[i] >= 1.98, "两次都由旗帜先行两秒，随后才有其他僵尸");
        }
        check(warning == flagTimes.length && finalSound == 1, "每次大波各预警一次，最终波额外报告一次");
        check(game.getState() == GameState.WON && game.getEffects().isEmpty(), "最后倒地结束后胜利");
        passed++;
    }

    private static void rapidSunCollection() {
        GameModel game = running();
        step(game, 10.1);
        Sun[] suns = game.getSuns().toArray(new Sun[0]);
        check(suns.length >= 2, "准备两份阳光");
        game.drainEvents();
        check(game.collectSun(suns[0].getX(), suns[0].getY()), "第一次点击成功");
        check(game.collectSun(suns[1].getX(), suns[1].getY()), "同一帧第二次点击成功");
        check(game.drainEvents().equals(java.util.List.of(GameEvent.COLLECT, GameEvent.COLLECT)),
                "每次收集各有一次音效事件，不能按帧去重");
        check(!game.collectSun(suns[1].getX(), suns[1].getY()) && game.drainEvents().isEmpty(),
                "无效重复点击不重复加钱或播音");
        passed++;
    }

    private static void soundEvents() {
        GameModel game = running();
        game.plantPeashooter(0, 1);
        check(game.drainEvents().equals(java.util.List.of(GameEvent.PLANT)), "种植成功报告事件");
        check(game.drainEvents().isEmpty(), "同一事件取走后不能重复播放");
        game.addZombie(new NormalZombie(0, 350));
        step(game, 2);
        java.util.List<GameEvent> shooting = game.drainEvents();
        check(shooting.contains(GameEvent.SHOOT) && shooting.contains(GameEvent.HIT), "实际发射和碰撞分别报告事件");
        check(shooting.size() == 2, "同类事件合并，避免声音堆叠");
        game.reset();
        check(game.drainEvents().isEmpty(), "重开清除未播放事件");

        GameModel biting = running();
        biting.plantPeashooter(0, 1);
        biting.addZombie(new NormalZombie(0, biting.getPlant(0, 1).getX() + 47));
        step(biting, 0.1);
        check(biting.drainEvents().contains(GameEvent.BITE), "实际啃食报告音效事件");

        GameModel collecting = running();
        step(collecting, 4.1);
        Sun sun = collecting.getSuns().get(0);
        collecting.collectSun(sun.getX(), sun.getY());
        check(collecting.drainEvents().equals(java.util.List.of(GameEvent.COLLECT)), "收集阳光报告音效事件");
        collecting.togglePause();
        step(collecting, 1);
        check(collecting.drainEvents().isEmpty(), "暂停不产生战斗事件");
        passed++;
    }
    private static void step(GameModel game, double seconds) {
        int ticks = (int) Math.ceil(seconds / GameConfig.TICK_SECONDS);
        for (int i = 0; i < ticks; i++) { game.update(GameConfig.TICK_SECONDS); }
    }

    private static void mowerRescueAndReuse() {
        GameModel game = running();
        check(game.getMowers().size() == 5 && game.getMowers().stream().allMatch(LawnMower::isReady), "每行一辆待命车");
        ConeheadZombie front = new ConeheadZombie(2, 12);
        Zombie ahead = new NormalZombie(2, 190), otherRow = new NormalZombie(3, 190);
        game.addZombie(front);game.addZombie(ahead);game.addZombie(otherRow);
        step(game, .02);
        LawnMower mower = game.getMowers().get(2);
        check(mower.isMoving() && !front.isAlive() && game.getState() == GameState.RUNNING, "先启动并清掉路障护甲与本体，再判失败");
        check(game.drainEvents().contains(GameEvent.MOWER), "启动播放小推车音效");
        double x = mower.getX();game.togglePause();step(game, 1);
        check(mower.getX() == x, "暂停冻结小推车");game.togglePause();
        step(game, .8);
        check(!ahead.isAlive() && otherRow.isAlive(), "快速扫过本行，其他行不受伤");
        step(game, 3);
        check(mower.getState() == LawnMower.State.SPENT, "出场后消耗，不能重新出现");
        check(!game.drainEvents().contains(GameEvent.MOWER), "运行中的车不重复启动音效");
        game.addZombie(new NormalZombie(2, 0));step(game, .02);
        check(game.getState() == GameState.RUNNING, "越过草坪仍有到房屋的过道");
        step(game, 15);
        check(game.getState() == GameState.LOST, "无车行再次突破会失败");
        game.reset();check(game.getMowers().stream().allMatch(LawnMower::isReady), "重开恢复五辆车");
        passed++;
    }

    private static void frontZombieShieldsFollowers() {
        for (boolean reverse : new boolean[]{false, true}) {
            GameModel game = running();
            Zombie front = new NormalZombie(2, 300);
            ConeheadZombie back = new ConeheadZombie(2, 310);
            if (reverse) { game.addZombie(back);game.addZombie(front); }
            else { game.addZombie(front);game.addZombie(back); }
            for (int shot = 0; shot < 5; shot++) {
                game.addProjectile(new Projectile(2, 260));game.update(.1);
                check(back.getArmor() == ConeheadZombie.ARMOR && back.getHealth() == back.getMaxHealth(),
                        "重叠僵尸中只伤害前排，与添加顺序无关");
            }
            check(!front.isAlive(), "前排死亡后解除挡弹");
            game.addProjectile(new Projectile(2, 260));game.update(.1);
            check(back.getArmor() < ConeheadZombie.ARMOR && back.getHealth() == back.getMaxHealth(),
                    "前排死亡后下一颗子弹才击中后排路障");
        }
        passed++;
    }

    private static void houseEntryAndSynchronizedFlags() {
        GameModel house = running();
        Zombie invader = new NormalZombie(2, -70);house.addZombie(invader);house.update(.02);
        check(house.getState() == GameState.RUNNING && !house.drainEvents().contains(GameEvent.LOSE),
                "离开草坪、经过车后方仍不能提前失败");
        double x = invader.getX();house.togglePause();step(house, 2);
        check(invader.getX() == x, "走向房屋时暂停也冻结");house.togglePause();
        while (invader.getX() > GameConfig.HOUSE_ENTRY_X && house.getState() == GameState.RUNNING) { house.update(.02); }
        check(house.getState() == GameState.LOST && house.drainEvents().contains(GameEvent.DEFEAT), "走到房屋入口才报告失败喊声");
        step(house, 1);check(!house.drainEvents().contains(GameEvent.LOSE), "失败喊声不能每帧重复");
        GameModel game = running();double previous = 0;int warnings = 0, finals = 0;
        while (game.getState() == GameState.RUNNING) {
            game.update(.02);WaveManager waves = game.getWaves();
            check(waves.getProgress() >= previous, "进度只能向前");previous = waves.getProgress();
            for (GameEvent event : game.drainEvents()) {
                if (event == GameEvent.HUGE_WAVE) {
                    warnings++;check(Math.abs(waves.getProgress() - waves.waveStartProgress(warnings + 1)) < 1e-9,
                            "提示大波时头像恰好走到对应旗帜");
                    check(waves.getHugeWaveNumber() == warnings, "标签在预警时就更新");
                }
                if (event == GameEvent.FINAL_WAVE) {
                    finals++;check(waves.isFinalBanner() && !waves.isHugeWaveWarning(), "最后一波文字和声音晚于大波预警，不互相覆盖");
                }
            }
            for (Zombie zombie : game.getZombies()) {
                zombie.takeDamage(zombie.getHealth() + (zombie instanceof ConeheadZombie cone ? cone.getArmor() : 0));
            }
        }
        check(warnings == game.getWaves().getHugeWaveCount() && finals == 1 && previous == 1, "旗帜、预警与实际大波数量一致，只有一次最终波且最终进度满格");
        passed++;
    }

    private static void shovelRules() {
        GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L);check(!game.shovel(0, 0), "开始前不能铲除");game.start();
        game.plantSunflower(1, 1);game.drainEvents();
        int money = game.getSunshine();double cooldown = game.getPlantCooldown(PlantType.SUNFLOWER);
        var plantingEffects=java.util.List.copyOf(game.getEffects());
        game.togglePause();check(!game.shovel(1, 1) && game.getPlant(1, 1) != null, "暂停时不能铲除");game.togglePause();
        check(!game.shovel(-1, 1) && !game.shovel(5, 9) && !game.shovel(0, 0), "空格及边界不铲除");
        check(game.shovel(1, 1) && game.getPlant(1, 1) == null, "成功释放格子");
        check(game.getSunshine() == money && game.getPlantCooldown(PlantType.SUNFLOWER) == cooldown, "不退费也不重置冷却");
        check(game.drainEvents().equals(java.util.List.of(GameEvent.SHOVEL)) && game.getEffects().equals(plantingEffects), "专用铲除音效，不冒充被吃死亡或额外种植粒子");
        step(game, 4.1);check(game.plantSunflower(1, 1), "冷却结束后可在原格重种");
        passed++;
    }

    private static void plantActionTiming() {
        GameModel game = running();game.plantPeashooter(1, 1);game.addZombie(new NormalZombie(1, 600));
        Peashooter pea = (Peashooter) game.getPlant(1, 1);step(game, .14);
        check(pea.isShooting() && game.getProjectiles().isEmpty(), "有目标才蓄力");
        double age = pea.getActionAge();game.togglePause();step(game, 1);
        check(pea.getActionAge() == age, "暂停冻结发射动作");game.togglePause();step(game, .16);
        check(game.getProjectiles().size() == 1 && game.drainEvents().contains(GameEvent.SHOOT), "子弹和发射音效同刻触发");
        step(game, .5);check(!pea.isShooting(), "动作结束回待机，不无限循环吐豌豆");
        GameModel garden = running();garden.plantSunflower(0, 0);Sunflower flower = (Sunflower) garden.getPlant(0, 0);
        step(garden, 5.6);check(flower.getGlow() > .1 && flower.getGlow()<.9 && garden.getSuns().stream().noneMatch(s -> s.getValue() == 25), "产出前柔和渐亮");
        garden.togglePause();double glow = flower.getGlow();step(garden, 1);check(flower.getGlow() == glow, "暂停冻结亮度");
        garden.togglePause();step(garden, .5);check(flower.getGlow() > 0 && garden.getSuns().stream().anyMatch(s -> s.getValue() == 25), "产出时发光且有真实阳光");
        step(garden, .6);check(flower.getGlow() == 0, "产出后回到普通亮度");
        passed++;
    }

    private static void originalSunMotion() {
        Sun sun = Sun.fromPlant(new Sunflower(2, 2));double x = sun.getX(), y = sun.getY();
        check(sun.getScale() == .4 && sun.getOpacity() == 1, "原星芒素材由小变大，不使用替代圆形图案");
        sun.update(.18);check(sun.getX() == x && sun.getY() < y, "植物产生的阳光先抛起，再自然落下");
        sun.update(.8);double settled = sun.getY();sun.update(.5);
        check(sun.getY() == settled && sun.getX() == x, "到原停留点后不再移动");
        GameModel game = running();game.plantSunflower(2, 2);step(game, 6.2);
        Sun actual = game.getSuns().stream().filter(Sun::isPlantProduced).findFirst().orElseThrow();
        check(game.getSuns().stream().filter(Sun::isPlantProduced).count() == 1, "每次只产生一颗真实阳光");
        double py = actual.getY();game.togglePause();step(game, 1);check(actual.getY() == py, "暂停冻结原阳光动画");
        game.togglePause();check(game.collectSun(actual.getX(), actual.getY()), "可按阳光当前坐标收集");passed++;
    }
    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}


