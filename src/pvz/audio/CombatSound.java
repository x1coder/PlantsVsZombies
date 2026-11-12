package pvz.audio;

import static pvz.audio.AudioManager.Cue;

/** 战斗音效按材质分组：同一组限频、保留尾音，避免机枪/多只啃食叠成噪声。 */
final class CombatSound {
    enum Group {
        THROW(50,4,-16), FLESH(75,4,-13), PLASTIC(90,3,-15), METAL(90,3,-15),
        PAPER(90,2,-15), KERNEL(90,3,-12), BUTTER(100,2,-12), MELON(100,3,-11),
        FIRE(90,3,-14), IGNITE(80,3,-17), ICE(100,2,-18), CHILL(120,2,-18),PUFF(80,4,-14),FUMES(100,3,-14),GLOOM(70,3,-14),
        BITE(100,3,-15), SWALLOW(80,2,-6), CHOMP(100,2,-10),
        CHERRY(100,2,-8), JUICY(100,2,-12), MINE(100,2,-8), VEHICLE_BOOM(100,2,-9),
        HEAVY_LIFT(100,2,-13),HEAVY_THUMP(100,2,-9),HEAVY_SWING(100,2,-11),HEAVY_VOICE(100,2,-10),BOX_POP(100,2,-10),BOX_VOICE(100,2,-10),DANCE(6000,1,-12),RISE(100,2,-14);
        final long gapNanos;
        final int voices;
        final float gain;
        Group(int gapMillis,int voices,float gain){this.gapNanos=gapMillis*1_000_000L;this.voices=voices;this.gain=gain;}
    }
    private CombatSound(){ }
    static Group group(Cue cue){return switch(cue){
        case SHOOT,LOB_THROW,THROW2 -> Group.THROW;
        case HIT,HIT2,HIT3 -> Group.FLESH;
        case PLASTIC_HIT,PLASTIC_HIT2,ARMOR_BREAK -> Group.PLASTIC;
        case METAL_HIT,VEHICLE_HIT1,VEHICLE_HIT2 -> Group.METAL;
        case PAPER_HIT -> Group.PAPER;
        case KERNEL_HIT,KERNEL_HIT2 -> Group.KERNEL;
        case BUTTER_HIT -> Group.BUTTER;
        case MELON_HIT,MELON_HIT2 -> Group.MELON;
        case FIRE_HIT,FIRE_HIT2 -> Group.FIRE;
        case IGNITE -> Group.IGNITE;
        case ICE_SHOOT -> Group.ICE;
        case CHILL -> Group.CHILL;
        case PUFF -> Group.PUFF;
        case FUME -> Group.FUMES;
        case GLOOM_HIT -> Group.GLOOM;
        case BITE,BITE2,BITE_SOFT,CRUSH -> Group.BITE;
        case SWALLOW -> Group.SWALLOW;
        case BIG_CHOMP -> Group.CHOMP;
        case EXPLOSION -> Group.CHERRY;
        case JUICY -> Group.JUICY;
        case MINE_EXPLOSION -> Group.MINE;
        case VEHICLE_EXPLOSION -> Group.VEHICLE_BOOM;
        // 玉米炮每次事件各自播放，不能和车辆爆炸共用合并/限频队列。
        case COB_LOAD,COB_LAUNCH,COB_BOOM -> null;
        case GARG_LIFT -> Group.HEAVY_LIFT;
        case GARG_THUMP -> Group.HEAVY_THUMP;
        case GARG_SWING -> Group.HEAVY_SWING;
        case GARG_DEATH,IMP_THROW,IMP_THROW2 -> Group.HEAVY_VOICE;
        case JACK_POP -> Group.BOX_POP;
        case JACK_SURPRISE,JACK_SURPRISE2 -> Group.BOX_VOICE;
        case DANCER -> Group.DANCE;
        case DANCER_RISE -> Group.RISE;
        default -> null;
    };}
    static Cue[] variants(Cue cue){return switch(cue){
        case IMP_THROW,IMP_THROW2 -> new Cue[]{Cue.IMP_THROW,Cue.IMP_THROW2};
        case JACK_SURPRISE,JACK_SURPRISE2 -> new Cue[]{Cue.JACK_SURPRISE,Cue.JACK_SURPRISE,Cue.JACK_SURPRISE2};
        case HIT,HIT2,HIT3 -> new Cue[]{Cue.HIT,Cue.HIT2,Cue.HIT3};
        case PLASTIC_HIT,PLASTIC_HIT2 -> new Cue[]{Cue.PLASTIC_HIT,Cue.PLASTIC_HIT2};
        case METAL_HIT -> new Cue[]{Cue.METAL_HIT,Cue.VEHICLE_HIT2};
        case VEHICLE_HIT1,VEHICLE_HIT2 -> new Cue[]{Cue.VEHICLE_HIT1,Cue.VEHICLE_HIT2};
        case KERNEL_HIT,KERNEL_HIT2 -> new Cue[]{Cue.KERNEL_HIT,Cue.KERNEL_HIT2};
        case MELON_HIT,MELON_HIT2 -> new Cue[]{Cue.MELON_HIT,Cue.MELON_HIT2};
        case FIRE_HIT,FIRE_HIT2 -> new Cue[]{Cue.FIRE_HIT,Cue.FIRE_HIT2};
        case SHOOT,LOB_THROW -> new Cue[]{cue,cue,cue,Cue.THROW2};
        case BITE,BITE2,CRUSH -> new Cue[]{Cue.BITE,Cue.BITE2};
        default -> new Cue[]{cue};
    };}
}
