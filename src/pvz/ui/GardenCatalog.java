package pvz.ui;

import java.awt.Graphics2D;
import pvz.garden.Garden;
import pvz.garden.Garden.Badge;
import pvz.garden.Garden.Crop;
import pvz.garden.Garden.Tool;
import static pvz.ui.GardenSkin.*;

/** 复用选卡木框和领取按钮，商品和成就的状态均直接读自花房存档。 */
final class GardenCatalog {
    private GardenCatalog() { }

    static void market(GardenPanel panel) {
        Garden game=panel.garden;
        for (Crop crop : Crop.values()) {
            if (crop.cost == 0) { continue; }
            int n=crop.ordinal()-2;
            panel.control("buy."+crop.ordinal(),()->(game.owns(crop)?"去播种":"购买")+crop.label,
                    30+n%3*372,146+n/3*235,356,220,
                    (g,hover)->item(g,panel,hover,crop,null),()->{
                        if (game.owns(crop)) {
                            panel.showPage(GardenPanel.HOME);
                            panel.notifyPlayer(game.select(crop));
                        } else { panel.notifyPlayer(game.buy(crop)); }
                    });
        }
        for (Tool tool : Tool.values()) {
            panel.control("tool."+tool.ordinal(),()->tool.label+(game.owns(tool)?" 已安装":""),
                    402+tool.ordinal()*372,381,356,220,
                    (g,hover)->item(g,panel,hover,null,tool),()->panel.notifyPlayer(game.buy(tool)));
        }
    }

    static void marketHeader(Graphics2D g, GardenPanel panel) {
        Garden game=panel.garden;
        text(g,"种袋与工具",153,120,24,GOLD);
        text(g,"花盆 "+game.potCount()+" / 6       每日水量 "+game.waterCapacity()+"       累计采收 "+game.totalHarvested()+" 盆",
                776,118,19,CREAM);
    }

    private static void item(Graphics2D g, GardenPanel panel, boolean hover, Crop crop, Tool tool) {
        Garden game=panel.garden;
        GardenSkin skin=panel.skin;
        boolean seed = crop != null;
        int cost=seed?crop.cost:tool.cost;
        boolean owned=seed?game.owns(crop):game.owns(tool);
        boolean canBuy=game.balance()>=cost;
        String title=seed?crop.label+"种袋":tool.label;
        skin.panel(g,0,0,356,220);
        text(g,title,178,24,20,CREAM);
        if (seed) {
            skin.produce(g,crop,78,99,76);
            text(g,crop.season.label+"季作物  ·  浇水 "+crop.steps+" 次",228,88,17,WHITE);
            text(g,"每盆售价 "+crop.price+" 金币",228,121,17,MUTED);
        } else {
            if (tool == Tool.RACK) {
                skin.pot(g,60,135,70);
                skin.pot(g,99,112,57);
            } else {
                skin.water(g,64,87,56);
                skin.water(g,103,119,42);
            }
            text(g,tool.description,229,89,17,WHITE);
            text(g,"购买后永久生效",229,121,17,MUTED);
        }
        String button = owned ? seed ? "已拥有  ·  去播种" : "已安装" :
                canBuy ? "购买   "+cost+" 金币" : cost+" 金币   ·   还差 "+(cost-game.balance());
        skin.button(g,button,49,153,258,46,owned?seed:canBuy,hover);
    }

    static void journal(GardenPanel panel) {
        for (Badge badge : Badge.values()) {
            int n=badge.ordinal();
            panel.control("badge."+n,()->badge.label+" "+badge.description+" "+state(panel.garden,badge),
                    30+n%3*372,144+n/3*157,356,146,
                    (g,hover)->badge(g,panel,badge,hover),()->panel.notifyPlayer(panel.garden.claim(badge)));
        }
    }

    static void journalHeader(Graphics2D g, GardenPanel panel) {
        Garden game=panel.garden;
        String progress="冒险 "+game.adventure()+" / 14    解谜 "+game.puzzles()+" / 15    生存纪录    草坪 "
                +game.bestDay(Garden.Map.LAWN)+" 天    泳池 "+game.bestDay(Garden.Map.POOL)+" 天    屋顶 "
                +game.bestDay(Garden.Map.ROOF)+" 天";
        text(g,"可领取 "+game.availableBadges()+" 项",134,119,22,GOLD);
        fit(g,progress,686,118,18,WHITE,879);
    }

    private static String state(Garden game, Badge badge) {
        if (game.claimed(badge)) { return "已领取"; }
        if (game.claimable(badge)) { return "领取  +"+badge.reward+" 金币"; }
        return game.progress(badge)+" / "+badge.target+"   ·   奖励 "+badge.reward+" 金币";
    }

    private static void badge(Graphics2D g, GardenPanel panel, Badge b, boolean hover) {
        Garden game=panel.garden;
        GardenSkin skin=panel.skin;
        skin.panel(g,0,0,356,146);
        text(g,b.label,178,23,19,CREAM);
        switch (b) {
            case FIRST -> skin.produce(g,Crop.DAISY,63,81,74);
            case BOUQUET -> skin.produce(g,Crop.CORN,63,87,58);
            case NEIGHBORS -> skin.produce(g,Crop.BELL,63,86,58);
            case WORKSHOP -> skin.pot(g,63,108,63);
            case STREAM -> skin.water(g,63,86,60);
            case STARS -> skin.gem(g,63,85,57);
            case ADVENTURE -> skin.assets.draw(GameAssets.Key.SUN,g,25,47,75,75,0);
            case PUZZLES -> skin.coin(g,64,84,52);
            case SURVIVAL -> skin.assets.draw(GameAssets.Key.SHOVEL,g,26,48,70,70,0);
        }
        fit(g,b.description,212,65,17,WHITE,238);
        skin.button(g,state(game,b),106,82,217,40,game.claimable(b),hover);
    }
}
