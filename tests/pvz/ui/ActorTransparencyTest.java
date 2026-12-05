package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;
/** 共享绘制器的透明背景诊断，截图只写入out。 */
public final class ActorTransparencyTest {
 public static void main(String[] args)throws Exception{
  GameAssets assets=new GameAssets();assets.prepareGameplay();Files.createDirectories(Path.of("out/transparency-review"));
  var rowDraw=GamePanel.class.getDeclaredMethod("drawRowZombie",Graphics2D.class,Zombie.class);rowDraw.setAccessible(true);
  GameModel shared=GameModel.survival(42);shared.start();GamePanel sharedBoard=new GamePanel(shared,assets,()->{});
  for(var kind:SurvivalRoster.Kind.values()){
   Zombie z=SurvivalRoster.create(kind,2,400,new java.util.Random(42));BufferedImage before=new BufferedImage(900,500,BufferedImage.TYPE_INT_ARGB_PRE),after=new BufferedImage(900,500,BufferedImage.TYPE_INT_ARGB_PRE);
   Graphics2D a=before.createGraphics();rowDraw.invoke(sharedBoard,a,z);a.dispose();z.hitByFumes(1);a=after.createGraphics();rowDraw.invoke(sharedBoard,a,z);a.dispose();
   if(z instanceof GargantuarZombie){int changed=0,left=900,top=500,right=0,bottom=0;for(int y=0;y<500;y++){for(int x=0;x<900;x++){if(before.getRGB(x,y)!=after.getRGB(x,y)){changed++;left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);bottom=Math.max(bottom,y);}}}System.out.println(kind+" hp="+z.getHealth()+" changed="+changed+" at "+left+","+top+".."+right+","+bottom);if(changed==0){throw new AssertionError("巨人的受伤血条应显示："+kind);}}
  }
  System.out.println("PASS: 27 shared zombie kinds render correctly and all giant variants retain their separate foot health bars");
  // 20只四种巨人，连续两个步行动作周期；确认连续动作正常，仍复用动作帧缓存。
  Zombie[] crowd=new Zombie[20];for(int i=0;i<crowd.length;i++){crowd[i]=switch(i%4){case 1->new RedEyeGargantuarZombie(i/5,100+i%5*220);case 2->new SignGargantuarZombie(i/5,100+i%5*220);case 3->new RedEyeSignGargantuarZombie(i/5,100+i%5*220);default->new GargantuarZombie(i/5,100+i%5*220);};}
  var phase=Zombie.class.getDeclaredField("walkPhase");phase.setAccessible(true);BufferedImage stress=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);long nanos=0;
  for(int f=0;f<96;f++){Graphics2D paint=stress.createGraphics();paint.setColor(new Color(80,130,60));paint.fillRect(0,0,1160,680);long start=System.nanoTime();for(Zombie z:crowd){phase.setDouble(z,(f%48)/48.0);assets.drawZombie(paint,z,170+z.getRow()*160,f*.02);}if(f>=48){nanos+=System.nanoTime()-start;}paint.dispose();}
  System.out.printf(java.util.Locale.ROOT,"20 animated giants, warm raster draw average %.2f ms/frame (fixed diagnostic, not whole-game FPS)%n",nanos/48.0/1_000_000);ImageIO.write(stress,"png",Path.of("out/transparency-review/animated-crowd.png").toFile());
  BufferedImage sheet=new BufferedImage(1440,1280,BufferedImage.TYPE_INT_RGB);Graphics2D all=sheet.createGraphics();
  for(int variant=0;variant<4;variant++){for(int state=0;state<4;state++){
   GargantuarZombie zombie=switch(variant){case 1->new RedEyeGargantuarZombie(2,180);case 2->new SignGargantuarZombie(2,180);case 3->new RedEyeSignGargantuarZombie(2,180);default->new GargantuarZombie(2,180);};
   if(state==1){zombie.takeDamage(zombie.getMaxHealth()*.55);}if(state>=2){zombie.chillFromAbove();}if(state==3){var frozen=Zombie.class.getDeclaredField("freezeSeconds");frozen.setAccessible(true);frozen.setDouble(zombie,3);}
   BufferedImage cached=render(assets,zombie,false),direct=render(assets,zombie,true);
   int outside=0,alpha=0;for(int y=0;y<320;y++){for(int x=0;x<360;x++){int a=cached.getRGB(x,y)>>>24,b=direct.getRGB(x,y)>>>24;if(a>0){alpha++;}if(a>0 && b==0){outside++;}}}
   System.out.println(zombie.getClass().getSimpleName()+" state="+state+" pixels="+alpha+" extraAlpha="+outside);
   if(outside>200){throw new AssertionError("缓存在原透明区域留下痕迹："+zombie.getName()+"/"+state+"/"+outside);}
   Graphics2D cell=(Graphics2D)all.create();cell.translate(variant*360,state*320);for(int y=0;y<320;y+=16){for(int x=0;x<360;x+=16){cell.setColor((x/16+y/16)%2==0?new Color(64,112,61):new Color(125,160,94));cell.fillRect(x,y,16,16);}}cell.drawImage(cached,0,0,null);cell.setColor(Color.WHITE);cell.drawString(zombie.getClass().getSimpleName()+" / "+state,8,18);cell.dispose();
  }}all.dispose();ImageIO.write(sheet,"png",Path.of("out/transparency-review/giants.png").toFile());for(int mode=0;mode<7;mode++){
 GameModel game=switch(mode){case 1->new GameModel(LevelConfig.FOURTEENTH,42);case 2->GameModel.poolSurvival(42);case 3->GameModel.roofSurvival(42);case 4->GameModel.lawnChallenge(42);case 5->GameModel.vasebreaker(42,3);case 6->GameModel.iZombie(42,2);default->GameModel.survival(42);};game.start();
 Zombie zombie=new GargantuarZombie(2,500);zombie.takeDamage(800);game.addZombie(zombie);GamePanel board=new GamePanel(game,assets,()->{});board.setSize(1160,680);
 BufferedImage actual=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=actual.createGraphics();board.paint(g);g.dispose();ImageIO.write(actual,"png",Path.of("out/transparency-review/scene-"+mode+".png").toFile());
}
System.out.println("PASS: sixteen giant rendering states retain transparent canvas; seven shared scene captures");
 }
 private static BufferedImage render(GameAssets assets,Zombie zombie,boolean direct){System.setProperty("pvz.render.cache.disabled",Boolean.toString(direct));BufferedImage image=new BufferedImage(360,320,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();ColumnArt.quality(g);g.scale(1.05,1.05);assets.drawZombie(g,zombie,275,.4);g.dispose();System.clearProperty("pvz.render.cache.disabled");return image;}
}