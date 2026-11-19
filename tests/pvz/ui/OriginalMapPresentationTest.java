package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 原素材图标、两种陷阱待机及停止绘制时的相位，全部走实际绘图入口。 */
public final class OriginalMapPresentationTest {
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();SeedBankArt bank=new SeedBankArt(assets);
        BufferedImage sheet=new BufferedImage(720,((PlantType.values().length+9)/10)*130,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();
        g.setColor(new Color(222,226,187));g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());int index=0;
        for(PlantType type:PlantType.values()){
            check(assets.characterPortrait(GamePanel.pictureKey(type))!=null,"每种植物都有对应的原素材头像："+type);
            check(bank.drawProvidedPacket(g,type,index%10*72+5,index/10*130+5,60,84),"所有植物卡片共用原素材图标："+type);
            g.setFont(new Font("Microsoft YaHei",Font.PLAIN,10));g.setColor(Color.DARK_GRAY);g.drawString(type.getName(),index%10*72+3,index/10*130+108);index++;
        }
        g.dispose();ImageIO.write(sheet,"png",Path.of("out","all-original-plant-cards.png").toFile());
        GameAssets.Key[] zombies={GameAssets.Key.ZOMBIE_WALK,GameAssets.Key.CONE_WALK,GameAssets.Key.BUCKET1,
                GameAssets.Key.FLAG_WALK,GameAssets.Key.POLE_RUN,GameAssets.Key.DOOR1,GameAssets.Key.FOOTBALL_HELMET,
                GameAssets.Key.PAPER_ICON,GameAssets.Key.BLACK_HELMET,GameAssets.Key.RED_PAPER,GameAssets.Key.DANCER,
                GameAssets.Key.BACKUP,GameAssets.Key.JACK,GameAssets.Key.IMP,GameAssets.Key.GARG,GameAssets.Key.RED_GARG,
                GameAssets.Key.ZAMBONI,GameAssets.Key.NUT_ZOMBIE,GameAssets.Key.TALL_NUT_ZOMBIE,GameAssets.Key.BOBSLED,
                GameAssets.Key.BALLOON,GameAssets.Key.DIGGER,GameAssets.Key.LADDER_ZOMBIE,GameAssets.Key.CATAPULT,
                GameAssets.Key.BUNGEE,GameAssets.Key.DOLPHIN,GameAssets.Key.SNORKEL,GameAssets.Key.POGO,GameAssets.Key.ZOMBOSS};
        BufferedImage gallery=new BufferedImage(136*6,240*5,BufferedImage.TYPE_INT_RGB);Graphics2D galleryGraphics=gallery.createGraphics();
        galleryGraphics.setColor(new Color(233,235,205));galleryGraphics.fillRect(0,0,gallery.getWidth(),gallery.getHeight());
        var hashes=new java.util.HashSet<Integer>();
        for(int i=0;i<zombies.length;i++){
            BufferedImage icon=new BufferedImage(136,220,BufferedImage.TYPE_INT_ARGB);Graphics2D pg=icon.createGraphics();
            check(AlmanacDialog.drawPortrait(assets,zombies[i],true,pg),"图鉴角色必须有自己的完整素材："+zombies[i]);pg.dispose();
            check(hashes.add(java.util.Arrays.hashCode(icon.getRGB(0,0,136,220,null,0,136))),"不同僵尸不能共用普通僵尸照片："+zombies[i]);
            galleryGraphics.drawImage(icon,i%6*136,i/6*240,null);
            galleryGraphics.setFont(new Font("Dialog",Font.PLAIN,10));galleryGraphics.setColor(Color.DARK_GRAY);galleryGraphics.drawString(zombies[i].name(),i%6*136+4,i/6*240+234);
        }
        galleryGraphics.dispose();ImageIO.write(gallery,"png",Path.of("out","all-original-zombie-portraits.png").toFile());
        for(Spikeweed plant:new Spikeweed[]{new Spikeweed(0,0),new Spikerock(0,1)}){
            for(int stage=0;stage<(plant instanceof Spikerock?3:1);stage++){
                BufferedImage before=pose(assets,plant);plant.advanceAnimation(.35);BufferedImage later=pose(assets,plant);
                check(!same(before,later),"健康和受损地刺都有原待机动作："+plant.getType()+stage);
                check(same(later,pose(assets,plant)),"不推进游戏时动作不变化");
                if(plant instanceof Spikerock rock){for(int hit=0;hit<Spikerock.STAGE_HITS;hit++){rock.absorbHeavyHit();}}
            }
        }
        System.out.println("PASS: "+PlantType.values().length+" native plant icons/packets, 29 distinct zombie portraits, idle/damaged ground traps, stable paused pose");
    }
    private static BufferedImage pose(GameAssets assets,Plant plant){BufferedImage image=new BufferedImage(200,180,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();check(assets.localCharacters.plant(g,plant,100,100),"原素材绘制");g.dispose();return image;}
    private static boolean same(BufferedImage a,BufferedImage b){return java.util.Arrays.equals(a.getRGB(0,0,200,180,null,0,200),b.getRGB(0,0,200,180,null,0,200));}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}
