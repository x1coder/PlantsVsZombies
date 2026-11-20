package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 生存地图一页显示，三张场景预览分别对应各自的存档。 */
final class SurvivalMapPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color IVORY = new Color(255, 239, 185);
    private final JButton back = new GameButton("返回主菜单");
    private final MapCard lawn;
    private final MapCard pool;
    private final MapCard roof;
    private final transient BufferedImage garden;

    SurvivalMapPanel(GameAssets assets, Runnable onLawn, Runnable onPool, Runnable onBack) {
        this(preview(assets,false),preview(assets,true),onLawn,onPool,onBack);
    }

    SurvivalMapPanel(BufferedImage lawnImage, BufferedImage poolImage, Runnable onLawn, Runnable onPool, Runnable onBack) {
        this(lawnImage,poolImage,lawnImage,onLawn,onPool,()->{},onBack);
    }
    SurvivalMapPanel(BufferedImage lawnImage,BufferedImage poolImage,BufferedImage roofImage,Runnable onLawn,Runnable onPool,Runnable onRoof,Runnable onBack){
        setLayout(null);
        garden = lawnImage;
        lawn = new MapCard("白天草坪","5 条草地路线",pvz.model.GameModel.SURVIVAL_ROUNDS,garden,onLawn);
        pool = new MapCard("白天泳池","4 条草地路线 · 2 条水路",pvz.model.GameModel.POOL_SURVIVAL_ROUNDS,poolImage,onPool);
        roof = new MapCard("屋顶生存","5 条坡面路线 · 需要花盆",pvz.model.GameModel.ROOF_SURVIVAL_ROUNDS,roofImage,onRoof);
        back.setFont(new Font("Microsoft YaHei",Font.BOLD,17));
        add(lawn);add(pool);add(roof);add(back);
        back.addActionListener(e -> onBack.run());
    }

    void showProgress(boolean lawnSaved, boolean poolSaved) {
        showProgress(lawnSaved,poolSaved,false);
    }
    void showProgress(boolean lawnSaved,boolean poolSaved,boolean roofSaved){
        lawn.setSaved(lawnSaved);
        pool.setSaved(poolSaved);
        roof.setSaved(roofSaved);
    }

    @Override public void doLayout() {
        place(lawn,55,206,326,252);
        place(pool,417,206,326,252);
        place(roof,779,206,326,252);
        place(back,485,563,190,44);
    }

    private void place(Component component, int x, int y, int w, int h) {
        component.setBounds(x*getWidth()/1160,y*getHeight()/680,w*getWidth()/1160,h*getHeight()/680);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D)graphics.create();
        g.scale(getWidth()/1160.0,getHeight()/680.0);
        quality(g);
        g.drawImage(garden,0,0,1160,680,null);
        g.setPaint(new GradientPaint(0,0,new Color(18,34,19,220),0,680,new Color(14,29,23,245)));
        g.fillRect(0,0,1160,680);
        g.setColor(new Color(221,189,113,145));
        g.drawLine(468,124,692,124);
        centered(g,"生存模式",580,100,47,IVORY);
        centered(g,"选择地图",580,151,18,new Color(224,219,186));
        g.dispose();
    }

    static BufferedImage preview(GameAssets assets, boolean pool) {
        var image = new BufferedImage(448,262,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        quality(g);
        Graphics2D world=(Graphics2D)g.create();
        world.scale(448.0/GamePanel.WIDTH,262.0/GamePanel.HEIGHT);
        boolean drawn = pool ? assets.pool.background(world,GamePanel.WIDTH,GamePanel.HEIGHT,0)
                : assets.drawBattleBackground(world,GamePanel.WIDTH,GamePanel.HEIGHT);
        world.dispose();
        if (!drawn) {
            g.setPaint(new GradientPaint(0,0,new Color(153,206,109),448,262,new Color(50,112,58)));
            g.fillRect(0,0,448,262);
            if(pool){g.setColor(new Color(48,174,211));g.fillRect(32,110,391,69);}
        }
        g.dispose();
        return image;
    }
    static BufferedImage roofPreview(GameAssets assets){
        BufferedImage image=new BufferedImage(448,262,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();quality(g);g.scale(448.0/800,262.0/600);new ColumnArt(assets,null).backdrop(g,0);g.dispose();return image;
    }

    private static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private static void centered(Graphics2D g, String text, int x, int y, int size, Color color) {
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,size));
        g.setColor(color);
        g.drawString(text,x-g.getFontMetrics().stringWidth(text)/2,y);
    }

    private static final class MapCard extends JButton {
        private static final long serialVersionUID = 1L;
        private final transient BufferedImage art;
        private final String detail;
        private final int days;
        private boolean saved;

        MapCard(String name, String detail, int days, BufferedImage art, Runnable action) {
            super(name);
            this.art=art;this.detail=detail;this.days=days;
            setContentAreaFilled(false);setBorderPainted(false);setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> action.run());
        }

        void setSaved(boolean saved) {
            this.saved=saved;
            getAccessibleContext().setAccessibleDescription(detail+"，"+days+"天，"+(saved?"继续挑战":"开始挑战"));
            repaint();
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D)graphics.create();
            g.scale(getWidth()/448.0,getHeight()/346.0);
            quality(g);
            boolean active=getModel().isRollover() || hasFocus();
            g.setColor(new Color(12,22,13,175));g.fillRoundRect(4,7,440,339,28,28);
            g.setColor(active?new Color(249,213,124):new Color(162,128,67));g.fillRoundRect(0,0,448,338,26,26);
            g.setPaint(new GradientPaint(0,6,new Color(56,75,40),0,332,new Color(31,48,32)));
            g.fillRoundRect(4,4,440,330,23,23);
            Graphics2D scene=(Graphics2D)g.create();
            scene.clip(new java.awt.geom.RoundRectangle2D.Double(13,13,422,217,14,14));
            scene.drawImage(art,13,-2,422,247,null);
            scene.setPaint(new GradientPaint(0,135,new Color(19,32,21,0),0,230,new Color(19,32,21,226)));
            scene.fillRect(13,135,422,95);scene.dispose();
            centered(g,getText(),224,208,31,IVORY);
            g.setColor(new Color(34,49,31,224));g.fillRoundRect(337,24,85,35,15,15);
            centered(g,days+" 天",379,48,17,IVORY);
            centered(g,detail,224,258,17,new Color(220,221,190));
            g.setColor(active?new Color(237,202,116):new Color(204,169,91));
            g.fillRoundRect(130,278,188,41,18,18);
            centered(g,saved?"继续挑战":"开始挑战",224,305,18,new Color(53,47,29));
            g.dispose();
        }
    }
}
