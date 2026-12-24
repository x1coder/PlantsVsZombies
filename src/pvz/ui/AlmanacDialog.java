package pvz.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import pvz.model.FumePlant;

/** 介绍集中在独立图鉴中，战斗画面只保留种植、阳光、波次等必要信息。 */
public final class AlmanacDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private record Entry(String name, GameAssets.Key picture, boolean zombie, String details) { }

    AlmanacDialog(JFrame owner, GameAssets assets, int initialTab) {
        super(owner, "植物与僵尸图鉴", true);
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Microsoft YaHei", Font.BOLD, 15));
        // 模仿者同样进入统一图鉴；普通卡与模仿卡的冷却彼此独立。
        tabs.addTab("植物", page(assets, new Entry[]{
            new Entry("胆小菇",GameAssets.Key.SCAREDY_SHROOM,false,"仅生存模式可选\n花费25阳光 · 冷却7.5秒 · 生命300\n\n每颗孢子20伤害，射程覆盖前方本行。相邻三排120原像素范围出现敌人时缩入菌盖，安全后站起再射击。白天睡眠，需咖啡豆唤醒；孢子不会被火炬点燃。"),
            new Entry("路灯花",GameAssets.Key.PLANTERN,false,"仅生存模式可选\n花费25阳光 · 冷却30秒 · 生命300\n\n照亮周围区域，驱散浓雾，本身不会攻击或产阳光。现有草坪、泳池和屋顶生存地图没有浓雾，仍保留原发光与摇摆。"),
            new Entry("裂荚射手",GameAssets.Key.SPLIT_PEA,false,"仅生存模式可选\n花费125阳光 · 冷却7.5秒 · 生命300\n\n前头单发、后头双发，每颗20伤害，每轮约1.5秒。两头分别检查本行前后目标，可同时开火；后弹会命中身后最先接触的敌人，也可经过后方火炬点燃。屋顶直射会被上坡屋面挡住。"),
            new Entry("缠绕海草",GameAssets.Key.TANGLE_KELP,false,"生存模式直接可选\n阳光25 · 冷却30秒 · 生命300\n\n直接种在空水格，不能放在陆地或莲叶上，也不能套南瓜。\n抓住附近一只已入水的僵尸，半秒后往水下拖，一秒后双方消失。\n可抓水下的潜水僵尸；不抓飞行目标、车辆、友军或已被其他海草锁定的目标。\n抓取保留原版前后两层藤蔓和水花，不生成普通倒地尸体。"),
            new Entry("海蘑菇",GameAssets.Key.SEA_SHROOM,false,"生存模式直接可选\n阳光0 · 冷却30秒 · 生命300\n\n直接种在空水格，不需要莲叶，不能放在莲叶上或套南瓜。\n约三格射程内有目标时，每约1.5秒喷出20伤害孢子。\n孢子不会被火炬点燃；不能打水下潜水僵尸或飞行目标。\n白天睡觉，咖啡豆可以直接放在它身上唤醒；夜间醒着。\n初代没有随时间自行枯萎的限制。"),
            new Entry("魅惑菇",GameAssets.Key.HYPNO,false,"生存模式直接可选\n阳光75 · 冷却30秒 · 生命300\n\n醒着时被咬一口即消耗，使食用它的僵尸永久倒戈。\n倒戈后向右走，与敌方僵尸互相攻击，保留当前生命和护甲。\n植物、小推车不会攻击友军；友军不计入剩余敌人数。\n白天睡眠，需咖啡豆唤醒；睡着时被吃不会魅惑。\n巨人砸击、车辆碾压及蹦极偷走不会触发。"),
            new Entry("三叶草",GameAssets.Key.BLOVER,false,"生存模式直接可选\n阳光100 · 冷却7.5秒 · 生命300\n\n种下约0.5秒后吹风，把全场仍有气球的敌方气球僵尸吹离。\n吹走而非扎破，因此水上的气球也直接飞走。\n完成动作后自行消失，不伤害普通地面僵尸。\n原版同时吹散迷雾；当前生存地图为白天草坪和泳池。"),
            new Entry("大蒜",GameAssets.Key.GARLIC,false,"阳光50 · 冷却7.5秒 · 生命400\n\n僵尸咬一口后会转向相邻同类路线。陆地和水路之间不会互相改道。巨人砸击和车辆碾压仍能摧毁大蒜。"),
            new Entry("地刺",GameAssets.Key.SPIKEWEED,false,"阳光100 · 冷却7.5秒\n\n只能种在陆地草坪，僵尸不能啃食。每秒扎伤走过的地面僵尸，造成20伤害。扎破冰车或投石车的轮胎后自身消失。"),
            new Entry("双子向日葵",GameAssets.Key.TWIN_SUNFLOWER,false,"阳光150 · 冷却50秒 · 紫卡\n\n要种在向日葵上。沿用本游戏向日葵的生产间隔，每次产生两份可分别拾取的25阳光。首次约6秒，此后每10秒产出一次。"),
            new Entry("地刺王",GameAssets.Key.SPIKEROCK,false,"阳光125 · 冷却7.5秒 · 生命900 · 紫卡\n\n种在地刺上升级，每秒扎两次，每次40伤害。不会被普通僵尸啃食，可承受合计十八次巨人砸击或车辆扎胎。每六次重击更换一档受损外观。只可种在陆地草坪。"),
            new Entry("仙人掌",GameAssets.Key.CACTUS,false,"阳光125 · 冷却7.5秒 · 生命300\n\n每1.5秒发射一根40伤害的穿透尖刺，沿途每只僵尸只受伤一次，护甲照常承伤。同路气球出现时伸高，尖刺可连续扎破多个气球；没有气球时缩回。水路需要先放莲叶。"),
            new Entry("三线射手",GameAssets.Key.THREEPEATER,false,"阳光325 · 冷却7.5秒 · 生命300\n\n自身或相邻行前方有目标时，同时向三行发射20伤害的豌豆。侧弹逐渐偏转到相邻路线。最上、最下排只覆盖两行。豌豆经过树桩可以点燃。"),
            new Entry("杨桃",GameAssets.Key.STARFRUIT,false,"阳光125 · 冷却7.5秒 · 生命300\n\n向左、正上、正下、右上30度、右下30度射出五颗星星，每颗20伤害。射线内有目标才攻击，没有正右方射线。向左的星星可绕过正面铁门或报纸。星星不能被火炬点燃，也不能扎破气球。"),
            new Entry("卷心菜投手",GameAssets.Key.CABBAGE,false,"阳光100 · 冷却7.5秒\n\n每约3秒抛出一颗卷心菜，对单只僵尸造成40伤害。僵王博士低头时也能命中。"),
            new Entry("花盆",GameAssets.Key.ROOF_POT,false,"阳光25 · 冷却7.5秒 · 生命300\n\n屋顶种植的底座。在生存模式也能种在空陆地格，并托住一株植物。铲除上层植物后花盆仍在。"),
            new Entry("磁力菇",GameAssets.Key.ROOF_MAGNET,false,"阳光100 · 冷却7.5秒\n\n白天需要咖啡豆唤醒。能吸走附近铁桶、橄榄球头盔、梯子或小丑的盒子，吸附后需要恢复。"),
            new Entry("高坚果",GameAssets.Key.TALL_NUT,false,"生存模式直接可选\n花费：125阳光 · 冷却：30秒 · 生命：8000\n\n耐久是坚果的两倍，生命降低至约2/3和1/3时出现裂纹。\n阻挡撑杆和海豚骑士跳跃，也可以套南瓜。\n不能挡住地下矿工或空中气球；扶梯仍能架在高坚果上，巨人仍能一击砸毁。\n水中先放莲叶，模仿者可复制。"),
            new Entry("叶子保护伞",GameAssets.Key.UMBRELLA,false,"生存模式直接可选\n花费：100阳光 · 冷却：7.5秒 · 生命：300\n\n保护自身与周围八格的3×3区域，撑开叶片挡走篮球、弹回正在降落的蹦极。\n不能阻止普通啃食。多颗篮球可连续挡下，不消耗植物。蹦极已经落地后再种伞来不及。水中需先种莲叶。"),
            new Entry("窝瓜",GameAssets.Key.SQUASH,false,"生存模式直接可选\n花费：50阳光 · 冷却：30秒 · 生命：300\n\n发现同行近处僵尸后观察、蓄力，再跳起压击。\n落点范围内每只僵尸受到2700伤害，然后自身消失。可压中多只，巨人可能存活；不攻击地下、气球或蹦极。\n落下前可以压空；不会造成樱桃爆炸式烧焦。水中需先种莲叶，变身茄子也可以复制它。"),
            new Entry("变身茄子（白色模仿者）",GameAssets.Key.IMITATER,false,"生存模式可选 · 一代规则\n\n选卡时先指定一种普通植物，占用一个卡槽。可同时携带该植物的原卡，二者冷却独立。\n阳光与卡片冷却等同复制目标。\n种下后约3.2秒变身，期间300生命，可被啃食、碾压或铲除。变身后获得目标的完整生命和能力，外观为灰白色。\n不能复制紫卡升级植物或自己。莲叶、南瓜头、咖啡豆仍遵守各自的放置规则。"),
            new Entry("猫尾草",GameAssets.Key.CATTAIL,false,"生存紫卡 · 只能升级水中的空莲叶\n花费：225阳光 · 冷却：50秒 · 生命：300\n\n每轮发射两根20伤害的追踪尾刺，能攻击不同行和后方的目标。\n优先扎破气球；没有气球时选择距离自己最近的目标。\n不能攻击仍在地下的矿工。升级会消耗莲叶，铲除后需重新放莲叶。"),
            new Entry("大喷菇",GameAssets.Key.FUME_SHROOM,false,"夜间2-2领取，2-3起可用；生存直接可选\n花费：75阳光 · 冷却：7.5秒 · 生命：300\n\n每约1.5秒向前喷一次紫雾，同行前方约四格内每只僵尸受到"+FumePlant.DAMAGE_PER_PULSE+"伤害。\n烟雾绕过铁门和报纸，铁桶等头部护甲仍生效。\n白天睡眠，咖啡豆可以唤醒。"),
            new Entry("忧郁菇",GameAssets.Key.GLOOM_SHROOM,false,"生存紫卡 · 只能种在大喷菇上\n花费：150阳光 · 冷却：50秒 · 生命：300\n\n覆盖自身和周围八格，每轮喷四次，每段"+FumePlant.DAMAGE_PER_PULSE+"伤害，四段全中共"+(FumePlant.DAMAGE_PER_PULSE*FumePlant.GLOOM_PULSES)+"。\n烟雾绕过手持盾牌；白天睡眠。升级时保留底座的唤醒状态。"),
            new Entry("墓碑吞噬者",GameAssets.Key.GRAVE_BUSTER,false,"夜间2-3领取，2-4起可用\n花费：75阳光 · 冷却：7.5秒\n\n只能种在墓碑上。落下后啃食约4秒，然后与墓碑一起消失。\n末波伏兵从仍在场上的墓碑破土。"),
            new Entry("毁灭菇",GameAssets.Key.DOOM_SHROOM,false,"夜间2-5领取，2-6起可用\n花费：125阳光 · 冷却：50秒\n\n醒着时蓄力1秒，烧焦大范围内的普通僵尸，对巨型僵尸造成2700伤害。\n清除爆心格的植物和底座，留下180秒不能种植的弹坑。白天需要咖啡豆唤醒。"),
            new Entry("火爆辣椒",GameAssets.Key.JALAPENO,false,"生存模式直接可选\n花费：125阳光 · 冷却：50秒 · 生命：300\n\n种下约1秒后烧过整行，普通僵尸烧成灰，高血量僵尸受到2700伤害。\n火焰融化该行冰道、烧掉梯子，并解除同一行受击僵尸的冰冻和减速。\n泳池水路需要莲叶。"),
            new Entry("寒冰菇",GameAssets.Key.ICE_SHROOM,false,"夜间2-4领取，2-5起可用\n花费：75阳光 · 冷却：50秒\n\n醒着时蓄力1秒，冰冻全场符合条件的僵尸并造成20伤害，随后消失。解冻后仍会减速。\n白天需要咖啡豆唤醒。冰车和带车雪橇免疫。"),
            new Entry("南瓜头",GameAssets.Key.PUMPKIN,false,"生存模式可选\n花费：125阳光 · 冷却：30秒 · 生命：4000\n\n可种在空格，或套在植物外侧，优先挡住啃食。外壳有两档破损；受伤后可用同种卡牌换壳，正常消耗阳光与冷却。\n用铲子点击外壳边缘可单独铲壳。玉米加农炮不能套壳。"),
            new Entry("莲叶",GameAssets.Key.LILY_PAD,false,"生存泳池使用\n花费：25阳光 · 冷却：7.5秒 · 生命：300\n\n只能种在空水格，普通植物可以种在它上面。僵尸先啃上层，空莲叶也会被吃。铲掉上层植物后，莲叶可以继续用。"),
            new Entry("咖啡豆",GameAssets.Key.COFFEE_BEAN,false,"生存直接可选\n花费：75阳光 · 冷却：7.5秒\n\n种在睡着的蘑菇上，约2秒后消耗并唤醒这株蘑菇。\n不占额外草坪格。夜间或蘑菇已醒时不能重复使用。"),
            new Entry("小喷菇",GameAssets.Key.PUFF_SHROOM,false,"夜间2-1胜利获得，2-2起可用；生存无需冒险解锁\n花费：0阳光\n冷却：7.5秒\n生命：300\n\n约三格射程内有目标才攻击。\n每约1.5秒喷出20伤害孢子，带原吐射和puff声音。\n原生待机、喷射、睡眠动作；白天睡觉不能攻击。\n孢子到射程尽头消失，不能被火炬点燃。\n这是初代小喷菇，不会因时间到期自行枯萎。"),
            new Entry("阳光菇",GameAssets.Key.SUN_SHROOM,false,"白天第八关胜利后获得，夜间2-1起可用\n花费：25阳光\n冷却：7.5秒\n生命：300\n\n夜间醒着，先产生15点的小阳光。\n约120秒后通过原生骨骼动作长大，播放成长声。\n长大后每次产生25点阳光，生产间隔约24秒。\n首份约6秒，白天睡眠，不生产也不成长。\n夜间没有天空阳光，记得提前建立资源来源。\n夜间按当前关卡提供卡片，最多携带十张，默认可用它替换向日葵。"),
            new Entry("金盏花",GameAssets.Key.MARIGOLD,false,"生存模式直接可选\n花费：50阳光\n冷却：30秒\n生命：300\n\n本项目自定义为阳光收集植物，不产金币。\n每0.4秒检查全场，自动收集已出现0.8秒的阳光。\n天空阳光仍为50，向日葵阳光仍为25。\n只收已有阳光，不额外产生资源，多株不会重复计钱。\n阳光飞向金盏花自身，到达时入账并播放收集音效；死亡后停止收集。"),
            new Entry("豌豆射手", GameAssets.Key.PEASHOOTER, false,
                    "花费：100阳光\n卡片冷却：4秒\n生命：120\n\n同一行前方有目标时，每1.3秒发射一颗豌豆。\n单颗伤害20，速度300像素/秒。\n用于阻止普通、路障与旗帜僵尸前进。"),
            new Entry("向日葵", GameAssets.Key.SUNFLOWER, false,
                    "花费：50阳光\n卡片冷却：4秒\n生命：100\n\n第一关胜利后获得，第二关起可用。\n首次6秒、之后每10秒产出25阳光。\n需要点击收集，不会自动入账。\n它是资源植物，不负责攻击。"),
            new Entry("樱桃炸弹", GameAssets.Key.CHERRY, false,
                    "花费：150阳光\n卡片冷却：50秒\n生命：300\n\n第二关胜利后获得，第三关起可用。\n种下约1秒后爆炸，自身消失。\n约3×3范围、相邻三行，造成2700伤害。\n可以同时炸到前后排和路障护甲，范围外不受伤。\n爆炸有原版蓄力、爆炸与附加音效，并显示烧焦死亡。\n适合僵尸密集时救场；暂停冻结引信和冷却。"),
            new Entry("土豆地雷", GameAssets.Key.POTATO, false,
                    "花费：25阳光\n卡片冷却：30秒\n生命：100\n\n第三关胜利后获得，第四关起可用。\n先埋在土里，约14秒准备后从地面冒出。\n待命时顶部红灯闪烁，僵尸靠近时闪得更快。\n只炸同一行附近地面目标，伤害2700，一次性。\n准备好之前会被吃掉，适合提前布防。\n持杆僵尸能跳过它；丢杆以后就会踩雷。\n爆炸使用独立音效，留下土豆碎块和SPUDOW。"),
            new Entry("坚果",GameAssets.Key.WALL_NUT,false,"花费：50阳光\n冷却：30秒\n生命：4000\n\n第四关获胜获得，第五关可用。\n阻挡同行僵尸，不会主动攻击。\n生命低于约2/3、1/3时切换破损外观。\n撑杆仍能跳过它：坚果不是高坚果。"),
            new Entry("寒冰射手",GameAssets.Key.SNOW_PEA,false,"花费：175阳光\n冷却：7.5秒\n生命：300\n伤害：20，约每1.5秒一颗\n\n第五关胜利获得，第六关可用。\n冰豌豆使移动、啃食速度降低50%，持续10秒。\n再次命中刷新时间，不叠加减速比例。\n路障和铁桶不能挡住减速；铁门未破时可以。\n发射有原版冰晶音效，初次受寒另有音效。"),
            new Entry("大嘴花",GameAssets.Key.CHOMPER,false,"花费：150阳光\n冷却：7.5秒\n生命：300\n\n第六关胜利后获得，第七关可用。\n近距离吞掉一只地面僵尸，无视帽子和铁门。\n闭嘴咬合需要约0.7秒；目标离开会咬空。\n吞下后咀嚼40秒，期间不能再次攻击，仍会被吃。\n原版大口吞咬音效、咀嚼和吞咽动作。\n持杆或正在跳跃的撑杆僵尸可能躲过吞咬。"),
            new Entry("双发射手",GameAssets.Key.REPEATER,false,"花费：200阳光\n冷却：7.5秒\n生命：300\n\n第七关胜利后获得，第八关可用。\n每约1.5秒发射两颗独立豌豆，相隔0.25秒。\n每颗伤害20，分别碰撞、挡弹和播放射击声。\n第一颗杀死前排时，第二颗可以继续命中后排。"),
            new Entry("火炬树桩",GameAssets.Key.TORCHWOOD,false,"生存模式可选\n花费：175阳光\n冷却：7.5秒\n生命：300\n\n不主动发射子弹，将经过的普通豌豆点燃。\n火球直击伤害40，同行近处有小范围溅射。\n同一颗火球穿过更多树桩不会继续翻倍。\n冰豌豆经过一棵树桩只融化为普通豌豆，\n再经过另一棵树桩才会变成火球。\n火球命中身体会消除减速；铁门可挡火焰溅射。"),
            new Entry("机枪豌豆",GameAssets.Key.GATLING,false,"生存模式可选 · 紫色升级卡\n升级花费：250阳光\n冷却：50秒\n生命：300\n\n必须种在现有双发射手上，占同一个格子。\n不能直接种在空地，也不能升级普通射手。\n原双发卡和阳光需要先投入，再支付250升级。\n每约1.5秒连续发射四颗独立豌豆，\n相邻发射约0.17秒，每颗伤害20。\n配合火炬树桩可把每颗豌豆变为40伤害火球。"),
            new Entry("玉米投手",GameAssets.Key.CORN,false,"生存模式可选\n花费：100阳光\n冷却：7.5秒\n生命：300\n\n每约3秒蓄力后沿抛物线投掷。\n玉米粒20伤害，每次有1/4概率投出黄油。\n黄油40伤害，定住可受影响的目标4秒，\n移动、啃食、跳跃与愤怒动作均暂停。\n再次命中刷新时间；冰车免疫黄油定身。\n投掷物可以越过铁门和报纸击中身体。"),
            new Entry("西瓜投手",GameAssets.Key.MELON,false,"生存模式可选\n花费：300阳光\n冷却：7.5秒\n生命：300\n\n每约3秒蓄力后抛出西瓜。\n主目标80伤害，邻近三行小范围26溅射。\n溅射不误伤植物，密集目标时限制总溅射伤害。\n可越过铁门；西瓜溅射也能损坏盾牌。\n没有寒冰减速，不会经过树桩后变火球。\n目标离开预判落点时可能打空。"),
            new Entry("冰西瓜",GameAssets.Key.WINTER,false,"生存紫卡 · 需要西瓜投手底座\n升级花费：200阳光\n卡片冷却：50秒\n生命：300\n\n每约3秒抛出冰瓜。\n主目标80伤害，邻近三行26溅射。\n直击与溅射均减速50%，持续10秒；反复命中刷新。\n抛投越过正面铁门/报纸，仍可使本体减速。\n冰车免疫减速；升级后不能再次叠加升级。"),
            new Entry("玉米加农炮",GameAssets.Key.COB,false,"生存紫卡 · 两格升级植物\n升级花费：500阳光\n卡片冷却：50秒\n生命：300\n\n先种同一行左右相邻的两株玉米投手，再升级。\n点击这对玉米的任意一格即可，占原来的两格。\n初始准备5秒，再装填约1.25秒。\n装填后点击炮，再点击草坪任意落点；右键取消瞄准。\n炮弹升空后垂直落下，附近三行范围"+(int)pvz.model.CobProjectile.DAMAGE+"伤害。\n发射动作结束后等30秒，再装填下一枚。\n受伤后可点击任意半格补种同种卡牌，换新后重新准备。\n铲除任意一格会移除整门炮，不退还底座或阳光。")
        }));
        tabs.addTab("僵尸", page(assets, new Entry[]{
            new Entry("告示牌红眼伽刚特尔僵尸",GameAssets.Key.RED_SIGN_GARG,true,"生存第16天起 · 本体15000生命\n\n红眼头部配原版黄色告示牌，保留巨人的砸击和受损外观。生命低于7500且仍远离房屋时投掷一次小鬼。5000血告示牌巨人仍独立存在。生命数值为本项目指定。"),
            new Entry("告示牌伽刚特尔僵尸",GameAssets.Key.SIGN_GARG,true,"生存第13天起 · 本体5000生命\n\n使用原版黄色鸭子通行告示牌代替电线杆。保留巨人的砸击、受损外观、减速和投小鬼行为；半血2500以下且距离房屋较远时投出一次小鬼。生命数值为本项目指定。"),
            new Entry("僵王博士",GameAssets.Key.ZOMBOSS,true,"生命60000 · 夜间屋顶\n\n可在解谜模式挑战，生存通关后也可进入挑战。操纵机甲召唤僵尸、跺脚、投掷房车以及放出蹦极僵尸。低头时才可伤害；寒冰菇灭火球，火爆辣椒能破坏同一路的冰球。"),
            new Entry("潜水僵尸",GameAssets.Key.SNORKEL,true,"泳池生存第21天起 · 生命270\n\n在水下游动，普通直线子弹从上方掠过。遇到植物会浮起来啃食，此时可以用豌豆命中。投手可打到水下的潜水僵尸。"),
            new Entry("跳跳僵尸",GameAssets.Key.POGO,true,"生命500\n\n借跳杆持续越过普通植物。遇到高坚果会丢掉跳杆，改用啃食。"),
            new Entry("高坚果僵尸",GameAssets.Key.TALL_NUT_ZOMBIE,true,"生存第20天起 · 只走陆地\n高坚果护甲：8000 · 身体：270\n\n高坚果与普通僵尸身体结合，护甲和高坚果植物一样厚。\n护甲约2/3、1/3耐久时换裂纹，击碎后完整外壳掉下，露出普通僵尸头。\n护甲先受伤，溢出伤害传给身体；可以被减速、黄油定身、大嘴花吞掉或小推车消灭。\n护甲很厚，适合集中火力或用大嘴花处理。"),
            new Entry("海豚骑士僵尸",GameAssets.Key.DOLPHIN,true,"泳池生存第20天起 · 仅在两条水路出现\n生命：500 · 跳跃一次\n\n抱着海豚入场，跳入泳池后快速骑行。\n遇到第一株植物便跳过，包括空莲叶；之后丢掉海豚，放慢游动并啃食。\n高坚果会把跳跃挡回，高坚果外的南瓜不会降低阻挡高度。\n可以减速、冰冻、黄油定身；骑行与跳跃时保持自己的动作和水花，不使用救生圈。"),
            new Entry("投石车僵尸",GameAssets.Key.CATAPULT,true,"生存第18天起 · 只走陆路\n生命：850 · 篮球20颗 · 每颗75伤害\n\n开到右侧后停车，向同行最靠左的植物投篮球，绕过前排防线。\n优先打上层植物，不是先打南瓜；保护伞能拦截。弹药用尽或没有目标后继续碾压前进，不留下冰道。可以被冰冻、减速和黄油控制，大嘴花不能吞掉车辆。"),
            new Entry("蹦极僵尸",GameAssets.Key.BUNGEE,true,"生存第19天起\n生命：450\n\n先出现红色落点，从绳子上下降，停留后抓住并吊走一株植物。\n保护伞在其落地前可弹走它；下降到低处可受到攻击。吊走途中将它消灭，植物回到原格。\n优先偷普通植物，其次南瓜和莲叶；不能偷玉米加农炮、正在吃墓碑的吞噬者或已经跃起的窝瓜。"),
            new Entry("扶梯僵尸",GameAssets.Key.LADDER_ZOMBIE,true,"生存第17天起 · 只走陆路\n本体500生命，梯子500耐久\n\n拿梯时较快，梯子挡住正面豌豆和寒冰减速。\n喷雾和抛投可以越过梯子攻击本体。\n遇到坚果或南瓜头会架梯，后来的地面僵尸也能沿梯翻越。\n梯子被打碎或用掉后减速；已有梯子会随阵地保留到下一天。\n樱桃、玉米炮可以炸掉已架梯子，铲除或移走植物也会移除梯子。\n普通啃咬当前每口30点，寒冷减慢啃咬节奏。"),
            new Entry("气球僵尸",GameAssets.Key.BALLOON,true,"生存第15天起\n本体：270生命 · 气球被一根尾刺扎破\n\n飞过植物和普通直射子弹；猫尾草优先瞄准气球。\n气球破裂后落地，变成会行走、啃食的僵尸。\n在水面失去气球会沉没；爆炸和小推车仍可消灭它。"),
            new Entry("矿工僵尸",GameAssets.Key.DIGGER,true,"生存第16天起 · 只走陆路\n本体：270生命 · 矿工帽：100护甲\n\n从地下绕到草坪左侧，出土后短暂眩晕，再转身向右啃后排。\n地下躲过普通射击和地表爆炸，已准备好的土豆地雷可以炸到。\n出土后能被正常攻击，帽子分三档破损，受重伤会断左臂。"),
            new Entry("雪橇车僵尸",GameAssets.Key.BOBSLED,true,"生存第13天起，仅在现存冰道上出场\n四名成员各270生命，雪橇300耐久\n乘车速度：60像素/秒\n下车：普通步速与啃食\n\n无冰道时先安排冰车铺路，车队不自己造冰。\n四人推车，约5秒后跳入雪橇滑行。\n冰道末端或雪橇耐久耗尽时车体损坏。\n成员下车后独立步行、啃食，可断臂、减速、黄油或吞噬。\n坐车时雪橇保护全队；爆炸和小推车可清除整队。\n暂停与存档保留车体、成员及同队关系。"),
            new Entry("坚果墙僵尸",GameAssets.Key.NUT_ZOMBIE,true,"生存第12天起\n坚果护甲：4000（与坚果植物一样）\n身体生命：270\n速度：13像素/秒\n啃食：24伤害/秒\n\n植物僵尸式坚果头，继承普通僵尸的行走和啃食。\n护甲低于约2/3、1/3时出现两档裂纹。\n坚果破碎脱落后露出普通僵尸头。\n护甲先承受伤害，溢出伤害传给身体。\n护甲不挡寒冰减速；身体受伤后会断左臂。\n爆炸、大嘴花、小推车照常有效。"),
            new Entry("舞王僵尸",GameAssets.Key.DANCER,true,"生存第6天加入\n本体生命：500\n\n滑步入场，停步打响指，召唤上下左右四名伴舞。\n舞王和伴舞跟随同一走舞节拍；遇植物停步啃食。\n伴舞被消灭后舞王会再次召唤空缺位置，不无限叠人。\n位于边缘行时只召唤合法行。\n舞王死后伴舞继续行动，不再补召。\n可减速、黄油定身，能被大嘴花吞掉。"),
            new Entry("伴舞僵尸",GameAssets.Key.BACKUP,true,"由舞王召唤，不单独随机出场\n本体生命：270\n啃食：24/秒\n\n从土中钻出约1.5秒，再跟随舞王跳舞、行走。\n舞王或同队伴舞被植物挡住时队伍停步，\n接触植物者继续啃食。\n舞王死亡后独立行动；不能自行召唤其他僵尸。"),
            new Entry("普通僵尸", GameAssets.Key.ZOMBIE_WALK, true,
                    "生命：100\n平均速度：13像素/秒\n啃食：每秒"+pvz.model.NormalZombie.BITE_DAMAGE+"伤害，接触时立即啃一次\n\n5颗普通豌豆可以消灭。\n本体生命降到50或以下，切换完整断左臂状态。"),
            new Entry("路障僵尸", GameAssets.Key.CONE_WALK, true,
                    "护甲：140（帽子）\n本体生命：100\n平均速度、啃食与普通僵尸相同\n\n护甲外观：完整 → 折弯受损 → 重度破损。\n使用原版三张路障图，损坏时只切换状态。\n护甲耗尽后，最后的破损帽整体飞起落下。\n伤害先扣帽子，溢出部分才伤及本体。\n12颗普通豌豆可以消灭完整状态的路障僵尸。"),
            new Entry("旗帜僵尸", GameAssets.Key.FLAG_WALK, true,
                    "生命：120\n平均速度：13像素/秒\n啃食：每秒"+pvz.model.NormalZombie.BITE_DAMAGE+"伤害\n\n每次大波都作为第一只出现。\n先行2秒后其他僵尸跟进。\n6颗普通豌豆可以消灭，不提供全场增益。"),
            new Entry("撑杆跳僵尸", GameAssets.Key.POLE_RUN, true,
                    "生命：500\n持杆平均速度：26像素/秒\n丢杆平均速度：13像素/秒\n啃食：每秒"+pvz.model.NormalZombie.BITE_DAMAGE+"伤害\n\n第四关开始出现。\n跑到第一株植物前起跳，越过它并丢掉杆。\n之后只能慢走和啃食，不能再跳一次。\n起跳时有撑杆音效；空中越过豌豆和地雷。\n用前排便宜植物消耗它的杆，再用后排防守。\n樱桃炸弹的范围爆炸仍可炸到它。"),
            new Entry("铁桶僵尸",GameAssets.Key.BUCKET1,true,"铁桶护甲：1100\n本体生命：270\n\n第五关出现。先扣铁桶，溢出伤害扣本体。\n受伤350、700后铁桶变形，1100后脱落。\n失去桶后按普通僵尸方式前进、啃食。\n樱桃炸弹和准备好的地雷可消灭它。\n项目原有普通僵尸为100生命的简化难度，\n本类型保留原版1100+270数值。"),
            new Entry("铁门僵尸",GameAssets.Key.DOOR1,true,"铁门耐久：1100\n本体生命：270\n\n白天第六关、夜间2-3出现，握铁门挡住正面豌豆。\n铁门有完整、受损、重度受损三种外观。\n门没被打破时，冰豌豆不会使本体减速。\n破门后按普通僵尸行动，仍可被减速。\n门被打破时若有溢出伤害打中身体，也可减速。\n樱桃和地雷可以一次性消灭它。"),
            new Entry("橄榄球僵尸",GameAssets.Key.FOOTBALL_HELMET,true,"头盔：1400耐久\n身体：270生命\n平均速度：32像素/秒\n\n第七关出现，快速跑步接近植物。\n头盔有完整、受损和重度受损三种外观。\n破盔后仍穿运动服、保持快速前进。\n可以被寒冰减速，也能被大嘴花直接吞掉。\n步行、啃食、断臂、掉盔和死亡使用原版骨骼。"),
            new Entry("读报僵尸",GameAssets.Key.PAPER_ICON,true,"报纸：150耐久\n身体：270生命\n正常速度13，愤怒速度42像素/秒\n\n第八关出现，读报时缓慢前进。\n报纸被打烂后停下惊讶，再愤怒快跑。\n有独立报纸命中、撕裂和愤怒声音。\n报纸是盾牌，没破时挡住正面冰弹的寒冷。\n失去报纸后能减速，大嘴花可以直接吞掉它。"),
            new Entry("黑橄榄球僵尸",GameAssets.Key.BLACK_HELMET,true,"生存第11天起\n头盔5600耐久 + 本体1080生命\n总耐久6680，普通橄榄球总耐久的4倍\n\n保持快速跑步、啃食、三档头盔与断臂动作。\n黑色头盔与球衣，断臂后仍有完整身体。\n可被寒冰减速、黄油定身或大嘴花吞噬。\n一颗樱桃或地雷不能秒杀满血状态。"),
            new Entry("红眼读报僵尸",GameAssets.Key.RED_PAPER,true,"生存第10天起 · 强化变种\n报纸：450，普通读报的3倍\n本体：2700，普通读报的10倍\n\n红色眼睛，更大、更厚的报纸。\n报纸仍有三档损坏外观，撕破后惊讶并愤怒快跑。\n正面冰弹被报纸挡住；抛投冰瓜能越过报纸减速本体。\n可被黄油定身，也会断臂。\n此变种数值由本项目指定，非原版PC普通读报。"),
            new Entry("伽刚特尔僵尸",GameAssets.Key.GARG,true,"生存第9天起\n本体：3000生命\n\n挥起电线杆砸扁前面的植物，不使用普通啃食。\n坚果也挡不住一次完整砸击，可趁抬杆时更换目标。\n生命低于一半、仍远离房屋时，投出背后小鬼一次。\n受伤有破损外观，投出后背上不再有小鬼。\n能被寒冰减速与黄油定身；大嘴花只能咬伤40。\n满血能承受一次2700爆炸，第二次会被消灭。"),
            new Entry("红眼伽刚特尔僵尸",GameAssets.Key.RED_GARG,true,"生存第14天起，每天至少出现一只\n本体：12000生命 · 普通巨人的四倍\n\n保留巨人的砸击动作。半血且仍远离房屋时，投掷一次背后的小鬼。\n受重伤时会换成破损的红眼头部。可以被寒冰菇冻结。"),
            new Entry("小丑僵尸",GameAssets.Key.JACK,true,"生存第7天起 · 玩偶匣僵尸\n本体：500生命\n平均速度：32像素/秒\n\n边摇盒子边行走，全场共用一条摇盒旋律。\n经过随机时长后停下开盒，少数会提前开盒。\n有弹簧、惊吓声，随后紫烟爆炸并炸掉邻近植物。\n爆炸前击败或吞掉它，就能阻止爆炸。\n没有爆炸时仍可正常啃食，寒冰/黄油可控制它。"),
            new Entry("小鬼僵尸",GameAssets.Key.IMP,true,"由伽刚特尔投出，不占固定波次名额\n本体：270生命\n\n被抛向后排，空中越过植物和地面豌豆。\n落地缓冲后独立行走、啃食，能被大嘴花吞掉。\n继承巨人投掷时的寒冷状态，也可被黄油定住。\n巨人只投出一只，消灭巨人不会连带消灭小鬼。"),
            new Entry("冰车僵尸",GameAssets.Key.ZAMBONI,true,"生存第8天起\n生命：1350\n驶入后速度逐渐降低\n\n驾驶冰车直接碾过植物，不会停下啃食。\n车后留下冰道，冰道上暂时不能种植物。\n最后一次铺冰后约30秒融化，暂停不计时。\n免疫寒冰减速和黄油定身，也不会被大嘴花吞掉。\n大嘴花只能咬伤40，樱桃和地雷可摧毁车辆。\n受损车身两档变化，死亡使用车辆冒烟碎裂。")
        }));
        JTextArea help = text("""
            植物大战僵尸　当前版本说明

            冒险模式

            共14关：白天1-1至1-8，夜间2-1至2-6。
            首次依次推进，最后领取奖杯后开放自由选关。
            第一关仅中间一行且无小推车；第二关三行，之后五行。
            第二关起可在开场调整卡片，最多携带10张。
            退格键移除末张，选满后按回车开始。
            获胜后点击草坪上的奖励，观看介绍再继续下一关。

            生存模式

            草坪70天、泳池100天、屋顶40天，三张地图独立存档。
            当前48种植物都能选，不需要冒险解锁，每天带10张。
            每天结束保留阵地，提示“更多的僵尸要来了”，再选卡。
            天数越高，僵尸、强敌和大波次数越多，每天最多15次大波。
            草坪、泳池从第25天起持续成群出怪。
            生存进行中按 R 或点击“重新开始”会先请求确认。
            确认后该地图回到第 1 天，按 Esc 可取消。
            要保留当前进度，请使用继续入口。

            地图与选卡

            草坪5行9列；泳池6行9列，中间两行是水路。
            普通植物入水先种莲叶；屋顶普通植物需要花盆。
            海蘑菇、缠绕海草直接种空水格，不能放在莲叶上。
            蘑菇白天睡觉，需要咖啡豆；夜间可以直接工作。
            紫卡可单独带，但种植仍必须满足前置条件：
            机枪→双发，双子→向日葵，忧郁→大喷，
            冰西瓜→西瓜，地刺王→地刺，猫尾草→水中空莲叶。
            玉米加农炮需要同行相邻的两株玉米投手。
            变身茄子先选复制目标，白色变身，冷却与原卡独立。

            操作与资源

            点击卡片，再点合法位置种一株；成功后需重新拿卡。
            右键取消；点击铲子后点植物铲除。
            受伤植物可用同种卡补种，仍消耗阳光并受冷却限制。
            装填好的加农炮：先点炮身，再点战场落点确认发射。
            普通防守初始300阳光，天空每份50，向日葵每份25。
            阳光菇幼年15，长大后25；阳光约8秒后消失。
            金盏花吸取已有阳光，不产金币。胜利自动收集掉落阳光。
            空格/Esc暂停，M声音，F在冒险及生存切换1/2/3倍速。
            F1/F11/Alt+Enter切换全屏，窗口还原时保留原位置。
            %s
            按 S 拿起铲子。底栏会提示卡片冷却、阳光差额和种植限制。
            暂停、选卡、开场巡视不推进正常战斗与冷却。
            僵尸进入房屋才失败；每条路的小推车只用一次。

            解谜小游戏

            保龄球：取传送带坚果，在红线左侧投出，清完来敌获胜。
            排山倒海：屋顶传送带，一张卡在合法位置形成一列植物。
            僵王博士：夜间屋顶，单格种植，低头时集中攻击。
            寒冰菇可影响僵王、消火球；辣椒可消同路冰球。
            砸罐子：25罐、2绿罐；砸完并消灭释放的僵尸获胜。
            砸罐子2.0：30罐、4绿罐，植物和敌人种类更多。
            砸罐子3.0：35罐、4绿罐，加入投手及矿工、气球、伽刚特尔等强敌。
            砸罐掉落卡免费、限时使用，绿罐一定有植物。
            我是僵尸：初始150阳光，在红线右侧部署僵尸。
            普通50、铁桶125、橄榄球175，1/2/3快捷选择。
            啃向日葵收阳光，吃完五个脑子获胜。
            我是僵尸2.0：八张僵尸卡，五列25株纸板植物。
            新增路障75、撑杆75、铁门100、扶梯150、小丑125。
            1至8键选卡；搭配僵尸应对坚果、磁力菇和投手。
            我是僵尸3.0：初始300阳光，十二卡、六列30株。
            9读报75、0跳跳200、Q舞王350、W巨人300。
            新增高坚果、冰瓜、机枪、忧郁菇等八种防守植物。

            存档与演出

            冒险、三种生存约每3秒自动存档，正常关闭也会保存。
            冒险重开当前关；生存重开回第1天；小游戏以新局进入。
            戴夫只在指定教学入口出现，点击/空格/Enter继续，Esc跳过。
            击败僵王后可看片尾，大厅“片尾动画”也能重看。
            更多植物、僵尸属性见另外两个图鉴标签。
            完整玩法手册位于项目 docs/游戏说明.md。
            """.formatted(BattleKeys.ACTIVE == BattleKeys.SLOTS
                    ? "数字键 1 到 9 按卡槽顺序选卡，0 选第十槽。小键盘也可使用。\n选卡时指向下方卡片按数字键，可替换该槽的卡或对调位置。"
                    : "旧键位 1 射手、2 向日葵、3 铲子、4 樱桃、5 地雷、6 坚果、7 寒冰射手、8 大嘴花、9 双发、0 第十槽。"));

        tabs.addTab("操作说明", new JScrollPane(help));
        tabs.setSelectedIndex(initialTab);
        add(tabs);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(Math.min(780, owner.getWidth() - 30), Math.min(500, owner.getHeight() - 30));
        setLocationRelativeTo(owner);
    }

    private JPanel page(GameAssets assets, Entry[] entries) {
        JPanel page = new JPanel(new BorderLayout(20, 0));
        page.setBorder(BorderFactory.createEmptyBorder(22, 20, 22, 20));
        page.setBackground(new Color(246, 244, 222));
        JList<String> list = new JList<>(java.util.Arrays.stream(entries).map(Entry::name).toArray(String[]::new));
        list.setFont(new Font("Microsoft YaHei", Font.PLAIN, 16));
        list.setFixedCellHeight(43);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(new Color(235, 235, 208));
        list.setSelectionBackground(new Color(184, 207, 151));
        JScrollPane choices = new JScrollPane(list);
        choices.setPreferredSize(new Dimension(142, 340));
        page.add(choices, BorderLayout.WEST);
        JLabel name = new JLabel();
        name.setFont(new Font("Microsoft YaHei", Font.BOLD, 24));
        name.setForeground(new Color(40, 70, 44));
        Portrait picture = new Portrait(assets);
        JTextArea details = text("");
        JPanel information = new JPanel(new BorderLayout(12, 15));
        information.setOpaque(false);
        information.add(name, BorderLayout.NORTH);
        information.add(picture, BorderLayout.WEST);
        information.add(new JScrollPane(details), BorderLayout.CENTER);
        page.add(information, BorderLayout.CENTER);
        list.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && list.getSelectedIndex() >= 0) {
                Entry entry = entries[list.getSelectedIndex()];
                name.setText(entry.name()); details.setText(entry.details()); details.setCaretPosition(0);
                picture.entry = entry; picture.repaint();
            }
        });
        list.setSelectedIndex(0);
        return page;
    }

    private JTextArea text(String content) {
        JTextArea area = new JTextArea(content);
        area.setEditable(false); area.setLineWrap(true); area.setWrapStyleWord(true);
        area.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        area.setBackground(new Color(250, 249, 232));
        area.setForeground(new Color(45, 62, 42));
        area.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        return area;
    }

    /** 图鉴复用实战角色的完整绘制，不能把特殊僵尸的图标交给普通僵尸骨骼。 */
    static boolean drawPortrait(GameAssets assets,GameAssets.Key key,boolean zombie,Graphics2D g){
        var supplied=assets.characterPortrait(key);
        if(supplied!=null){
            double scale=Math.min(110.0/supplied.getWidth(),145.0/supplied.getHeight());
            int w=(int)Math.round(supplied.getWidth()*scale),h=(int)Math.round(supplied.getHeight()*scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(supplied,67-w/2,119-h/2,w,h,null);
            return true;
        }
        pvz.model.PlantType survivalPlant=switch(key){
            case GARLIC -> pvz.model.PlantType.GARLIC;
            case SPIKEWEED -> pvz.model.PlantType.SPIKEWEED;
            case TWIN_SUNFLOWER -> pvz.model.PlantType.TWIN_SUNFLOWER;
            default -> null;
        };
        if(survivalPlant!=null){
            return SurvivalCharacterArt.plant(g,survivalPlant,67,122,0,survivalPlant==pvz.model.PlantType.GARLIC?1:0);
        }
        if(key==GameAssets.Key.SNORKEL){
            SurvivalCharacterArt.diver(g,70,176,false,false,1,0,false,false);
            return true;
        }
        if(key==GameAssets.Key.CABBAGE && assets.bossArt.cabbageIcon()!=null){
            return g.drawImage(assets.bossArt.cabbageIcon(),8,55,120,108,null);
        }
        if(key==GameAssets.Key.ZOMBOSS){return assets.draw(key,g,20,68,96,97,0);}
        if(key==GameAssets.Key.POGO){return assets.bossArt.pogo(g,new pvz.model.PogoZombie(0,70),70,200);}
        if(key==GameAssets.Key.CATAPULT || key==GameAssets.Key.BUNGEE || key==GameAssets.Key.DOLPHIN || key==GameAssets.Key.TALL_NUT_ZOMBIE){return assets.draw(key,g,7,30,122,170,0);}
        if(key==GameAssets.Key.LADDER_ZOMBIE || key==GameAssets.Key.BALLOON || key==GameAssets.Key.DIGGER || key==GameAssets.Key.GARG || key==GameAssets.Key.RED_GARG || key==GameAssets.Key.SIGN_GARG || key==GameAssets.Key.RED_SIGN_GARG || key==GameAssets.Key.JACK || key==GameAssets.Key.IMP || key==GameAssets.Key.DANCER || key==GameAssets.Key.BACKUP){return assets.draw(key,g,7,30,122,170,0);}
        pvz.model.Zombie actor=switch(key){
            case RED_PAPER->new pvz.model.RedEyeNewspaperZombie(0,75);
            case BLACK_HELMET->new pvz.model.BlackFootballZombie(0,75);
            case ZAMBONI->new pvz.model.Zomboni(0,76);
            case FOOTBALL_HELMET->new pvz.model.FootballZombie(0,75);
            case PAPER_ICON->new pvz.model.NewspaperZombie(0,75);
            case DOOR1->new pvz.model.ScreenDoorZombie(0,75);
            case BUCKET1->new pvz.model.BucketheadZombie(0,75);
            case NUT_ZOMBIE->new pvz.model.WallNutZombie(0,75);
            case BOBSLED->new pvz.model.BobsledZombie(0,75);
            default->null;
        };
        if(actor!=null){
            Graphics2D portrait=(Graphics2D)g.create();
            // 冰车横向更宽，在图鉴框内单独缩放；实战比例不受影响。
            if(actor instanceof pvz.model.BobsledZombie){portrait.translate(68,193);portrait.scale(.43,.43);portrait.translate(-142,-193);}
            else if(actor instanceof pvz.model.Zomboni){portrait.translate(68,193);portrait.scale(.67,.67);portrait.translate(-76,-193);}
            else if(actor instanceof pvz.model.FootballZombie){portrait.translate(68,193);portrait.scale(.80,.80);portrait.translate(-94,-193);}
            boolean shown=assets.drawZombie(portrait,actor,193,0);portrait.dispose();return shown;
        }
        if(key==GameAssets.Key.POLE_RUN){return assets.drawPole(g,85,193,true,false,-1,.05);}
        return zombie?assets.drawZombiePose(key,g,68,193,0,false,false,key==GameAssets.Key.CONE_WALK):assets.draw(key,g,16,55,104,110,0);
    }

    private static final class Portrait extends JPanel {
        private static final long serialVersionUID = 1L;
        @SuppressWarnings("serial") private final GameAssets assets;
        @SuppressWarnings("serial") private Entry entry;
        Portrait(GameAssets assets) { this.assets = assets; setPreferredSize(new Dimension(136, 230)); setOpaque(false); }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(224, 232, 197)); g.fillRoundRect(0, 0, 135, 220, 18, 18);
            if (entry != null) {
                boolean shown=drawPortrait(assets,entry.picture(),entry.zombie(),g);
                if (!shown) {
                    g.setColor(new Color(61, 89, 43)); g.setFont(new Font("Microsoft YaHei", Font.BOLD, 17));
                    g.drawString(entry.name(), 14, 105);
                }
            }
            g.dispose();
        }
    }
}

