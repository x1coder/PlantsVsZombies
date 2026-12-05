package pvz.ui;
import java.awt.*;
import pvz.model.GameModel;
/** 进度条在草坪底边以下，旗帜仍与模型的大波里程点同步。 */
final class WaveProgressView {
    static final int TOP=647;
    private WaveProgressView() { }
    static void draw(Graphics2D g,GameAssets assets,GameModel model) {
        var lawn=model.getLawnChallenge();
        int waveCount=lawn==null?model.getWaves().getWaveCount():lawn.flagCount()+1;
        int w=Math.max(200,waveCount*21+15),x=1144-w,y=655;
        if(!assets.drawRegion(GameAssets.Key.FLAG_METER,g,x,y,w,21,0,0,158,24)) {
            g.setColor(new Color(45,46,61));g.fillRoundRect(x,y,w,21,7,7);
        }
        double progress=lawn==null?model.getWaves().getProgress():lawn.progress();int fill=(int)((w-12)*progress);
        if(fill>0) {
            Graphics2D bar=(Graphics2D)g.create();bar.clipRect(x+w-6-fill,y+3,fill,14);
            if(!assets.drawRegion(GameAssets.Key.FLAG_METER,bar,x,y,w,21,0,24,158,22)) {bar.setColor(new Color(113,166,44));bar.fillRect(x+6,y+3,w-12,14);}bar.dispose();
        }
        int left=x+12,right=x+w-15;
        for(int wave=2;wave<=waveCount;wave++) {
            double start=lawn==null?model.getWaves().waveStartProgress(wave):((wave-1)*10-1)/(double)lawn.waveCount();
            int flagX=right-(int)Math.round(start*(right-left));
            boolean announced=lawn==null?model.getWaves().getHugeWaveNumber()>=wave-1:lawn.announcedFlags()>=wave-1;
            int flagY=announced?TOP:TOP+4;
            g.setColor(new Color(57,55,68));g.setStroke(new BasicStroke(1.5f));g.drawLine(flagX,flagY,flagX,y+17);
            if(!assets.drawRegion(GameAssets.Key.FLAG_PARTS,g,flagX-2,flagY,19,23,52,0,22,24)) {g.setColor(new Color(163,43,29));g.fillRect(flagX+1,flagY,14,11);}
        }
        int head=right-(int)Math.round(progress*(right-left))-11;
        if(!assets.drawRegion(GameAssets.Key.FLAG_PARTS,g,head,TOP+3,24,25,0,0,24,24)) {g.setColor(new Color(146,161,115));g.fillOval(head,TOP+3,24,24);}
        String label=label(model);
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,11));int tx=x-10-g.getFontMetrics().stringWidth(label);
        Color light=new Color(255,246,196),dark=new Color(39,39,35);
        g.setColor(model.isPool()?dark:light);g.drawString(label,tx+1,y+17);
        g.setColor(model.isPool()?light:dark);g.drawString(label,tx,y+16);
    }
    static String label(GameModel model){
        if(model.getLawnChallenge()!=null){var c=model.getLawnChallenge();return c.name()+" · 第 "+c.wave()+"/"+c.waveCount()+" 批 · "+c.flagCount()+"面旗帜";}
        int huge=model.getWaves().getHugeWaveNumber(),total=model.getWaves().getHugeWaveCount();
        if(model.isSurvival()){return model.getStageName()+(huge==0?" · 前奏 · ":" · 大波 "+huge+"/")+total;}
        return "关卡"+model.getLevel().getName()+(total==0?" · 入门":huge==0?" · 前奏 · "+total+"大波":" · 大波 "+huge+"/"+total);
    }
}
