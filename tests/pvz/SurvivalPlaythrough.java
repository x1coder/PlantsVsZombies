package pvz;

import java.util.ArrayList;
import java.util.List;
import pvz.model.*;
import static pvz.model.PlantType.*;

/**
 * 模拟正常资源下的整局生存。只用选卡、收集阳光、铲除、种植和开炮操作，
 * 每 0.2 秒决策一次。与逐帧清敌的关卡推进测试分开，失败时报告实际到达的天数。
 */
public final class SurvivalPlaythrough {
    private static final int[] PROTECT = {0, 1, 2, 3, 6, 5, 4, 7};
    private static final int[] GUN_COLUMNS = {3, 5, 4, 0, 1, 2};
    private static final int[] TARGETS = {838, 811, 778, 729, 660, 550, 310, 185};
    private static final int[] MUSHROOM_COLUMNS = {2, 1, 0};
    private static final int[] PAD_COLUMNS = {6, 2};
    private static final int STEP = 10;
    // 发射与着地各留一帧的取整余量。
    private static final int IMPACT = 2 + (int) Math.round(
            (CobCannon.RELEASE_AT + CobProjectile.FLIGHT_SECONDS) / GameConfig.TICK_SECONDS);
    private final GameModel game;
    private final int rows;
    private final boolean pool;
    private final List<Zombie> enemies = new ArrayList<>();
    private final List<CobCannon> ready = new ArrayList<>();
    private final List<Shot> pending = new ArrayList<>();
    private record Shot(int impactTick, int row, int x) { }
    private int tick, day, started, flags, expectedFlags, finals;
    private Defense defense;
    private int reserveRow = -1;
    private boolean reserveReady;

    public SurvivalPlaythrough(GameModel game) {
        this.game = game;
        rows = game.getBoardRows();
        pool = game.isPool();
    }

    public void run() {
        game.startIntro();
        for (tick = 0; tick < 5_000_000; tick++) {
            if (game.getState() == GameState.WON || game.getState() == GameState.LOST) { break; }
            if (game.isChoosingSeeds()) { select(); }
            if (tick % STEP == 0 && game.getState() == GameState.RUNNING && !game.isSurvivalTransition()) {
                play();
            }
            game.update(GameConfig.TICK_SECONDS);
            for (GameEvent event : game.drainEvents()) {
                if (event == GameEvent.HUGE_WAVE && !game.isSurvivalTransition()) { flags++; }
                if (event == GameEvent.FINAL_WAVE) { finals++; }
            }
        }
        String result = game.getSurvivalMapName() + " day " + day + "/" + game.getSurvivalRounds()
                + ", waves " + flags + "/" + expectedFlags + ", final warnings " + finals
                + ", unused mowers " + game.getMowers().stream().filter(LawnMower::isReady).count();
        if (!game.hasEndlessCertification() || day != game.getSurvivalRounds() || flags != expectedFlags || finals != 1) {
            throw new AssertionError(game.getState() + " " + result + ", sun " + game.getSunshine()
                    + ", remaining " + game.getZombies().stream().filter(Zombie::isAlive)
                    .limit(8).map(z -> z.getName() + "@" + z.getRow() + "," + (int) z.getX()).toList());
        }
        System.out.println("PASS: natural resources, " + result);
    }

    private void select() {
        day = game.getSurvivalRound();
        defense = planDefense();
        started = tick;
        expectedFlags += game.getWaves().getHugeWaveCount();
        pending.clear();
        for (PlantType card : List.copyOf(game.getBankPlants())) { game.toggleSeed(card); }
        for (PlantType card : deck()) {
            if (!game.toggleSeed(card)) { throw new AssertionError("无法选卡 " + card); }
        }
        if (!game.confirmSeeds()) { throw new AssertionError(game.getSeedSelectionProblem()); }
    }

