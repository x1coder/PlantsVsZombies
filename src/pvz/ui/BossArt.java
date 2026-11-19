package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import pvz.model.BossBattle;
import pvz.model.PlantPlacement;
import pvz.model.PogoZombie;
import pvz.model.VisualEffect;

/** 夜间屋顶、僵王机甲、驾驶员和冰火球的绘制。 */
final class BossArt {
    private static final int POGO_ORIGIN_X=44,POGO_ORIGIN_Y=139;
    private final RoofRig robot=RoofRig.load("zombie_boss");
    private final RoofRig driver=RoofRig.load("zombie_boss_driver");
    private final RoofRig fire=RoofRig.load("zombie_boss_fireball");
    private final RoofRig ice=RoofRig.load("zombie_boss_iceball");
    private final RoofRig cabbage=RoofRig.load("cabbagepult");
    private final RoofRig pogo=RoofRig.load("zombie_pogo");
    private final BufferedImage pogoHand=RoofRig.image("zombie_outerarm_hand.png");
    private final BufferedImage background=RoofRig.image("background6boss.jpg");
    private final BufferedImage chimney=RoofRig.image("background6_gameover_mask.png");
    private final BufferedImage[] blasts={RoofRig.image("bossexplosion1.png"),RoofRig.image("bossexplosion2.png"),
            RoofRig.image("bossexplosion3.png")};
    private final BufferedImage blueEyes=RoofRig.image("zombie_boss_eyeglow_blue.png");
    private final BufferedImage blueMouth=RoofRig.image("zombie_boss_mouthglow_blue.png");
    private final Map<String,BufferedImage> damageOne=damage(1),damageTwo=damage(2);
    private final Map<String,BufferedImage> pogoDamage=pogoDamage();
    private final BufferedImage cabbageIcon=makeCabbageIcon();

