package pvz.ui;

import java.nio.file.Files;
import java.nio.file.Path;
import pvz.model.PlantType;
import pvz.persistence.GameSaveStore;

/** 验证换目录启动、仅项目素材运行，以及缺少对应图标时的回退边界。 */
public final class SuppliedAssetsTest {
    private SuppliedAssetsTest(){ }
    public static void main(String[] args)throws Exception{
        String previous=System.getProperty("pvz.graphics.dir");
        try{
            System.clearProperty("pvz.graphics.dir");
            Path config=GameSaveStore.defaultDirectory().resolve("graphics-folder.txt");
            if(Files.isRegularFile(config)){
                Path expected=Path.of(Files.readString(config).strip());
                if(Files.isDirectory(expected)){
                    var root=LocalCharacterArt.class.getDeclaredField("root");root.setAccessible(true);
                    check(expected.equals(root.get(new LocalCharacterArt())),"IDE或其他工作目录仍可找到项目旁的素材配置");
                }
            }
            // 明确关闭本机素材路径，确保没有偷偷依赖开发电脑上的文件。
            System.setProperty("pvz.graphics.dir",Path.of("__missing_graphics_directory__").toAbsolutePath().toString());
            LocalCharacterArt art=new LocalCharacterArt();
            long plants=java.util.Arrays.stream(PlantType.values()).filter(type->art.plantPortrait(type)!=null).count();
            check(plants==31,"仅项目内资源也包含31种植物头像");
            check(java.util.Arrays.stream(PlantType.values()).filter(type->art.card(type)!=null).count()==15,
                    "仅项目内资源也包含15张整卡");
            for(GameAssets.Key key:new GameAssets.Key[]{GameAssets.Key.ZOMBIE_WALK,GameAssets.Key.CONE_WALK,
                    GameAssets.Key.BUCKET1,GameAssets.Key.FLAG_WALK,GameAssets.Key.POLE_RUN,GameAssets.Key.DOOR1,
                    GameAssets.Key.FOOTBALL_HELMET,GameAssets.Key.PAPER_ICON,GameAssets.Key.DANCER,
                    GameAssets.Key.BACKUP,GameAssets.Key.JACK,GameAssets.Key.IMP,GameAssets.Key.ZAMBONI,
                    GameAssets.Key.DOLPHIN,GameAssets.Key.SNORKEL}){
                check(art.portrait(key)!=null,"已打包的僵尸图鉴头像 "+key);
            }
            check(art.portrait(GameAssets.Key.BLACK_HELMET)==null && art.plantPortrait(PlantType.COB_CANNON)==null,
                    "没有原头像的角色留给原有绘制逻辑");
            for(String path:new String[]{"Plants/Garlic/Garlic.gif","Plants/Garlic/Garlic_body2.gif",
                    "Plants/Garlic/Garlic_body3.gif","Plants/Spikeweed/0.gif","Plants/Spikeweed/Spikeweed.gif",
                    "Plants/TwinSunflower/TwinSunflower1.gif","Plants/TwinSunflower/TwinSunflower.gif"}){
                check(art.load(path)!=null,"动作随项目打包 "+path);
            }
            System.out.println("PASS: packaged native portraits/cards/actions and launch-directory-independent settings");
        }finally{
            if(previous==null){System.clearProperty("pvz.graphics.dir");}
            else{System.setProperty("pvz.graphics.dir",previous);}
        }
    }
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
