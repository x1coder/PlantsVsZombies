package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import pvz.garden.Garden;
import pvz.garden.Garden.Crop;
import static pvz.ui.GardenPanel.*;
import static pvz.ui.GardenSkin.*;

final class GreenhouseView {
    private GreenhouseView() { }

    static String guide(Garden game) {
        if (game.day() == 1 && game.totalHarvested() == 0 && game.water() > 0 && !game.plot(1).ripe()) {
            return "先点第二盆给金铃花浇水，再收第一盆小白花，邻种加成能多赚 4 金币。";
        }
        if (game.neighborBonus(0) > 0) {
            return "相邻的不同作物都成熟了！现在采收第一盆，可多赚 4 金币。";
        }
        return "点成熟的作物采收，点空盆播种，再点一次浇水。";
    }

    static void install(GardenPanel panel) {
        Garden game = panel.garden;
        GardenSkin skin = panel.skin;
        for (Crop crop : Crop.values()) {
            int n=crop.ordinal();
            panel.control("seed."+n,()->(game.owns(crop)?"选择":"解锁")+crop.label,
                    43+n%3*110,142+n/3*108,102,100,
                    (g,hover)->skin.seed(g,crop,game.selected()==crop,hover,game.owns(crop)),()->{
                        if (!game.owns(crop)) {
                            panel.showPage(MARKET);
                            panel.notifyPlayer(crop.label+"种袋需要 "+crop.cost+" 金币，买下后不限播种次数");
                        } else { panel.notifyPlayer(game.select(crop)); }
                    });
        }
        for (int i=0;i<Garden.POTS;i++) {
            int slot=i;
            panel.control("pot."+i,()->describe(game,slot),408+i%3*241,128+i/3*235,222,222,
                    (g,hover)->pot(g,panel,slot,hover),()->{
                        if (slot >= game.potCount()) {
                            panel.showPage(MARKET);
                            panel.notifyPlayer("扩建花架后即可使用 5、6 号花盆");
                        } else { panel.notifyPlayer(game.tend(slot)); }
                    });
        }
        panel.control("sprinkle",()->game.sprinkler()?"一键浇水":"前往引水渠解锁一键浇水",
                40,492,158,50,(g,hover)->skin.button(g,game.sprinkler()?"一键浇水":
                      "一键浇水 "+game.canalsCleared()+"/"+Garden.SPRAY_UNLOCK,0,0,158,50,game.sprinkler(),hover),()->{
                    if (game.sprinkler()) { panel.notifyPlayer(game.sprinkle()); }
                    else { panel.showPage(WATER); }
                });
        panel.control("day","下一天",210,492,158,50,(g,hover)->
                skin.button(g,"下一天  →",0,0,158,50,true,hover),()->panel.notifyPlayer(game.nextDay()));
    }

    static void paint(Graphics2D g, GardenPanel panel) {
        Garden game=panel.garden;
        text(g,"选择种子",204,117,20,CREAM);
        Crop type=game.selected();
        text(g,type.label+"    已采 "+game.harvested(type)+" 盆",204,388,20,GOLD);
        text(g,"浇水 "+type.steps+" 次成熟     售价 "+type.price+" 金币",204,420,17,WHITE);
        text(g,type.season.label+"季采收 +3     异种相邻 +4",204,452,17,MUTED);
        fit(g,game.thirsty()>0?"还有 "+game.thirsty()+" 盆缺水，每盆每天可浇一次":"每 7 天换季，每 4 天有一场阵雨",
                204,577,16,CREAM,308);
        String weather=game.rain()?"阵雨已浇水":game.rainTomorrow()?"明晨有雨":"晴天";
        fit(g,game.season().label+"季   第 "+game.day()+" 天   ·   "+weather,581,114,21,WHITE,344);
        for (int i=0;i<game.waterCapacity();i++) {
            Graphics2D water=(Graphics2D)g.create();
            if (i>=game.water()) { water.setComposite(AlphaComposite.SrcOver.derive(.3f)); }
            panel.skin.water(water,985-(game.waterCapacity()-i)*24,106,25);
            water.dispose();
        }
        text(g,"水量 "+game.water()+" / "+game.waterCapacity(),1052,114,20,BLUE);
    }

    private static String describe(Garden game, int slot) {
        String id=(slot+1)+" 号花盆 ";
        if (slot>=game.potCount()) { return id+"扩建"; }
        var plot=game.plot(slot);
        if (plot.empty()) { return id+"播种"+game.selected().label; }
        return id + plot.crop().label + (plot.ripe() ? " 采收 "+game.proceeds(slot)+" 金币" :
                game.watered(slot) ? " 已浇水" : " 浇水 "+plot.growth()+"/"+plot.crop().steps);
    }

    private static void pot(Graphics2D g, GardenPanel panel, int i, boolean hover) {
        Garden game=panel.garden;
        GardenSkin skin=panel.skin;
        boolean locked=i>=game.potCount();
        var plant=game.plot(i);
        if (locked) { g.setComposite(AlphaComposite.SrcOver.derive(hover?.85f:.47f)); }
        skin.plot(g,plant,111,160,hover);
        g.setComposite(AlphaComposite.SrcOver);
        if (locked) {
            skin.button(g,"扩建花架",24,173,174,42,false,hover);
        } else if (plant.empty()) {
            skin.button(g,"种 "+game.selected().label,24,173,174,42,true,hover);
        } else {
            text(g,plant.crop().label,111,149,16,CREAM);
            if (plant.ripe()) {
                skin.button(g,"  采收  +"+game.proceeds(i),24,173,174,42,true,hover);
                skin.coin(g,53,194,25);
            } else {
                String verb = game.watered(i)?"已浇水":game.water()==0?"缺水":"浇水";
                skin.button(g,verb+"   "+plant.growth()+" / "+plant.crop().steps,24,173,174,42,
                        !game.watered(i) && game.water()>0,hover);
            }
        }
    }
}
