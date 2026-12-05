package pvz.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 夜间墓碑、破土时间与伏兵各自保存在战场存档中。 */
public final class Graveyard implements Serializable {
    private static final long serialVersionUID=1L;
    public record Grave(int row,int col,int style,int offsetX,int offsetY) implements Serializable { }
    private final ArrayList<Grave> graves=new ArrayList<>();
    private final Random spawnRandom;
    private double riseAt=-1;
    private boolean partialWave;
    private java.util.HashMap<Grave, Double> newGraves;
    private int spawned;

    /** 原夜间2-10在右侧六列放十三块墓碑，伏兵只从尚未清除的墓碑出现。 */
    static Graveyard conveyor(long seed){return new Graveyard(seed);}
    private Graveyard(long seed){
        Random layout=new Random(seed);spawnRandom=new Random(layout.nextLong());
        ArrayList<Integer> cells=new ArrayList<>();
        for(int row=0;row<5;row++){for(int col=3;col<9;col++){cells.add(row*9+col);}}
        java.util.Collections.shuffle(cells,layout);
        for(int i=0;i<13;i++){int cell=cells.get(i);graves.add(new Grave(cell/9,cell%9,layout.nextInt(10),layout.nextInt(9)-4,layout.nextInt(7)-3));}
    }

    /** 生存中为带上吞噬者的玩家保留一个可清理的旧墓位。 */
    static Graveyard survival(int row,int col,long seed){
        return new Graveyard(new Random(seed),row,col);
    }
    private Graveyard(Random random,int row,int col){
        spawnRandom=random;
        graves.add(new Grave(row,col,random.nextInt(10),0,0));
    }

    Graveyard(LevelConfig level,long seed){
        Random layout=new Random(seed+level.getNumber());
        spawnRandom=new Random(layout.nextLong());
        int[] columns=level.getNumber()>=12?new int[]{1,1,2,3}:new int[]{0,1,1,2};
        for(int i=0;i<columns.length;i++){
            int col=5+i;
            boolean[] used=new boolean[GameConfig.ROWS];
            for(int placed=0;placed<columns[i];placed++){
                int row;
                do{row=layout.nextInt(GameConfig.ROWS);}while(used[row]);
                used[row]=true;
                graves.add(new Grave(row,col,layout.nextInt(10),layout.nextInt(9)-4,layout.nextInt(7)-3));
            }
        }
    }
    List<Grave> graves(){return List.copyOf(graves);}
    boolean hasAt(int row,int col){
        for(Grave grave:graves){if(grave.row()==row && grave.col()==col){return true;}}
        return false;
    }
    Grave remove(int row,int col){
        for(int i=0;i<graves.size();i++){
            Grave grave=graves.get(i);
            if(grave.row()==row && grave.col()==col){return graves.remove(i);}
        }
        return null;
    }
    double rise(Grave grave, double elapsed) {
        Double start = newGraves == null ? null : newGraves.get(grave);
        return start == null ? 1 : Math.max(0, Math.min(1, elapsed - start));
    }

    void grow(GameModel game) {
        ArrayList<Integer> choices = new ArrayList<>();
        ArrayList<Integer> occupied = new ArrayList<>();
        for (int col = 4; col < GameConfig.COLS; col++) {
            for (int row = 0; row < game.getBoardRows(); row++) {
                if (hasAt(row, col) || game.hasCraterAt(row, col) || game.getLadderAt(row, col) != null) { continue; }
                int square = row * GameConfig.COLS + col;
                choices.add(square);
                if (game.getPlant(row, col) != null || game.getPumpkin(row, col) != null) { occupied.add(square); }
            }
        }
        if (choices.isEmpty()) { return; }
        // 原版墓碑挑战给有植物的格子更高权重。
        int weight = choices.size() + occupied.size() * 99999;
        int pick = spawnRandom.nextInt(weight);
        int square = pick < choices.size() ? choices.get(pick) : occupied.get((pick - choices.size()) / 99999);
        int row = square / GameConfig.COLS, col = square % GameConfig.COLS;
        game.displacePlantsForGrave(row, col);
        Grave grave = new Grave(row, col, spawnRandom.nextInt(10), spawnRandom.nextInt(9)-4, spawnRandom.nextInt(7)-3);
        graves.add(grave);
        if (newGraves == null) { newGraves = new java.util.HashMap<>(); }
        newGraves.put(grave, game.getElapsed());
        game.addGraveDust((col + .5) * GameConfig.CELL_WIDTH, row);
        game.recordEvent(GameEvent.MINE_ARM);
    }

    void schedule(double elapsed, boolean finalWave) {
        riseAt = elapsed + 2.1;
        partialWave = !finalWave;
    }
    boolean pending(){return riseAt>=0;}
    int spawned(){return spawned;}
    void update(GameModel game){
        if (newGraves != null) { newGraves.entrySet().removeIf(entry -> game.getElapsed() - entry.getValue() >= 1); }
        if(!pending() || game.getElapsed()+1e-9<riseAt){return;}
        riseAt=-1;
        ArrayList<Grave> ready = new ArrayList<>();
        for (Grave grave : graves) { if (rise(grave, game.getElapsed()) >= 1) { ready.add(grave); } }
        if (partialWave && !ready.isEmpty()) {
            java.util.Collections.shuffle(ready, spawnRandom);
            int count = Math.min(ready.size(), 1 + spawnRandom.nextInt(2));
            ready.subList(count, ready.size()).clear();
        }
        for(Grave grave:ready){
            double x=(grave.col()+.5)*GameConfig.CELL_WIDTH+grave.offsetX();
            Zombie zombie=spawnRandom.nextBoolean()?new NormalZombie(grave.row(),x):new ConeheadZombie(grave.row(),x);
            zombie.startGraveRise();
            game.addZombie(zombie);
            game.addGraveDust(zombie);
            spawned++;
        }
        if(!ready.isEmpty()){game.recordEvent(GameEvent.GRAVE_RUMBLE);}
    }
}
