package pvz.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import pvz.model.GameConfig;
import pvz.model.VisualEffect;
import pvz.model.Zombie;

/** 排号描述画面深度，僵尸的高度、朝向和动作不改变它所属的排。 */
final class BattleRenderOrder {
    static final Comparator<Zombie> ZOMBIES=Comparator.comparingInt(Zombie::getRow)
            .thenComparing(Comparator.comparingDouble(Zombie::getX).reversed());

    private final List<ArrayList<VisualEffect>> effectsByRow=new ArrayList<>(GameConfig.POOL_ROWS);

    BattleRenderOrder(){
        for(int row=0;row<GameConfig.POOL_ROWS;row++){effectsByRow.add(new ArrayList<>());}
    }

    void collectEffects(List<VisualEffect> effects){
        for(var row:effectsByRow){row.clear();}
        for(var effect:effects){
            int row=effect.getRow();
            if(row>=0 && row<effectsByRow.size() && followsRow(effect.getKind())){
                effectsByRow.get(row).add(effect);
            }
        }
    }

    List<VisualEffect> effectsInRow(int row){return effectsByRow.get(row);}

    static boolean followsRow(VisualEffect.Kind kind){
        return switch(kind){
            case ZOMBIE_DEATH, CHARRED, ZAMBONI_DEATH, MOWED, MOWER_PUFF,
                    ARM_DROP, CONE_DROP, BUCKET_DROP, DOOR_DROP, LADDER_DROP, FOOTBALL_HELMET, NUT_DROP, POGO_DROP,
                    ICE_HIT, ICE_RELEASE, MELON_HIT, GRAVE_DUST, GRAVE_CRUMBLE,
                    PLANT_DEATH, BLASTED_PLANT, SQUASH_DUST -> true;
            default -> false;
        };
    }
}