    private List<PlantType> deck() {
        if (day == 1) {
            return List.of(SUNFLOWER, CACTUS, SQUASH, CHERRY_BOMB, SPIKEWEED, SPIKEROCK,
                    pool ? LILY_PAD : TALL_NUT, MELON_PULT, WINTER_MELON, JALAPENO);
        }
        if (day <= 6) {
            return List.of(SUNFLOWER, TWIN_SUNFLOWER, UMBRELLA_LEAF, pool ? LILY_PAD : CHERRY_BOMB,
                    SPIKEWEED, SPIKEROCK, KERNEL_PULT, COB_CANNON, CACTUS, PUMPKIN);
        }
        if (day <= 13) {
            return List.of(FUME_SHROOM, GLOOM_SHROOM, COFFEE_BEAN, UMBRELLA_LEAF, TALL_NUT,
                    PUMPKIN, SPIKEWEED, SPIKEROCK, MELON_PULT, WINTER_MELON);
        }
        if (pool) {
            return List.of(KERNEL_PULT, COB_CANNON, MELON_PULT, WINTER_MELON, LILY_PAD,
                    PUMPKIN, SPIKEWEED, SPIKEROCK, TALL_NUT, BLOVER);
        }
        if (day >= 65) {
            return List.of(KERNEL_PULT, COB_CANNON, MELON_PULT, WINTER_MELON, ICE_SHROOM,
                    PUMPKIN, SPIKEWEED, SPIKEROCK, BLOVER, COFFEE_BEAN);
        }
        return List.of(KERNEL_PULT, COB_CANNON, MELON_PULT, WINTER_MELON, CHERRY_BOMB,
                PUMPKIN, SPIKEWEED, SPIKEROCK, BLOVER, day >= 38 ? TALL_NUT : JALAPENO);
    }

    private boolean available(PlantType card) {
        return game.isPlantAvailable(card) && game.getPlantCooldown(card) == 0 && game.getSunshine() >= card.getCost();
    }

    private boolean sow(PlantType card, int row, int col) {
        if (!available(card)) { return false; }
        if (game.isWaterRow(row) && game.getLilyPad(row, col) == null
                && (game.getSunshine() < card.getCost() + LilyPad.COST || !available(LILY_PAD)
                || !game.plant(LILY_PAD, row, col))) { return false; }
        return game.canPlantAt(card, row, col) && game.plant(card, row, col);
    }

    private boolean empty(int row, int col) { return game.getPlant(row, col) == null; }
    private boolean outer(int row) { return row == 0 || row == rows - 1; }
    private boolean guards(int row) { return row == 1 || row == rows - 2; }
    private boolean waterGuns(int row) { return day >= 29 && game.isWaterRow(row); }

    private void play() {
        if (!game.getSuns().isEmpty()) {
            for (Sun sun : game.getSuns().toArray(new Sun[0])) { game.collectSun(sun.getX(), sun.getY()); }
        }
        enemies.clear();
        for (Zombie z : game.getZombies()) {
            if (z.isEnemy() && !z.isUnderground()) { enemies.add(z); }
        }
        if (day == 1) {
            if (!pool && collectReserve()) { return; }
            for (Zombie z : enemies) {
                int row = z.getRow();
                if (empty(row, 3) && empty(row, 5)) { sow(CACTUS, row, 3); }
                if (z.getX() < 565 && empty(row, 5)) { sow(SQUASH, row, 5); }
                if (z.getX() < 410) { sow(JALAPENO, row, 7); }
            }
        }
        if (day <= 6) { growSunflowers(); }
        if (day == 1 && game.getSunshine() < 175) { return; }
        for (int row = 0; row < rows; row++) { strengthenRow(row); }
        protectFront();
        prepareSupports();
        buildCannons();
        protectBack();
        if (!pool) { useSpecials(); }
        blowBalloons();
        aim();
    }

    /** 草坪没有安全水路架炮。第一天末尾用高坚果留住一行敌人，靠向日葵储备补种费用。 */
    private boolean collectReserve() {
        if (reserveReady || !game.getWaves().isFinished()) { return false; }
        if (reserveRow < 0) {
            for (Zombie z : enemies) {
                if (z.getX() >= 810 && (z instanceof NormalZombie || z instanceof BucketheadZombie
                        || z instanceof ConeheadZombie)) { reserveRow = z.getRow(); break; }
            }
            if (reserveRow < 0) { return false; }
        }
        for (int col = 2; col < GameConfig.COLS; col++) {
            Plant p = game.getPlant(reserveRow, col);
            if (p != null && !(p instanceof Sunflower || p instanceof TallNut)) { game.shovel(reserveRow, col); }
        }
        Plant block = game.getPlant(reserveRow, 6);
        if (block == null || block.getHealth() < 4200) { sow(TALL_NUT, reserveRow, 6); }
        if (!enemies.isEmpty() && enemies.stream().allMatch(z -> z.getRow() == reserveRow)) {
            for (int row = 0; row < rows; row++) {
                for (int col = 2; col < GameConfig.COLS; col++) {
                    if (row == reserveRow && col >= 6) { continue; }
                    if (!empty(row, col) && !(game.getPlant(row, col) instanceof Sunflower)) { game.shovel(row, col); }
                    if (empty(row, col)) { sow(SUNFLOWER, row, col); }
                }
            }
        }
        if (game.getSunshine() >= 650_000) {
            reserveReady = true;
            for (int row = 0; row < rows; row++) {
                for (int col = 2; col < GameConfig.COLS; col++) {
                    if (!empty(row, col)) { game.shovel(row, col); }
                }
            }
            sow(JALAPENO, reserveRow, 3);
        }
        return true;
    }

