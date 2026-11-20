package pvz.model;

import java.util.*;

/** 原版解谜砸罐子第一关。罐子内容只在开局随机分配一次，不能每次点击再抽签。 */
public final class VaseChallenge implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public enum Enemy { NORMAL, BUCKET, JACK }
    public record Vase(int row,int col,PlantType plant,Enemy enemy,boolean green) implements java.io.Serializable { }
    public static final class Packet implements java.io.Serializable {
        private static final long serialVersionUID=1L;
        private final PlantType type;private final int row,col;private double age;private int drops;
        Packet(PlantType type,int row,int col){this.type=type;this.row=row;this.col=col;}
        public PlantType type(){return type;}public int row(){return row;}public int col(){return col;}public double age(){return age;}
        public double x(){return (col+.5)*GameConfig.CELL_WIDTH;}
        public double y(){return PlantPlacement.projectRowY(false,row,42)-Math.sin(Math.min(1,age/.65)*Math.PI)*24;}
    }
    public static final class Shatter implements java.io.Serializable {
        private static final long serialVersionUID=1L;
        private final Vase vase;private double age;
        Shatter(Vase vase){this.vase=vase;}public Vase vase(){return vase;}public double age(){return age;}
    }
    public static final double PACKET_SECONDS=15,DROP_SECONDS=.65,HAMMER_SECONDS=8.0/40;
    public static final int VASE_LEFT=12,VASE_WIDTH=65,VASE_HEIGHT=85;
    private final ArrayList<Vase> vases=new ArrayList<>();
    private final ArrayList<Packet> packets=new ArrayList<>();
    private final ArrayList<Shatter> shards=new ArrayList<>();
    private final ArrayList<Vase> chain=new ArrayList<>();
    private Packet selected;
    private Vase malleting;
    private boolean claimed;
    public boolean claimed(){return claimed;}
    public boolean claim(GameModel game){if(game.getState()!=GameState.WON || claimed){return false;}claimed=true;return true;}
    private double hammerAge=10;private int hammerRow,hammerCol;
    public VaseChallenge(long seed){
        Random random=new Random(seed);ArrayList<Integer> cells=new ArrayList<>();
        for(int row=0;row<5;row++){for(int col=4;col<9;col++){cells.add(row*9+col);}}
        Collections.shuffle(cells,random);int index=0;
        Set<Integer> greens=new HashSet<>();while(greens.size()<2){greens.add(random.nextInt(15));}
        for(PlantType type:List.of(PlantType.PEASHOOTER,PlantType.SNOW_PEA,PlantType.SQUASH)){
            for(int i=0;i<5;i++){int cell=cells.get(index++);vases.add(new Vase(cell/9,cell%9,type,null,greens.contains(index-1)));}
        }
        for(int i=0;i<10;i++){int cell=cells.get(index++);vases.add(new Vase(cell/9,cell%9,null,i<6?Enemy.NORMAL:i<9?Enemy.BUCKET:Enemy.JACK,false));}
    }
    public List<Vase> vases(){return Collections.unmodifiableList(vases);}
    public List<Packet> packets(){return Collections.unmodifiableList(packets);}
    public List<Shatter> shards(){return Collections.unmodifiableList(shards);}
    public Packet selected(){return selected;}
    public Vase at(int row,int col){for(Vase vase:vases){if(vase.row()==row && vase.col()==col){return vase;}}return null;}
    public Vase hit(double x,double y){
        for(int row=4;row>=0;row--){for(Vase v:vases){if(v.row()!=row){continue;}double left=v.col()*GameConfig.CELL_WIDTH+VASE_LEFT,top=PlantPlacement.projectRowY(false,row,-15);
            if(x>=left && x<left+VASE_WIDTH && y>=top && y<top+VASE_HEIGHT){return v;}}}return null;
    }
    public boolean finished(){return vases.isEmpty() && chain.isEmpty();}
    public double hammerAge(){return hammerAge;}public int hammerRow(){return hammerRow;}public int hammerCol(){return hammerCol;}
    public void cancel(){if(selected!=null && selected.drops++==0){selected.age=Math.min(selected.age,DROP_SECONDS+12);}selected=null;}
    void consume(){packets.remove(selected);selected=null;}
    public boolean pick(double x,double y){
        for(int i=packets.size()-1;i>=0;i--){Packet p=packets.get(i);if(Math.abs(x-p.x())<24 && Math.abs(y-p.y())<33){if(selected!=p){cancel();selected=p;}return true;}}
        return false;
    }
    public boolean open(GameModel game,int row,int col){
        if(game.getState()!=GameState.RUNNING || selected!=null || malleting!=null){return false;}
        Vase vase=at(row,col);if(vase==null){return false;}
        malleting=vase;hammerAge=0;hammerRow=row;hammerCol=col;game.recordEvent(GameEvent.VASE_SWING);return true;
    }
    private void reveal(GameModel game,Vase vase){
        if(!vases.remove(vase)){return;}shards.add(new Shatter(vase));game.recordEvent(GameEvent.VASE_BREAK);
        if(vase.plant()!=null){packets.add(new Packet(vase.plant(),vase.row(),vase.col()));return;}
        double x=(vase.col()+.5)*GameConfig.CELL_WIDTH;
        game.addZombie(switch(vase.enemy()){
            case NORMAL->new NormalZombie(vase.row(),x);case BUCKET->new BucketheadZombie(vase.row(),x);case JACK->new JackInTheBoxZombie(vase.row(),x);
        });
    }
    /** 小丑炸开的罐子下一帧统一释放，避免遍历僵尸集合时向其中添加新僵尸。 */
    void blastNear(JackInTheBoxZombie jack){
        int col=(int)(jack.getX()/GameConfig.CELL_WIDTH);
        for(Vase vase:vases){if(Math.abs(vase.row()-jack.getRow())<=1 && Math.abs(vase.col()-col)<=1 && !chain.contains(vase)){chain.add(vase);}}
    }
    void update(double seconds,GameModel game){
        hammerAge+=seconds;
        if(malleting!=null && hammerAge>=HAMMER_SECONDS){reveal(game,malleting);malleting=null;}
        for(Shatter shatter:shards){shatter.age+=seconds;}shards.removeIf(s->s.age>1);
        for(Packet packet:packets){if(packet!=selected){packet.age+=seconds;}}packets.removeIf(p->p!=selected && p.age>=DROP_SECONDS+PACKET_SECONDS);
        if(!chain.isEmpty()){for(Vase vase:List.copyOf(chain)){reveal(game,vase);}chain.clear();}
    }
}
