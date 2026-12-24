package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import pvz.garden.Canal;
import pvz.garden.Garden;
import static pvz.ui.GardenSkin.*;

final class CanalView {
    // NESW 位掩码直接查找等宽制表字符。同一字面框对齐转角和直线。
    private static final String PORTS = " ╹╺┗╻┃┏┣╸┛━┻┓┫┳╋";
    private static final Font SYMBOLS = new Font(Font.MONOSPACED,Font.PLAIN,72);
    private record Board(int x, int y, int cell, int width) {
        static Board of(Canal c) {
            int size=Math.min(116,Math.min(588/c.width(),414/c.height()));
            return new Board(770-c.width()*size/2,356-c.height()*size/2,size,c.width()*size);
        }
    }
    private CanalView() { }

    static void install(GardenPanel panel) {
        Garden game=panel.garden;
        Canal c=game.canal();
        GardenSkin skin=panel.skin;
        Board b=Board.of(c);
        for (int i=0;i<Canal.count();i++) {
            int n=i;
            panel.control("stage."+n,()->"第 "+(n+1)+" 关 "+game.canal(n).name(),
                    38+83*(i%4),143+83*(i/4),79,78,(g,hover)->{
                        boolean active=game.stage()==n;
                        skin.button(g,"",0,0,79,78,game.unlocked(n),hover);
                        if (active) { g.setColor(GOLD); g.drawRect(3,3,72,71); }
                        text(g,(n+1)+"",39,33,22,active?GOLD:WHITE);
                        int count = game.canal(n).bestStars();
                        String stars = "★".repeat(count)+"☆".repeat(3-count);
                        fit(g,game.unlocked(n)?stars:"待解锁",39,61,15,count>0?GOLD:MUTED,72);
                    },()->{
                        int old=game.stage();
                        panel.notifyPlayer(game.chooseStage(n));
                        if (old!=game.stage()) { panel.rebuild(); }
                    });
        }
        for (int i=0;i<c.size();i++) {
            if (c.ports(i)==0) { continue; }
            int n=i;
            panel.control("pipe."+i,()->"水渠 "+(n/c.width()+1)+" 行 "+(n%c.width()+1)+" 列 "+PORTS.charAt(c.ports(n)),
                    b.x+i%c.width()*b.cell,b.y+i/c.width()*b.cell,b.cell,b.cell,
                    (g,hover)->piece(g,skin,c,n,b.cell,hover),
                    ()->panel.notifyPlayer(game.turn(n,false)),()->panel.notifyPlayer(game.turn(n,true)));
        }
        panel.control("hint","提示一步",39,434,157,47,(g,hover)->
                skin.button(g,"提示一步",0,0,157,47,!c.solved(),hover),()->panel.notifyPlayer(game.hint()));
        panel.control("reset","重试本关",211,434,157,47,(g,hover)->
                skin.button(g,"重试本关",0,0,157,47,true,hover),()->panel.notifyPlayer(game.restartCanal()));
        panel.control("next",()->next(game),39,492,329,47,(g,hover)->
                skin.button(g,next(game),0,0,329,47,true,hover),()->{
                    if (game.unlocked(game.stage()+1)) {
                        panel.notifyPlayer(game.chooseStage(game.stage()+1));
                        panel.rebuild();
                    } else { panel.showPage(GardenPanel.HOME); }
                });
    }

    private static String next(Garden game) {
        return game.unlocked(game.stage()+1) ? "下一关  →" : "返回温室";
    }

    private static void piece(Graphics2D g, GardenSkin skin, Canal c, int i, int size, boolean hover) {
        boolean wet=c.wet(i);
        skin.button(g,"",0,0,size,size,!wet,hover && c.movable(i));
        Rectangle2D box=SYMBOLS.createGlyphVector(g.getFontRenderContext(),"╋").getVisualBounds();
        g.translate(size*.5,size*.5);
        g.scale(size/box.getWidth(),size/box.getHeight());
        g.setFont(SYMBOLS);
        String shape=PORTS.substring(c.ports(i),c.ports(i)+1);
        float x=(float)-box.getCenterX(), y=(float)-box.getCenterY();
        g.setColor(new Color(24,17,11));
        g.drawString(shape,x,y+1.8f);
        g.setColor(wet?BLUE:hover?GOLD:CREAM);
        g.drawString(shape,x,y);
    }

    static void paint(Graphics2D g, GardenPanel panel) {
        Garden game=panel.garden;
        GardenSkin skin=panel.skin;
        Canal c=game.canal();
        Board b=Board.of(c);
        text(g,"引水渠  ·  "+c.name(),204,117,20,CREAM);
        text(g,"旋转 "+c.moves()+" 步   /   参考 "+c.par()+" 步",204,339,19,WHITE);
        String note = c.bestStars()>0?"纪录 "+c.bestMoves()+" 步    最高 "+c.bestStars()+" 星":"每颗新星奖励 "+Garden.STAR_REWARD+" 金币";
        text(g,note,204,372,17,GOLD);
        text(g,c.helped()?"已用提示，本次最多 1 星":"用提示本关最多 1 星，可重试",204,405,16,MUTED);
        text(g,game.sprinkler()?"已解锁一键浇水":"一键浇水   "+game.canalsCleared()+" / 3 关",204,578,17,GREEN);
        text(g,"已通 "+c.wetCount()+" / "+c.pipeCount()+" 段      出口 "+c.fed()+" / "+c.outlets()
                +"      漏口 "+c.leaks(),770,118,21,CREAM);
        int sourceY=b.y+b.cell*c.inletRow()+b.cell/2;
        skin.water(g,b.x-40,sourceY-9,47);
        text(g,"水源 →",b.x-38,sourceY+29,16,BLUE);
        for (int row=0;row<c.height();row++) {
            if (!c.outlet(row)) { continue; }
            int i=(row+1)*c.width()-1;
            boolean fed = c.wet(i) && (c.ports(i)&Canal.EAST)!=0;
            int x=b.x+b.width+39,y=b.y+row*b.cell+b.cell/2;
            Graphics2D flower=(Graphics2D)g.create();
            if (!fed) { flower.setComposite(AlphaComposite.SrcOver.derive(.65f)); }
            skin.produce(flower,Garden.Crop.BELL,x,y-7,40);
            flower.dispose();
            text(g,fed?"已通":"出口",x,y+30,15,fed?GREEN:CREAM);
        }
        String footer=c.solved()?"接通成功    "+"★".repeat(c.stars())+"☆".repeat(3-c.stars()):
                "蓝色表示已通水     左键右转  ·  右键左转";
        text(g,footer,770,597,19,c.solved()?GOLD:WHITE);
    }
}