    private void growSunflowers() {
        for (int col = 0; col < 2; col++) {
            for (int row = 0; row < rows; row++) {
                boolean keep = col == 0 ? guards(row) : !guards(row);
                if (empty(row, col) && (day == 1 || keep)) { sow(SUNFLOWER, row, col); }
                if (day > 1 && keep && game.getPlant(row, col) instanceof Sunflower) {
                    sow(TWIN_SUNFLOWER, row, col);
                }
            }
        }
    }

    private void strengthenRow(int row) {
        if (day >= 2 && day <= 6 && !outer(row) && !guards(row) && game.getPlant(row, 0) instanceof Sunflower) {
            sow(TWIN_SUNFLOWER, row, 0);
        }
        if (day >= 3 && day <= 6) {
            if (game.getPlant(row, 3) instanceof Cactus) { game.shovel(row, 3); }
            if (empty(row, 3)) { sow(SUNFLOWER, row, 3); }
            if (game.getPlant(row, 3) instanceof Sunflower) { sow(TWIN_SUNFLOWER, row, 3); }
        } else if (day >= (pool ? 38 : 40) && outer(row) && available(TALL_NUT)
                && !(game.getPlant(row, 3) instanceof TallNut)) {
            if (!empty(row, 3)) { game.shovel(row, 3, false); }
            sow(TALL_NUT, row, 3);
        } else if (empty(row, 3)) { sow(CACTUS, row, 3); }
        if (waterGuns(row)) { return; }
        if (empty(row, 6)) { sow(MELON_PULT, row, 6); }
        if (game.getPlant(row, 6) instanceof MelonPult) { sow(WINTER_MELON, row, 6); }
    }

    /** 固定种子 42 的尾关策略。逐步攒到更密集的敌群再冻结，最后一天留冷却给破损最重的地刺。 */
    private record Defense(int repairHealth, int freezeCount) { }
    private static final Defense[] FINAL_DAYS = {
        new Defense(350, 60), new Defense(300, 80), new Defense(150, 125)
    };

    private Defense planDefense() {
        if (pool) { return new Defense(day < 70 ? 260 : 300, 0); }
        int remaining = game.getSurvivalRounds() - day;
        if (remaining < FINAL_DAYS.length) { return FINAL_DAYS[FINAL_DAYS.length - 1 - remaining]; }
        return new Defense(day < 58 ? 150 : 250, 25);
    }

    private void protectFront() {
        int repair = defense.repairHealth();
        for (int col = 7; col <= 8; col++) {
            for (int row = 0; row < rows; row++) {
                Plant p = game.getPlant(row, col);
                if (game.isWaterRow(row)) {
                    if (p == null || p.getHealth() < 2800) { sow(TALL_NUT, row, col); }
                    if (game.getLilyPad(row, col) == null && available(LILY_PAD)) { game.plant(LILY_PAD, row, col); }
                } else if (p == null) { sow(SPIKEWEED, row, col); }
                else if (p instanceof Spikeweed && (p.getHealth() <= repair || p.getType() == SPIKEWEED)) {
                    sow(SPIKEROCK, row, col);
                }
            }
        }
    }

    private void prepareSupports() {
        if (day >= 3 && available(LILY_PAD)) {
            for (int row = 2; row <= 3; row++) {
                for (int col : PAD_COLUMNS) {
                    if (game.getLilyPad(row, col) == null && available(LILY_PAD)) { game.plant(LILY_PAD, row, col); }
                }
            }
        }
        for (int row = 2; row < rows - 2; row++) {
            if (available(UMBRELLA_LEAF) && !(game.getPlant(row, 1) instanceof UmbrellaLeaf)) {
                if (!empty(row, 1)) { game.shovel(row, 1); }
                sow(UMBRELLA_LEAF, row, 1);
            }
        }
    }

    private boolean rearGun(int row) {
        return day >= 19 && outer(row) || !pool && day >= 42 && row == 2;
    }

    private boolean extraGun(int row) {
        return pool ? day >= 62 && game.isWaterRow(row) : day >= 42 && guards(row);
    }