    BufferedImage cabbageIcon(){return cabbageIcon;}
    boolean backdrop(Graphics2D g,int scroll){
        if(background==null){return false;}
        g.drawImage(background,0,0,800,600,220+scroll,0,1020+scroll,600,null);
        return true;
    }
    boolean chimney(Graphics2D g,int x){
        if(chimney==null){return false;}
        g.drawImage(chimney,x,81,null);return true;
    }
    boolean cabbage(Graphics2D g,int x,int y,double idle,double action){
        if(cabbage==null){return false;}
        Graphics2D plant=(Graphics2D)g.create();
        plant.translate(x-37,y-22);plant.scale(.92,.92);
        cabbage.draw(plant,action>=0?"shooting":"idle",action>=0?action:idle/2.6,action<0);
        plant.dispose();
        return true;
    }
    private BufferedImage makeCabbageIcon(){
        if(cabbage==null){return null;}
        var icon=new BufferedImage(100,90,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=icon.createGraphics();ColumnArt.quality(g);cabbage(g,51,42,0,-1);g.dispose();
        return icon;
    }
    boolean pogo(Graphics2D g,PogoZombie zombie,int x,int y){
        String action=zombie.hasPogo()?"pogo":zombie.isEating()?"eat":"walk";
        return pogo(g,x,y-zombie.getAltitude(),action,zombie.hasPogo()?zombie.getSpringPose():zombie.getAnimationPhase(),
                zombie.isArmLost(),zombie.isChilled());
    }
    boolean pogoEffect(Graphics2D g,VisualEffect effect,double x,double y,boolean dying){
        if(!"pogo".equals(effect.getMonsterKind())){return false;}
        double age=Math.max(0,effect.getAge()-.14);
        double altitude=Math.max(0,effect.getMonsterAltitude()-(dying?230*age:0));
        return pogo(g,x,y-altitude,dying?"death":effect.getMonsterAction(),
                dying?age/1.6:effect.getPosePhase(),effect.wasArmLost(),false);
    }
    private boolean pogo(Graphics2D g,double x,double y,String action,double progress,boolean armLost,boolean chilled){
        if(pogo==null){return false;}
        // 脚底和跳杆落点对齐同一个世界坐标，跳起来时影子仍留在落点。
        var part=(Graphics2D)g.create();part.translate(x-POGO_ORIGIN_X,y-POGO_ORIGIN_Y);
        part.setRenderingHint(SpriteBlitter.CHILLED,chilled);
        pogo.draw(part,action,progress,action.equals("eat") || action.equals("walk"),
                name->!armLost || (!name.startsWith("Zombie_outerarm_lower") && !name.startsWith("Zombie_outerarm_hand")),
                armLost?pogoDamage:Map.of(),null);
        part.dispose();return true;
    }
    boolean pogoArm(Graphics2D g,VisualEffect effect,int baseline){
        if(!"pogo".equals(effect.getMonsterKind()) || pogo==null || pogoHand==null){return false;}
        String action=effect.getMonsterAction();
        var origin=pogo.trackOrigin(action,effect.getPosePhase(),!action.equals("pogo"),"Zombie_outerarm_lower");
        if(origin==null){return false;}
        // 从命中时的前臂骨骼脱落，起点随弹跳高度变化。
        double age=effect.getAge();
        double x=effect.getX()-POGO_ORIGIN_X+origin.getX()-35*age;
        double y=baseline-POGO_ORIGIN_Y-effect.getMonsterAltitude()+origin.getY();
        var limb=(Graphics2D)g.create();
        limb.translate(x,Math.min(baseline-7,y-20*age+350*age*age));
        limb.rotate(age*4.8);limb.scale(.8,.8);
        limb.setRenderingHint(SpriteBlitter.CHILLED,effect.isChilledTarget());
        limb.drawImage(SpriteBlitter.rigColor(limb,pogoHand),0,0,null);
        limb.dispose();return true;
    }
    void pogoDrop(GameAssets assets,Graphics2D g,VisualEffect effect,int x,int baseline){
        double time=effect.getAge();
        Graphics2D stick=(Graphics2D)g.create();
        stick.translate(x-25*time,Math.min(baseline-11,baseline-effect.getMonsterAltitude()-28-55*time+460*time*time));
        stick.rotate(-Math.min(1.38,time*5));
        stick.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,(1-time)*4)));
        int frame=time>.28?2:effect.getMonsterDamage();
        if(!assets.drawRegion(GameAssets.Key.POGO_DROP,stick,-18,-35,36,70,44*frame,0,44,86)){
            stick.setColor(new Color(185,35,27));stick.fillRoundRect(-5,-30,10,56,6,6);
        }
        stick.dispose();
    }
    private static Map<String,BufferedImage> pogoDamage(){
        var damaged=new HashMap<String,BufferedImage>();
        damagedPart(damaged,"Zombie_outerarm_upper","zombie_pogo_outerarm_upper2.png");
        damagedPart(damaged,"Zombie_pogo_stickhands","zombie_pogo_stickhands2.png");
        damagedPart(damaged,"Zombie_pogo_stick","zombie_pogo_stickdamage2.png");
        damagedPart(damaged,"Zombie_pogo_stick2","zombie_pogo_stick2damage2.png");
        return damaged;
    }
    private static void damagedPart(Map<String,BufferedImage> parts,String key,String file){
        BufferedImage part=RoofRig.image(file);
        if(part!=null){parts.put(key,part);}
    }

    void robot(Graphics2D g,BossBattle battle,double intro,boolean backLayer){
        if(intro>=0 && BossBattle.entryProgress(intro)<0){return;}
        BossBattle.Phase phase=battle.phase();
        double age=battle.phaseAge();
        if(robot==null){if(!backLayer){fallbackRobot(g,battle,intro);}return;}
        String action;
        double progress;
        boolean loop=false;
        if(intro>=0){
            action="enter";progress=BossBattle.entryProgress(intro);
        }else{
            switch(phase){
                case IDLE -> {action="idle";progress=age/1.25;loop=true;}
                case SUMMON -> {action="spawn_"+(battle.row()+1);progress=age/1.75;}
                case STOMP -> {action="stomp_"+(battle.row()+1);progress=age/2.5;}
                case BUNGEE_IN -> {action="bungee_1_enter";progress=age/2;}
                case BUNGEE_HOLD -> {action="bungee_1_enter";progress=1;}
                case BUNGEE_OUT -> {action="bungee_1_leave";progress=age/1.5;}
                case RV -> {action="RV_1";progress=age/3.15;}
                case HEAD_DOWN -> {action="head_enter";progress=age/4.7;}
                case VULNERABLE,RECOVER -> {action="head_idle";progress=age/1.4;loop=true;}
                case SPIT -> {action="head_attack_"+(battle.ballRow()+1);progress=age/3.3;}
                case HEAD_UP -> {action="head_leave";progress=age/BossBattle.HEAD_RISE_SECONDS;}
                case DEFEATED -> {action="death";progress=age/5.8;}
                default -> throw new IllegalStateException();
            }
        }
        Graphics2D part=(Graphics2D)g.create();
        part.translate(15,-8);
        part.setRenderingHint(SpriteBlitter.CHILLED,battle.chilled());
        var replacements=new HashMap<>(battle.damageStage()==2?damageTwo:battle.damageStage()==1?damageOne:Map.of());
        if(phase==BossBattle.Phase.SPIT && battle.nextBall()==BossBattle.Ball.ICE){
            if(blueEyes!=null){replacements.put("Boss_eyeglow_red",blueEyes);}
            if(blueMouth!=null){replacements.put("Boss_mouthglow_red",blueMouth);}
        }
        boolean rv=phase==BossBattle.Phase.RV;
        boolean cables=phase==BossBattle.Phase.BUNGEE_IN || phase==BossBattle.Phase.BUNGEE_HOLD
                || phase==BossBattle.Phase.BUNGEE_OUT;
        if(backLayer!=rv){
            Graphics2D arm=(Graphics2D)part.create();
            arm.translate(rv?battle.specialColumn()*80:cables?battle.specialColumn()*80-23:0,
                    rv?(battle.row()-1)*85-battle.specialColumn()*20:0);
            robot.draw(arm,action,progress,loop,BossArt::innerArm,replacements,null);
            arm.dispose();
        }
        robot.draw(part,action,progress,loop,name->!innerArm(name) && behindPlants(name)==backLayer,replacements,
                backLayer || driver==null?null:(name,seat)->{
                    if(!name.equals("Boss_head2")){return;}
                    Graphics2D pilot=(Graphics2D)seat.create();
                    pilot.translate(28,-84);pilot.scale(1.2,1.2);
                    String driverAction=phase==BossBattle.Phase.SPIT?"drive"
                            :phase==BossBattle.Phase.RECOVER?"laugh":phase==BossBattle.Phase.DEFEATED?"death":"idle";
                    driver.draw(pilot,driverAction,age*(phase==BossBattle.Phase.SPIT?2.1:1.1),phase!=BossBattle.Phase.DEFEATED);
                    pilot.dispose();
                });
        part.dispose();
        if(!backLayer && phase==BossBattle.Phase.DEFEATED){explosions(g,age);}
    }
    private static boolean behindPlants(String name){
        return name.startsWith("Boss_innerleg") || name.startsWith("Boss_outerleg") || name.startsWith("Boss_body2");
    }
    private static boolean innerArm(String name){return name.startsWith("Boss_innerarm") || name.startsWith("Boss_RV");}
    private static Map<String,BufferedImage> damage(int stage){
        var result=new HashMap<String,BufferedImage>();
        String[][] names={{"Boss_head","head"},{"Boss_jaw","jaw"},{"Boss_outerarm_hand","outerarm_hand"},
                {"Boss_outerarm_thumb1","outerarm_thumb"},{"Boss_outerleg_foot","foot"},{"Boss_innerleg_foot","foot"}};
        for(var entry:names){
            var image=RoofRig.image("zombie_boss_"+entry[1]+"_damage"+stage+".png");
            if(image!=null){result.put(entry[0],image);}
        }
        return result;
    }
    private void explosions(Graphics2D g,double age){
        for(int i=0;i<7;i++){
            double p=(age-i*.32)/1.38;
            if(p<0 || p>=1){continue;}
            int x=561+(i*71)%211,y=120+(i*103)%356,size=(int)(74+118*p);
            Graphics2D cloud=(Graphics2D)g.create();cloud.setComposite(AlphaComposite.SrcOver.derive((float)(1-p)));
            BufferedImage blast=blasts[i%blasts.length];
            if(blast!=null){cloud.drawImage(blast,x-size/2,y-size/2,size,size,null);}
            else{cloud.setColor(new Color(251,147,48));cloud.fillOval(x-size/2,y-size/2,size,size);}
            cloud.dispose();
        }
    }
    private static void fallbackRobot(Graphics2D g,BossBattle battle,double intro){
        int lift=battle.headExposed()?140:0;
        int x=560+(intro>=0?(int)(180*Math.max(0,1-BossBattle.entryProgress(intro))):0);
        g.setColor(new Color(74,76,82));g.fillRoundRect(x+92,245,175,234,30,30);
        g.setColor(new Color(142,154,151));g.fillRoundRect(x+115,125,161,260,54,54);
        g.setColor(new Color(176,180,168));g.fillRoundRect(x,36+lift,205,122,31,31);
        g.setColor(new Color(34,43,41));g.fillRoundRect(x+10,100+lift,81,28,14,14);
        g.setColor(battle.frozen()?Color.CYAN:new Color(249,97,50));g.fillOval(x+28,64+lift,31,22);
    }

    void ball(Graphics2D g,BossBattle battle,GameAssets assets){
        if(battle.ball()!=null){
            double x=battle.ballX(),age=battle.ballAge();
            int baseline=PlantPlacement.roofGroundY(battle.ballRow(),x);
            RoofRig rig=battle.ball()==BossBattle.Ball.ICE?ice:fire;
            if(rig!=null){
                Graphics2D body=(Graphics2D)g.create();
                body.translate(x-75,baseline-170);
                boolean forming=age<BossBattle.BALL_FORM_SECONDS;
                double cycle=battle.ball()==BossBattle.Ball.ICE?29:28;
                rig.draw(body,forming?"form":"role",forming?age/BossBattle.BALL_FORM_SECONDS
                        :(age-BossBattle.BALL_FORM_SECONDS)/cycle,!forming);
                body.dispose();
            }else{
                g.setColor(battle.ball()==BossBattle.Ball.ICE?new Color(133,221,247):new Color(246,113,38));
                g.fillOval((int)x-59,baseline-102,118,107);
            }
        }
        if(battle.burst()!=null){
            double age=battle.burstAge(),x=battle.burstX();
            int y=PlantPlacement.roofGroundY(battle.burstRow(),x)-50;
            if(battle.burst()==BossBattle.Ball.ICE){assets.iceShroom.snow(g,x,y+20,age/.4,80,100);}
            else{JalapenoArt.ballBurst(assets,g,x,y,age);}
        }
    }
}
