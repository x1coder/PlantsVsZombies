package pvz.ui;

import java.awt.*;
import pvz.model.*;

/** 屋顶只换坐标，选卡、卡片、阳光和角色仍使用现有素材和规则。 */
final class RoofSurvivalHud {
    static final double UI_SCALE=800.0/1160;
    private final GameAssets assets;
    private final GamePanel actors;
    private CobCannon aiming;
    RoofSurvivalHud(GameAssets assets,GamePanel actors){this.assets=assets;this.actors=actors;}
    void clear(){aiming=null;actors.clearSelection();}
    void afterBattleStep(GameModel game, int previousDay) {
        actors.afterBattleStep(previousDay);
        if (aiming != null && (previousDay != game.getSurvivalRound() || !game.canAimCobCannon(aiming))) {
            aiming = null;
        }
    }
    void cancelAim(){aiming=null;}
    boolean isSelecting(){return actors.isSeedSelectionAnimating();}
    void hover(GameModel game,double x,double y){if(game.isChoosingSeeds()){actors.seedHover((int)(x/UI_SCALE),(int)(y/UI_SCALE));}}
    static double worldY(double x,double y){return PlantPlacement.roofWorldY(PlantPlacement.roofWorldX(x),y);}
    static double roofY(double worldX,double worldY){return PlantPlacement.roofY(worldX,worldY);}
    void click(GameModel game,double x,double y,int button){
        if(button==java.awt.event.MouseEvent.BUTTON3){clear();return;}
        if(button!=java.awt.event.MouseEvent.BUTTON1){return;}
        if(game.isChoosingSeeds()){actors.seedClick((int)(x/UI_SCALE),(int)(y/UI_SCALE));return;}
        if(game.getState()!=GameState.RUNNING || game.isSurvivalTransition()){return;}
        if(aiming!=null && !game.canAimCobCannon(aiming)){aiming=null;}
        if(y<90*UI_SCALE && x<(GamePanel.SHOVEL_X+GamePanel.SHOVEL_WIDTH+8)*UI_SCALE){aiming=null;actors.seedClick((int)(x/UI_SCALE),(int)(y/UI_SCALE));return;}
        if(aiming!=null && y>=90*UI_SCALE && y<600 && x>=0 && x<800){
            double targetX=Math.max(0,Math.min(GameConfig.LAWN_WIDTH-.01,PlantPlacement.roofWorldX(x)));
            double targetY=Math.max(0,Math.min(game.getBoardHeight()-.01,worldY(x,y)));
            if(game.fireCobCannon(aiming,targetX,targetY)){aiming=null;}return;
        }
        for(Sun sun:game.getSuns()){if(Math.hypot(x-PlantPlacement.roofX(sun.getX()),y-roofY(sun.getX(),sun.getY()))<Math.max(22,38*sun.getScale())){game.collectSun(sun.getX(),sun.getY());return;}}
        if(!actors.isShovelSelected() && !actors.isPlantSelected()){
            CobCannon cannon=actors.readyCannonAt(game,x,y);if(cannon!=null){aiming=cannon;return;}
        }
        int col=ColumnArt.colAt(x),row=ColumnArt.rowAt(y,col);if(col<0 || col>=9 || row<0 || row>=5){return;}
        if(actors.isShovelSelected()){if(game.shovel(row,col)){actors.clearSelection();}return;}
        if(actors.isPlantSelected()){if(game.plant(actors.selectedPlant(),row,col)){actors.clearSelection();}return;}
    }
    void bank(Graphics2D g){Graphics2D ui=(Graphics2D)g.create();ui.scale(UI_SCALE,UI_SCALE);actors.drawRoofBank(ui);ui.dispose();}
    void chooser(Graphics2D g){Graphics2D ui=(Graphics2D)g.create();ui.scale(UI_SCALE,UI_SCALE);actors.drawRoofChooser(ui);ui.dispose();}
    void progress(Graphics2D g, double mouseX, double mouseY) {
        Graphics2D ui = (Graphics2D) g.create();
        ui.translate(0, 600 - GamePanel.HEIGHT * UI_SCALE);
        ui.scale(UI_SCALE, UI_SCALE);
        int col = ColumnArt.colAt(mouseX);
        int row = col < 0 || col >= GameConfig.COLS ? -1 : ColumnArt.rowAt(mouseY, col);
        actors.drawBattleHud(ui, (int) (mouseX / UI_SCALE), (int) (mouseY / UI_SCALE),
                row >= GameConfig.ROWS ? -1 : row, col, aiming != null);
        actors.drawWaveProgress(ui);
        ui.dispose();
    }
    void result(Graphics2D g){Graphics2D ui=(Graphics2D)g.create();ui.scale(800.0/1160,600.0/680);actors.drawLevelResult(ui);ui.dispose();}
    void suns(Graphics2D g,GameModel game){
        for(Sun sun:game.getSuns()){
            Graphics2D light=(Graphics2D)g.create();light.setComposite(AlphaComposite.SrcOver.derive(sun.getOpacity()));
            actors.drawSun(light,(int)PlantPlacement.roofX(sun.getX()),(int)roofY(sun.getX(),sun.getY()),(int)(22*sun.getScale()));light.dispose();
        }
        for(var pickup:game.getSunPickups()){
            double p=pickup.getProgress(),t=p*p*(3-2*p);double targetX=pickup.isPlantTarget()?PlantPlacement.roofX(pickup.getTargetX()):46*UI_SCALE;
            double targetY=pickup.isPlantTarget()?roofY(pickup.getTargetX(),pickup.getTargetY()):42*UI_SCALE;
            int x=(int)(PlantPlacement.roofX(pickup.getX())*(1-t)+targetX*t),y=(int)(roofY(pickup.getX(),pickup.getY())*(1-t)+targetY*t);
            actors.drawSun(g,x,y,(int)Math.max(3,22-12*t));
        }
    }
    void hand(Graphics2D g,GameModel game,double x,double y){
        if(game.getState()!=GameState.RUNNING || x<0 || y<0){return;}
        if(actors.isShovelSelected()){actors.drawShovelCursor(g,x,y,800,600);return;}
        if(aiming!=null){assets.draw(GameAssets.Key.COB_TARGET,g,(int)x-38,(int)y-38,76,76,0);return;}
        if(!actors.isPlantSelected()){return;}int col=ColumnArt.colAt(x),row=ColumnArt.rowAt(y,col);
        PlantType type=game.effectivePlant(actors.selectedPlant());if(type==null){return;}
        if(col<0 || col>=9 || row<0 || row>=5){actors.drawHeldPlant(g,actors.selectedPlant(),x,y,game);return;}
        col=game.upgradeColumn(type,row,col);
        if(!game.canPlantAt(actors.selectedPlant(),row,col)){actors.drawHeldPlant(g,actors.selectedPlant(),x,y,game);return;}
        Graphics2D ghost=(Graphics2D)g.create();ghost.setComposite(AlphaComposite.SrcOver.derive(100/255f));
        PlantType card=actors.selectedPlant();int px=PlantPlacement.roofPottedPlantX(card,col),py=PlantPlacement.roofPottedPlantY(card,row,col);
        if(card==PlantType.COFFEE_BEAN && game.getPlant(row,col)!=null){PlantType host=game.getPlant(row,col).getType();actors.drawCoffee(ghost,PlantPlacement.roofPottedPlantX(host,col)+8,PlantPlacement.roofPottedPlantY(host,row,col)+35,.67,false);}else{actors.drawPlantPreviewPose(ghost,card,px,py,game);}ghost.dispose();
        actors.drawHeldPlant(g,actors.selectedPlant(),x,y,game);
    }
    void shots(Graphics2D g,GameModel game){
        for(Projectile shot:game.getProjectiles()){int x=(int)PlantPlacement.roofX(shot.drawX(1)),y=shot.hasRoofLine()?(int)shot.getRoofY():PlantPlacement.roofGroundY(shot.getRow(),x)-70;
            actors.drawStraightShot(g,shot,x,y);}
        for(var star:game.getStars()){Graphics2D s=(Graphics2D)g.create();double x=PlantPlacement.roofX(star.getX()),y=roofY(star.getX(),star.getY());s.rotate(star.getAngle(),x,y);assets.drawSmallShot(GameAssets.Key.STAR_BALL,s,(int)x-11,(int)y-11,22,22);s.dispose();}
        for(CobProjectile shot:game.getCobProjectiles()){Graphics2D ball=(Graphics2D)g.create();ball.translate(PlantPlacement.roofX(shot.getX())-shot.getX(),roofY(shot.getX(),shot.getY())-shot.getY());assets.cobArt.projectile(ball,shot);ball.dispose();}
    }
}