    /** 先保留每路基础火力，再用边路、泳池水路和后排扩充。炮位两格都要空出外壳。 */
    private void buildCannons() {
        if (!available(COB_CANNON)) { return; }
        if (game.getSunshine() > 950) {
            for (int row = 0; row < rows; row++) {
                if (waterGuns(row) || game.getPlant(row, 4) instanceof CobCannon) { continue; }
                for (int col = 4; col <= 5; col++) {
                    if (game.getPumpkin(row, col) != null) { game.shovel(row, col, true); }
                    if (empty(row, col)) { sow(KERNEL_PULT, row, col); }
                }
                sow(COB_CANNON, row, 4);
                break;
            }
        }
        for (int row = 0; row < rows && available(COB_CANNON); row++) {
            if (rearGun(row) && !(game.getPlant(row, 0) instanceof CobCannon)) { build(row, 0); break; }
        }
        for (int row = 0; row < rows && available(COB_CANNON); row++) {
            if (!waterGuns(row)) { continue; }
            if (!(game.getPlant(row, 3) instanceof CobCannon)) { build(row, 3); break; }
            if (!(game.getPlant(row, 5) instanceof CobCannon)) { build(row, 5); break; }
        }
        int col = pool ? 1 : 2;
        for (int row = 0; row < rows && available(COB_CANNON); row++) {
            if (extraGun(row) && !(game.getPlant(row, col) instanceof CobCannon)) { build(row, col); break; }
        }
    }

    private void build(int row, int start) {
        for (int col = start; col < start + 2; col++) {
            if (game.getPlant(row, col) instanceof KernelPult) { continue; }
            if (game.getPumpkin(row, col) != null) { game.shovel(row, col, true); }
            if (!empty(row, col)) { game.shovel(row, col); }
            sow(KERNEL_PULT, row, col);
        }
        sow(COB_CANNON, row, start);
    }

    private void protectBack() {
        if (available(GLOOM_SHROOM) && available(COFFEE_BEAN) && available(FUME_SHROOM)) {
            for (int col : MUSHROOM_COLUMNS) {
                for (int row = 0; row < rows; row++) {
                    if (col < 2 && !guards(row) || game.getPlant(row, col) instanceof GloomShroom) { continue; }
                    if (!empty(row, col)) { game.shovel(row, col); }
                    sow(FUME_SHROOM, row, col);
                    sow(GLOOM_SHROOM, row, col);
                    sow(COFFEE_BEAN, row, col);
                    if (!available(FUME_SHROOM)) { break; }
                }
                if (!available(FUME_SHROOM)) { break; }
            }
        }
        if (!available(PUMPKIN)) { return; }
        for (int col : PROTECT) {
            for (int row = 0; row < rows; row++) {
                if (rearGun(row) && col < 2 || waterGuns(row) && col >= 3 && col <= 6
                        || extraGun(row) && (pool ? col == 1 || col == 2 : col == 2 || col == 3)) { continue; }
                Plant p = game.getPlant(row, col);
                if (p == null || p instanceof KernelPult || p instanceof CobCannon || p instanceof Spikeweed) { continue; }
                Pumpkin shell = game.getPumpkin(row, col);
                if ((shell == null || shell.getHealth() < 1700) && sow(PUMPKIN, row, col)) { return; }
            }
        }
    }

    private void useSpecials() {
        if (day < 12) { return; }
        if (available(ICE_SHROOM) && available(COFFEE_BEAN) && enemies.size() >= defense.freezeCount()
                && sow(ICE_SHROOM, 2, 3)) {
            sow(COFFEE_BEAN, 2, 3);
        }
        if (available(JALAPENO)) {
            for (Zombie z : enemies) {
                int row = z.getRow();
                if (day < 16) {
                    if (z instanceof GargantuarZombie && z.getX() < 760 || z instanceof Zomboni && z.getX() < 765
                            || z instanceof JackInTheBoxZombie && z.getX() < 800 && z.getHealth() > 150) {
                        for (int col = 8; col >= 0; col--) {
                            if (empty(row, col) && sow(JALAPENO, row, col)) { break; }
                        }
                    }
                } else if (z instanceof PogoZombie && z.getX() < 320 && z.getHealth() >= 5
                        || z instanceof GargantuarZombie && z.getX() < 655) {
                    if (game.getPlant(row, 8) instanceof Spikeweed) { game.shovel(row, 8); }
                    sow(JALAPENO, row, 8);
                }
                if (!available(JALAPENO)) { break; }
            }
        }
        if (!available(CHERRY_BOMB)) { return; }
        for (Zombie z : enemies) {
            if (!(z instanceof GargantuarZombie) || z.getX() >= 930 || z.getHealth() <= 3600) { continue; }
            int row = z.getRow();
            if (game.getPlant(row, 8) instanceof Spikeweed spike && spike.getHealth() < 200) { game.shovel(row, 8); }
            if (sow(CHERRY_BOMB, row, 8)) { break; }
        }
    }

