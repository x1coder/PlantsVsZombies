package pvz.ui;

import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import pvz.audio.AudioManager;
import pvz.model.GameModel;
import pvz.persistence.GameSaveStore;

/** 管理从开场加载、等待玩家确认到打开主菜单的过程。 */
final class GameStartup {
    record Progress(GameSaveStore store,GameModel model) {
        static Progress read(GameSaveStore adventure,String prefix){
            var file=adventure.getFile();
            var store=new GameSaveStore(file.resolveSibling(prefix+file.getFileName()),!Boolean.getBoolean("pvz.save.disabled"));
            return new Progress(store,store.load().map(GameSaveStore.SavedGame::model).orElse(null));
        }
    }

    record Prepared(GameAssets assets,GamePanel.Art battleArt,BufferedImage lawn,BufferedImage pool,
                    GameSaveStore.SavedGame saved,Progress survival,Progress poolProgress,MenuOpeningArt opening,BowlingArt bowling,Progress roofProgress) { }
    private record TitleReady(TitleArt art,boolean muted) { }

    private final JFrame window = new JFrame("植物大战僵尸");
    private final TitlePanel title = new TitlePanel(this::enterMenu,this::playProgressSound);
    private final GameSaveStore saves = GameSaveStore.defaultStore();
    private AudioManager audio;
    private GameFrame game;
    private Dimension menuPixels;
    private boolean entered;
    private final SwingWorker<Prepared, TitleReady> loading = new SwingWorker<>() {
        private TitleReady opening;

        @Override protected Prepared doInBackground() {
            TitleArt art=new TitleArt();
            GameSaveStore.SavedGame saved=saves.load().orElse(null);
            opening=new TitleReady(art,saved!=null?saved.muted():Boolean.getBoolean("pvz.audio.muted"));
            publish(opening);
            setProgress(19);
            GameAssets assets=new GameAssets(this::setProgress);
            setProgress(86);
            assets.prepareGameplay();
            GamePanel.Art battleArt=new GamePanel.Art(assets);
            setProgress(92);
            BufferedImage lawn=SurvivalMapPanel.preview(assets,false),pool=SurvivalMapPanel.preview(assets,true);
            MenuOpeningArt opening=new MenuOpeningArt();
            opening.prepareEntrance(menuPixels.width,menuPixels.height);
            assets.menuSelector.backdropAt(menuPixels.width,menuPixels.height);
            BowlingArt bowling=new BowlingArt(assets);
            // 高DPI草坪全景在加载线程准备，第一次点进昼夜传送带时无需阻塞界面拉伸底图。
            battleArt.prepareLawnView(menuPixels.width,menuPixels.height);
            setProgress(96);
            return new Prepared(assets,battleArt,lawn,pool,saved,Progress.read(saves,"survival-"),
                    Progress.read(saves,"pool-"),opening,bowling,Progress.read(saves,"roof-"));
        }

        @Override protected void process(List<TitleReady> results) {
            if(window.isDisplayable()){showTitle(results.get(0));}
        }

        @Override protected void done() {
            if(isCancelled() || !window.isDisplayable()){return;}
            try {
                Prepared prepared=get();
                showTitle(opening);
                game=new GameFrame(prepared,saves,audio);
                title.showReady();
            } catch(InterruptedException error) {
                Thread.currentThread().interrupt();
                showError(error);
            } catch(ExecutionException | RuntimeException error) {
                showError(error instanceof ExecutionException?error.getCause():error);
            }
        }
    };

    private void showTitle(TitleReady ready){
        if(audio!=null){return;}
        audio=new AudioManager(AudioManager.Scene.TITLE,ready.muted());
        title.animate(ready.art());
    }

    void show() {
        window.setName("pvz.title");
        window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        title.setPreferredSize(GameFrame.preferredFieldSize(window.getGraphicsConfiguration()));
        window.setContentPane(title);
        window.setResizable(false);
        window.pack();
        menuPixels=MenuPanel.canvasPixels(title.getSize(),window.getGraphicsConfiguration().getDefaultTransform());
        window.setLocationRelativeTo(null);
        window.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) {
                title.stop();
                // 交接成功后，主窗口负责声音和存档。提前关闭时从未启动过一局。
                if(entered){return;}
                loading.cancel(true);
                if(game!=null){game.dispose();}
                else{
                    if(audio!=null){audio.close();}
                    saves.close();
                }
            }
        });
        loading.addPropertyChangeListener(change -> {
            if("progress".equals(change.getPropertyName())){
                title.setLoadingProgress((int)change.getNewValue()/100.0);
            }
        });
        window.setVisible(true);
        loading.execute();
    }

    private void playProgressSound(boolean zombie) {
        if(audio==null){return;}
        audio.play(AudioManager.Cue.TITLE_FLOWER);
        if(zombie){audio.play(AudioManager.Cue.TITLE_ZOMBIE);}
    }

    private void enterMenu() {
        game.setBounds(window.getBounds());
        audio.play(AudioManager.Cue.CLICK);
        game.playMenuOpening();
        game.activate();
        game.setVisible(true);
        entered=true;
        window.dispose();
    }

    private void showError(Throwable error) {
        window.dispose();
        JOptionPane.showMessageDialog(null,"启动失败："+error.getMessage(),"植物大战僵尸",JOptionPane.ERROR_MESSAGE);
    }
}
