package pvz.ui;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import pvz.model.LevelConfig;

/** 只负责显示入口；是否允许选关仍由GameModel检查，关闭对话框不会改变当前进度。 */
final class LevelSelectDialog extends JDialog {
    private static final long serialVersionUID=1L;
    LevelSelectDialog(JFrame owner,Consumer<LevelConfig> onSelect){
        super(owner,"选择关卡",true);
        JPanel content=new JPanel(new BorderLayout(12,18));
        content.setBackground(new Color(235,232,207));
        content.setBorder(BorderFactory.createEmptyBorder(22,22,18,22));
        JLabel title=new JLabel("冒险已通关 · 选择想重玩的关卡",SwingConstants.CENTER);
        title.setFont(new Font("Microsoft YaHei",Font.BOLD,22));title.setForeground(new Color(46,78,39));
        content.add(title,BorderLayout.NORTH);
        JPanel levels=new JPanel(new GridLayout(0,5,10,12));levels.setOpaque(false);
        String[] plants={"豌豆射手","加入向日葵","加入樱桃炸弹","加入土豆地雷","加入坚果","加入寒冰射手","加入大嘴花","加入双发射手","加入阳光菇 · 夜间","加入小喷菇 · 夜间","加入大喷菇 · 夜间","墓碑吞噬者 · 夜间","加入寒冰菇 · 夜间","加入毁灭菇 · 夜间"};
        String[] enemies={"普通僵尸 · 无小推车","旗帜僵尸","加入路障僵尸","加入撑杆跳僵尸","加入铁桶僵尸","加入铁门僵尸","加入橄榄球僵尸","加入读报僵尸","普通、路障、旗帜","加入撑杆跳僵尸","加入铁桶、铁门","加入橄榄球僵尸","加入读报僵尸","墓碑伏兵"};
        for(LevelConfig level:LevelConfig.values()){
            JPanel card=new JPanel(new BorderLayout(4,10));card.setBackground(new Color(215,218,184));
            card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(132,150,102),2),BorderFactory.createEmptyBorder(9,7,12,7)));
            JButton button=new GameButton("关卡 "+level.getName());button.setFont(new Font("Microsoft YaHei",Font.BOLD,19));button.setPreferredSize(new Dimension(150,55));
            button.putClientProperty("level",level);
            button.addActionListener(event->{dispose();onSelect.accept(level);});card.add(button,BorderLayout.NORTH);
            JPanel descriptions=new JPanel(new GridLayout(3,1,0,7));descriptions.setOpaque(false);
            for(String text:new String[]{level.getRowCount()+"行草坪 · "+(level.getHugeWaveCount()==0?"入门":level.getHugeWaveCount()+"大波"),plants[level.ordinal()],enemies[level.ordinal()]}){
                JLabel label=new JLabel(text,SwingConstants.CENTER);label.setFont(new Font("Microsoft YaHei",Font.PLAIN,12));label.setForeground(new Color(43,64,36));descriptions.add(label);
            }card.add(descriptions,BorderLayout.CENTER);levels.add(card);
        }
        content.add(levels,BorderLayout.CENTER);
        JButton cancel=new GameButton("返回主界面");cancel.setFont(new Font("Microsoft YaHei",Font.PLAIN,16));cancel.addActionListener(event->dispose());
        JPanel bottom=new JPanel(new FlowLayout(FlowLayout.CENTER,0,0));bottom.setOpaque(false);bottom.add(cancel);content.add(bottom,BorderLayout.SOUTH);
        setContentPane(content);setDefaultCloseOperation(DISPOSE_ON_CLOSE);setSize(Math.min(830,owner.getWidth()-24),Math.min(620,owner.getHeight()-24));
        setResizable(false);setLocationRelativeTo(owner);
    }
}