    private void blowBalloons() {
        if (!available(BLOVER) || enemies.stream().noneMatch(z ->
                z instanceof BalloonZombie balloon && balloon.hasBalloon() && z.getX() < 485)) { return; }
        if (day < 32) {
            if (blowAtFront()) { return; }
            if (!game.isIced(0, 8) && game.getPlant(0, 8) instanceof Spikeweed) {
                game.shovel(0, 8);
                if (sow(BLOVER, 0, 8)) { return; }
            }
        }
        int col = rearGun(2) ? 3 : 0;
        if (day >= 32 && (game.getPlant(2, col) instanceof Sunflower || game.getPlant(2, col) instanceof TwinSunflower)) {
            game.shovel(2, col, col == 0);
        }
        if (!sow(BLOVER, 2, col)) { blowAtFront(); }
    }

    private boolean blowAtFront() {
        for (int row = 0; row < rows; row++) {
            if (empty(row, 8) && sow(BLOVER, row, 8)) { return true; }
        }
        return false;
    }

    /** 估计装填动画和飞行后的落点。对已在途的炮弹扣除预计伤害，避免重复瞄准。 */
    private void aim() {
        pending.removeIf(shot -> shot.impactTick() <= tick);
        if (enemies.isEmpty()) { return; }
        ready.clear();
        for (int row = 0; row < rows; row++) {
            for (int col : GUN_COLUMNS) {
                if (game.getPlant(row, col) instanceof CobCannon gun && gun.isReady() && gun.getCol() == col) {
                    ready.add(gun);
                }
            }
        }
        if (ready.isEmpty()) { return; }
        double best = 0;
        int row = 0, x = 0;
        for (int center = 1; center < rows - 1; center += rows - 3) {
            for (int target : TARGETS) {
                double score = 0;
                for (Zombie z : enemies) { score += threat(z, center, target); }
                if (score > best) { best = score; row = center; x = target; }
            }
        }
        double threshold = ready.size() >= rows ? 3 : ready.size() <= 2 ? 10 : 5.5;
        if (game.getWaves().isFinished() && pending.isEmpty()) { threshold = .1; }
        if (best >= threshold && game.fireCobCannon(ready.get(0), x, (row + .5) * GameConfig.CELL_HEIGHT)) {
            pending.add(new Shot(tick + IMPACT, row, x));
        }
    }

    private double threat(Zombie z, int row, int x) {
        if (Math.abs(row - z.getRow()) > 1 || z instanceof BungeeZombie || z instanceof DiggerZombie
                || z instanceof BalloonZombie balloon && balloon.hasBalloon()) { return 0; }
        // 通常由后排负责小鬼。收尾拖延过久时，炮击仍在啃食的漏网目标。
        if (z instanceof ImpZombie && (!game.getWaves().isFinished() || tick - started < 40_000)) { return 0; }
        if (!pool && day >= 42 && z instanceof PogoZombie && outer(z.getRow())
                && z.getX() < 580 && game.getPlant(z.getRow(), 3) instanceof TallNut) { return 0; }
        boolean stopped = z.isEating() || z instanceof GargantuarZombie giant
                && giant.getGargantuarState() != GargantuarZombie.State.WALKING;
        double speed = stopped ? 0 : z.getMovementSpeed();
        double projected = z.getX() - 4 * speed;
        double distance = Math.abs(projected - x);
        if (distance > 112 + z.getProjectileRadius()) { return 0; }
        double hp = z.getHealth();
        for (Shot shot : pending) {
            double future = z.getX() - (shot.impactTick() - tick) * GameConfig.TICK_SECONDS * speed;
            if (Math.abs(shot.row() - z.getRow()) <= 1 && Math.abs(future - shot.x()) <= 115 + z.getProjectileRadius()) {
                hp -= CobProjectile.DAMAGE;
            }
        }
        if (hp <= 0) { return 0; }
        double points = z instanceof GargantuarZombie ? Math.min(2, hp / 1300) : .22;
        if (projected < 560 || z instanceof GargantuarZombie && projected < 754) { points += 12; }
        else if (projected < 667 || z instanceof JackInTheBoxZombie && z.getX() < 940) { points += 3; }
        return points * (1 - .08 * distance / 130);
    }
}
