package pvz.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Properties;
import pvz.model.VisualEffect;

/** 碾压使用原版locator曲线，身体先翻转压缩，再甩出头和手臂；不复用普通倒地。 */
final class DeathArt {
    private final GameAssets assets;
    private final double[][] frames=new double[8][6];
    private Sprite puff;
    private boolean originalCurve;
    DeathArt(GameAssets assets) {
        this.assets=assets;
        for(int i=0;i<8;i++){frames[i]=new double[]{i*25,i*17,i*14,i*14,1-i*.10,1};}
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=DeathArt.class.getResourceAsStream("/graphics/Death/mowed.properties")) {
            if(input!=null){Properties data=new Properties();data.load(input);for(int i=0;i<8;i++){
                String[] values=data.getProperty("frame."+i).split(",");for(int j=0;j<6;j++){frames[i][j]=Double.parseDouble(values[j]);}
            }originalCurve=true;}
            var url=DeathArt.class.getResource("/graphics/Death/mower-puff.png");if(url!=null){puff=Sprite.loadAtlas(url,32,8,192,192);}
        } catch(java.io.IOException|RuntimeException error){System.err.println("碾压动作不可用，将使用绘图回退");}
    }
    boolean hasOriginalCurve(){return originalCurve;}
    AffineTransform locator(double age) {
        double f=Math.max(0,Math.min(7,age*8));int i=(int)f,j=Math.min(7,i+1);double t=f-i;double[] p=new double[6];
        for(int n=0;n<6;n++){p[n]=frames[i][n]+(frames[j][n]-frames[i][n])*t;}
        double a=Math.toRadians(p[2]),b=Math.toRadians(p[3]);
        return new AffineTransform(Math.cos(a)*p[4],Math.sin(a)*p[4],-Math.sin(b)*p[5],Math.cos(b)*p[5],p[0],p[1]);
    }
    void draw(Graphics2D graphics,VisualEffect effect,double x,double baseline) {
        Graphics2D g=(Graphics2D)graphics.create();double age=effect.getAge();boolean airborne=effect.getKind()==VisualEffect.Kind.MOWER_PUFF;
        if(!airborne && age<1) {
            Graphics2D body=(Graphics2D)g.create();double rootX=x-45*.92,rootY=baseline-123*.92;
            // 将骨骼原点的变换搬到世界坐标；保持现场角色的衣服、姿态和断臂状态。
            body.translate(rootX,rootY);body.scale(.92,.92);body.transform(locator(age));body.scale(1/.92,1/.92);body.translate(-rootX,-rootY);
            if(!assets.drawMowedPose(body,effect,x,baseline)) {
                body.setColor(new Color(112,128,94));body.fillOval((int)x-19,(int)baseline-120,38,40);
                body.setColor(new Color(111,82,61));body.fillRect((int)x-19,(int)baseline-82,38,60);
            }
            body.dispose();
        }
        if(airborne && age<.55) {
            if(puff!=null){g.drawImage(puff.canvasPhase(Math.min(.999999,age/.55)),(int)x-96,(int)baseline-178,null);}
            else {g.setColor(new Color(183,190,161,(int)(180*(1-age/.55))));int r=(int)(25+age*70);g.fillOval((int)x-r,(int)baseline-90-r,r*2,r*2);}
        }
        double release=age-(airborne?0:1);
        if(release>=0) {
            BufferedImage head=assets.advancedHead(effect);if(head==null){head=assets.trimmedImage(GameAssets.Key.MOWED_HEAD);}
            particle(g,head,x+(airborne?0:106),baseline-15,release,1.8,-145,-170,effect.getAdvancedKind()!=null && effect.getAdvancedKind().equals("paper")?.735:.8,0,7);
            if(!effect.wasArmLost()) {particle(g,assets.trimmedImage(GameAssets.Key.MOWED_ARM),x+(airborne?20:120),baseline-13,release,.6,-170,-135,.8,-Math.PI/2,-5);}
        }
        if(effect.getMowedConeStage()<3) {
            GameAssets.Key key=new GameAssets.Key[]{GameAssets.Key.CONE_PROP1,GameAssets.Key.CONE_PROP2,GameAssets.Key.CONE_PROP3}[effect.getMowedConeStage()];
            particle(g,assets.trimmedImage(key),x-7,baseline-135,age,1.5,28,-65,.74,0,2.4);
        }
        if(effect.getMowedBucketStage()<3){
            GameAssets.Key key=new GameAssets.Key[]{GameAssets.Key.BUCKET1,GameAssets.Key.BUCKET2,GameAssets.Key.BUCKET3}[effect.getMowedBucketStage()];
            particle(g,assets.trimmedImage(key),x-6,baseline-140,age,1.5,28,-65,.8,0,2.4);
        }
        if(effect.wasFlag()){particle(g,assets.trimmedImage(GameAssets.Key.FLAG_PROP),x+17,baseline-82,age,1.5,16,-25,.92,0,1.4);}
        if(effect.getMowedFootballStage()<3){particle(g,assets.trimmedImage(GameAssets.Key.FOOTBALL_HELMET),x-14,baseline-125,age,1.5,25,-60,.8,0,2.2);}
        if(effect.getMowedDoorStage()<3){
            GameAssets.Key key=new GameAssets.Key[]{GameAssets.Key.DOOR1,GameAssets.Key.DOOR2,GameAssets.Key.DOOR3}[effect.getMowedDoorStage()];
            particle(g,assets.trimmedImage(key),x-18,baseline-65,age,1.5,-20,-40,.8,0,-1.4);
        }
        if(effect.wasPoleVaulter() && effect.carriedPole()){particle(g,assets.trimmedImage(GameAssets.Key.POLE_PROP),x-18,baseline-115,age,1.5,-10,-30,.74,0,-1.3);}
        g.dispose();
    }
    private void particle(Graphics2D graphics,BufferedImage image,double x,double y,double age,double life,double vx,double vy,double scale,double angle,double spin) {
        if(age<0 || age>=life){return;}
        double floor=y+15,landing=(-vy+Math.sqrt(vy*vy+4*220*15))/(2*220),t=Math.min(age,landing);
        double px=x+vx*t,py=y+vy*t+220*t*t;
        if(age>landing){double since=age-landing;py=floor-5*Math.abs(Math.sin(since*15))*Math.exp(-since*6);px+=vx*.1*since;}
        Graphics2D g=(Graphics2D)graphics.create();g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,(life-age)/.2)));
        g.translate(px,py);g.rotate(angle+spin*Math.min(age,landing));
        if(image!=null){g.scale(scale,scale);g.drawImage(image,-image.getWidth()/2,-image.getHeight()/2,null);}
        else {g.setColor(new Color(131,151,108));g.fillOval(-12,-13,25,26);}
        g.dispose();
    }
}
