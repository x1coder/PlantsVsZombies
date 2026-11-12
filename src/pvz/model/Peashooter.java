package pvz.model;

/** 第一阶段的具体植物：同一行前方有僵尸时发射豌豆。 */
public class Peashooter extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 100;
    public static final double COOLDOWN = 4.0;
    public static final double SHOOT_INTERVAL = 1.3;
    public static final double HEALTH = 120;
    private double shootTimer;
    public static final double WINDUP = .24;
    public static final double ACTION_SECONDS = .64;
    private double actionAge = -1;
    private boolean fired;
    private boolean secondFired;
    private int burstShots;
    protected int shotsPerBurst() { return 1; }
    protected double shotGap(){return .25;}
    protected double actionLength() { return ACTION_SECONDS + (shotsPerBurst()-1)*shotGap(); }
    public boolean isShooting() { return actionAge >= 0; }
    // 返回整轮连续时间。连发的后坐动作由多个平滑脉冲组成，不能取模后突然跳回。
    public double getActionAge() { return actionAge; }
    @Override public void updateAmbient(double seconds, GameModel game) {
        if (actionAge >= 0) { actionAge += seconds;if (actionAge >= actionLength()) { actionAge = -1; } }
    }

    public Peashooter(int row, int col) {
        this(row, col, HEALTH);
    }
    protected Peashooter(int row, int col, double health) { super(row, col, health); }
    protected double shootInterval() { return SHOOT_INTERVAL; }

    @Override
    public String getName() { return "豌豆射手"; }

    @Override
    public PlantType getType() { return PlantType.PEASHOOTER; }

    @Override
    public void update(double seconds, GameModel game) {
        shootTimer = Math.max(0, shootTimer - seconds);
        if (actionAge >= 0) {
            actionAge += seconds;
            if (!fired && actionAge >= WINDUP) {
                // 蓄力动作到吐出时刻才生成真实子弹，音效也随这个事件触发。
                game.addProjectile(Projectile.fromPeashooter(this));
                fired = true;
            }
            if (shotsPerBurst()>1 && !secondFired && actionAge>=WINDUP+.25) {
                if(shotsPerBurst()==2){game.addProjectile(Projectile.fromPeashooter(this));}secondFired=true;
            }
            if(shotsPerBurst()>2){
                // burstShots单独存档；旧版的一发/双发字段继续保留，兼容原有存档。
                if(fired && burstShots==0){burstShots=1;}
                while(burstShots<shotsPerBurst() && actionAge>=WINDUP+burstShots*shotGap()){
                    game.addProjectile(Projectile.fromPeashooter(this));burstShots++;
                }
            }
            if (actionAge >= actionLength()) { actionAge = -1; }
        }
        if (actionAge < 0 && shootTimer <= 0 && game.hasZombieAhead(getRow(), getX())) {
            actionAge = 0;
            fired = false;
            secondFired = false;
            burstShots=0;
            shootTimer = shootInterval();
        }
    }
}
