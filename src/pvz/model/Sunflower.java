package pvz.model;

/** 资源植物：首次 6 秒、以后每 10 秒产一份 25 阳光，需要玩家点击收集。 */
public final class Sunflower extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 50;
    public static final double COOLDOWN = 4;
    public static final double HEALTH = 100;
    public static final double PRODUCE_INTERVAL = 10;
    public static final double GLOW_LEAD = 1.0;
    public static final double GLOW_FADE = .35;
    private double produceTimer = 6;
    private double afterglow;
    public double getGlow() {
        double p=Math.max(afterglow/GLOW_FADE,produceTimer<GLOW_LEAD?1-produceTimer/GLOW_LEAD:0);
        p=Math.max(0,Math.min(1,p));return .78*p*p*(3-2*p);
    }
    @Override public void updateAmbient(double seconds, GameModel game) {
        if (produceTimer < GLOW_LEAD) { afterglow = Math.max(afterglow, GLOW_FADE * (1 - produceTimer / GLOW_LEAD));produceTimer = PRODUCE_INTERVAL; }
        afterglow = Math.max(0, afterglow - seconds);
    }

    public Sunflower(int row, int col) { super(row, col, HEALTH); }
    @Override public String getName() { return "向日葵"; }
    @Override public PlantType getType() { return PlantType.SUNFLOWER; }

    @Override
    public void update(double seconds, GameModel game) {
        afterglow = Math.max(0, afterglow - seconds);
        produceTimer -= seconds;
        if (produceTimer <= 0) {
            game.addPlantSun(this);
            afterglow = GLOW_FADE;
            produceTimer += PRODUCE_INTERVAL;
        }
    }
}
