package pvz.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 夜间的墓碑与末波伏兵独立于从右侧进场的常规波次。 */
public final class Graveyard implements Serializable {
    private static final long serialVersionUID=1L;
    public record Grave(int row,int col,int style,int offsetX,int offsetY) implements Serializable { }
    private final ArrayList<Grave> graves=new ArrayList<>();
    private final Random spawnRandom;
    private double riseAt=-1;
    private int spawned;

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
    void schedule(double elapsed){riseAt=elapsed+2.1;}
    boolean pending(){return riseAt>=0;}
    int spawned(){return spawned;}
    void update(GameModel game){
        if(!pending() || game.getElapsed()+1e-9<riseAt){return;}
        riseAt=-1;
        for(Grave grave:graves){
            double x=(grave.col()+.5)*GameConfig.CELL_WIDTH+grave.offsetX();
            Zombie zombie=spawnRandom.nextBoolean()?new NormalZombie(grave.row(),x):new ConeheadZombie(grave.row(),x);
            zombie.startGraveRise();
            game.addZombie(zombie);
            game.addGraveDust(zombie);
            spawned++;
        }
        if(!graves.isEmpty()){game.recordEvent(GameEvent.GRAVE_RUMBLE);}
    }
}
