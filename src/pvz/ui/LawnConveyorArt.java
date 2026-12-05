package pvz.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.LawnChallenge;

/** 草坪传送带只负责道具层，战场、角色、子弹和死亡动作全部复用GamePanel。 */
final class LawnConveyorArt {
    static final double SCALE=1.04;
    static final int LEFT=36;
    static final Rectangle PRIZE=new Rectangle(497,270,166,136);
    private final BowlingArt conveyor;
    private final SeedBankArt cards;
    LawnConveyorArt(BowlingArt conveyor,SeedBankArt cards){this.conveyor=conveyor;this.cards=cards;}
    static double beltX(double x){return (x-LEFT)/SCALE;}
    static double beltY(double y){return y/SCALE;}
    void header(Graphics2D g,GameModel game){
        Graphics2D belt=(Graphics2D)g.create();belt.translate(LEFT,0);belt.scale(SCALE,SCALE);
        conveyor.belt(belt,game.getElapsed());
        belt.clipRect(LawnChallenge.BELT_LEFT,0,LawnChallenge.BELT_RIGHT-LawnChallenge.BELT_LEFT,86);
        for(var p:game.getLawnChallenge().packets()){
            cards.drawUsablePacket(belt,p.type(),(int)Math.round(p.x()),LawnChallenge.CARD_Y,
                    LawnChallenge.CARD_WIDTH,LawnChallenge.CARD_HEIGHT);
            if(p==game.getLawnChallenge().selected()){
                belt.setColor(new Color(255,239,128));belt.drawRect((int)Math.round(p.x()),LawnChallenge.CARD_Y,49,69);
            }
        }
        belt.dispose();
    }
    void overlay(Graphics2D g,GameModel game,int pointerX,int pointerY){
        if(game.getState()!=GameState.WON){
            g.setFont(new java.awt.Font("Microsoft YaHei",java.awt.Font.BOLD,13));
            g.setColor(game.isNight() || game.isPool()?new Color(246,236,187):new Color(57,55,36));g.drawString(game.getLawnChallenge().name()+" · 从传送带拿植物种植 · 右键放回 · 空格暂停",20,672);
        }
    }
}
