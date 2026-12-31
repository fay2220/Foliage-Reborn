import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import javax.imageio.ImageIO;

/** Offline pixel art for the Forge BOP adapter. Compile alongside GenerateSprays. */
final class GenerateBopSprays {
    private static final Path ROOT = Path.of("src/bop/resources/assets/foliagereborn");
    private static final String[] IDS = {"fork","fan","spire","leaf","crown","branch_80","branch_50","branch_20"};
    private static final int[] TARGET = {37,40,37,43,54,80,50,20};
    private static final int[] OAK = {0x382b18,0x4c3d26,0x5f4a2b,0x745a36,0x917142};
    private static final int[] MAPLE = {0x231b14,0x30271e,0x3b2f22,0x49392b,0x5f4c3a};
    private static final int[] JACARANDA_GREEN = {0,0x2e5220,0x3f6a2a,0x4c7930,0x568736};
    private static final int[] BIOME = {0,0x696969,0x858585,0xa4a4a4,0xc4c4c4};
    private static final int[] CREAM = {0,0xd9b892,0xe8d4b9,0xebe2dc,0xfff6ec,0xf19d25};
    private static final int[] SNOW = {0,0xbeb6a5,0xd3cfc3,0xebe7e4,0xfffcf4,0xe3b675};
    private static final String[] SCALE = {"...4.", "..443", ".3432", "..32.", ".3432", "3421.", ".321.", "221..", "11..."};
    private static final String[] NEEDLE = {"..4","..3",".33",".32",".2.","21.","1.."};
    // Lobes point away from the petiole in the lower left. Keep notches at pixel scale.
    private static final String[] MAPLE_BLADE = {
        ".........4.","...4...443.","..443.4332.","..4334322..",".3433323.43",
        "..432233332","343321222..",".33212211..","..212.21...",".11...1....","1.........."
    };
    private static final String[] LEAFLET = {
        ".......4",".....443","...44332","..43322.",".33221..","32211...","11......"
    };
    private static final String[] TRUMPETS = {
        "..44..4.","..432443","44.3232.","432312..",".21443..","..232...","11......"
    };
    private static final String[] DRY = {
        ".......4",".....343",".....32.",".3.432..",".332.1..","221.....","1......."
    };
    private static final String[] CRYSTAL = {
        "........4","......443",".....4332","...44322.",".343322..","34321....","2321.....","11......."
    };
    private static final String[] SHADOW = {
        ".....4..44","...4444432","..4433322.",".43333221.","343332221.","23322111..","2211......","1........."
    };
    private static final String[] THORN = {
        "......4",".....43","..4.432","..3432.",".43221.","3322.1.","2221...","11....."
    };
    private static final String[] PLUME = {
        ".....4","....43","...443","..4432","..432.",".4322.",".332..","232...","21....","1....."
    };
    private static final String[] GLYPH = {
        ".....444",".....444","...11333","...11...",".3322.44",".3322.44","11......","11......"
    };
    private static final int[] BLUE = {0,0x244674,0x2f588c,0x417ec8,0x5ea8ef};
    private static final int[] NULL_ALT = {0,0xf800f8,0xb000b0,0x290029,0x000000};
    private static final int[][] CROWN = {
        {32,61,32,43,27,26,34,11},{32,43,13,42,8,27},{32,43,51,40,55,23},
        {27,26,12,15},{27,26,47,13},{32,43,20,31,7,33},{32,43,43,25,53,30},
        {32,43,11,52},{32,43,52,53},{27,26,28,9},{32,43,36,30,44,21}
    };
    // Colors from BOP 19.0.0.96 and the corresponding vanilla log sides.
    // Color index 0 is supplied at render time for the grey biome / rainbow cutouts.
    private enum Tree {
        ORIGIN(OAK, 0x267126,0x278b27,0x46cf2d,0x62ff42),
        FLOWERING_OAK(OAK, 0x355422,0x4e702e,0x648d3a,0x88aa50),
        CYPRESS(new int[]{0x2e1608,0x311e0b,0x3b2713,0x4d3317,0x553a1f}, 0x21331a,0x395a2d,0x487039,0x598544),
        SNOWBLOSSOM(new int[]{0x271620,0x301d29,0x3b232d,0x462c39,0x543543}, 0x3e5743,0x49644d,0x547257,0x779076),
        RAINBOW_BIRCH(new int[]{0x36342a,0x605e54,0xbebeae,0xd8d8ce,0xf0eeeb}, 0x437b49,0x909c43,0xcec04d,0xd3915b),
        FIR(new int[]{0x373125,0x4a4335,0x5a503e,0x6d5f4b,0x8d7d62}, 0x163023,0x274733,0x406e4b,0x50875a),
        PINE(new int[]{0x34251c,0x47362b,0x584131,0x6c4f3e,0x8e6a53}, 0x253e22,0x3e5a2a,0x567739,0x819e55),
        RED_MAPLE(MAPLE, 0x521f1f,0x5e2424,0x782f2e,0x933a38),
        ORANGE_MAPLE(MAPLE, 0x5a2813,0x672f15,0x833d1b,0x9f4c21),
        YELLOW_MAPLE(MAPLE, 0x684200,0x774d00,0x986600,0xb97e00),
        REDWOOD(new int[]{0x371e0f,0x492d1b,0x5c351c,0x704024,0x8b4f2a}, 0x34451e,0x465b28,0x537031,0x759249),
        MAHOGANY(new int[]{0x382824,0x4e3c37,0x614741,0x775851,0x946d64}, 0x274419,0x395a25,0x527837,0x72944d),
        JACARANDA(new int[]{0x3d322d,0x554843,0x6a5750,0x816c63,0xa2877c}, 0x6e6ec7,0x877ad2,0x9d8ae0,0xb29cea),
        PALM(OAK, 0x36551e,0x4a702c,0x689136,0x8bac55),
        WILLOW(new int[]{0x484c37,0x50553d,0x62684b,0x6e7554,0x7a825d}, 0x40542c,0x536b39,0x6d914d,0x86ad63),
        DEAD(new int[]{0x28231c,0x373129,0x433b31,0x51493c,0x665b4a}, 0x4b3922,0x564327,0x6e5732,0x856b3d),
        MAGIC(new int[]{0x535867,0x656977,0x737784,0x818692,0x9499a1}, 0x2b5575,0x386a8d,0x4e98c9,0x6dc5f2),
        UMBRAN(new int[]{0x1d1c25,0x2a2833,0x32303e,0x3e3b4d,0x4d495f}, 0x0a0a14,0x161624,0x28283c,0x34334b),
        HELLBARK(new int[]{0x454141,0x555151,0x696463,0x716c6a,0x8d8684}, 0x39282a,0x473335,0x533b3e,0x5f4447),
        EMPYREAL(new int[]{0x707068,0x84847c,0xa3a396,0xb5b4a5,0xd2d2bf}, 0x9c7d6d,0xb5997d,0xcbb390,0xf1dcab),
        // The Null tree uses a black and magenta checkerboard block for its trunk.
        NULL(new int[]{0x000000,0x170017,0x650065,0xc000c0,0xf800f8}, 0x000000,0x290029,0xb000b0,0xf800f8),
        PINK_MAPLE(MAPLE, 0x4f1e2f,0x5e2638,0x7a3146,0x963b4f),
        MAGENTA_MAPLE(MAPLE, 0x3d1633,0x4b2140,0x652e55,0x7f3a66),
        PURPLE_MAPLE(MAPLE, 0x28122f,0x341d3b,0x4c2b54,0x65396c);

        final int[] wood, leaves;
        Tree(int[] wood, int a, int b, int c, int d) {
            this.wood = wood;
            this.leaves = new int[]{0,a,b,c,d};
        }
    }

    private record Point(int x,int y) {}
    private final BufferedImage image = new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
    private final boolean[] woodMask = new boolean[64*64];
    private final ArrayList<Point> stems = new ArrayList<>(), tips = new ArrayList<>();
    private final Tree tree;
    private final SplittableRandom rng;
    private final int[] leaves;
    private final int slot;
    private final boolean branch;
    private int covered, bark;

    private GenerateBopSprays(Tree tree, int slot) {
        this.tree = tree;
        this.slot = slot;
        branch = slot >= 5;
        rng = new SplittableRandom(tree.name().hashCode() * 97L + slot);
        leaves = branch ? tree.leaves : switch (tree) {
            case PINE, RAINBOW_BIRCH -> BIOME;
            case FLOWERING_OAK -> slot >= 3 ? BIOME : tree.leaves;
            case MAHOGANY -> new int[]{0,0x595959,0x6a6a6a,0x828282,0xa6a6a6};
            case PALM -> new int[]{0,0x6f6f6f,0x878787,0x999999,0xb8b8b8};
            case WILLOW -> new int[]{0,0x545454,0x6b6b6b,0x838383,0xaaaaaa};
            default -> tree.leaves;
        };
    }

    private void dot(int x, int y, int color, boolean wood) {
        if (x < 1 || y < 1 || x > 62 || y > 62) return;
        int old = image.getRGB(x,y);
        if (old == 0) covered++;
        // Wood and foliage can use the same RGB, especially on Null.
        if (woodMask[y*64+x]) bark--;
        woodMask[y*64+x] = wood;
        if (wood) bark++;
        image.setRGB(x,y,0xff000000 | color);
    }

    private Point joint(int x, int y) {
        int spread = Math.abs(x - 32);
        return switch (tree) {
            case CYPRESS -> new Point(32 + (x - 32)*9/10, y - spread/4);
            case RAINBOW_BIRCH -> new Point(x, y - spread/5);
            case FIR -> new Point(x, y + spread/5);
            case PINE -> new Point(x + (54-y)/10, y + spread/7);
            case SNOWBLOSSOM -> new Point(x, y + (x-32)/6);
            case FLOWERING_OAK -> new Point(x - (54-y)/12, y);
            case RED_MAPLE, ORANGE_MAPLE, YELLOW_MAPLE, PINK_MAPLE, MAGENTA_MAPLE, PURPLE_MAPLE ->
                    new Point(x, y-spread/7);
            case REDWOOD -> new Point(x, y+spread/4);
            case MAHOGANY -> new Point(x, y+(x-32)/8);
            case JACARANDA -> new Point(x+(54-y)/11, y-spread/6);
            case PALM -> new Point(x, y+spread*spread/65);
            case WILLOW -> new Point(x-(55-y)/12, y-spread/5);
            case DEAD -> new Point(x+(x-32)/9, y+spread/8);
            case MAGIC -> new Point(x+(55-y)/10, y-spread/4);
            case UMBRAN -> new Point(x, y+spread/6);
            case HELLBARK -> new Point(x-(55-y)/9, y-spread/3);
            case EMPYREAL -> new Point(x, y+(x-32)/5);
            case NULL -> new Point(x/2*2, y/2*2);
            default -> new Point(x,y);
        };
    }

    private void stem(int[] path) {
        Point a = joint(path[0],path[1]);
        for (int k=2; k<path.length; k+=2) {
            Point b = joint(path[k],path[k+1]);
            int dx=b.x-a.x, dy=b.y-a.y, n=Math.max(Math.abs(dx),Math.abs(dy));
            for (int j=0; j<=n; j++) {
                int x=a.x+Math.round(dx*j/(float)n), y=a.y+Math.round(dy*j/(float)n);
                stems.add(new Point(x,y));
                int width = branch ? (slot==5 ? 3 : 2)+(y>40 ? 1 : 0)+(y>52 ? 1 : 0) : 2;
                for (int u=0; u<width; u++) {
                    int off=u-width/2, shade=u==0 ? rng.nextInt(2) : 2+rng.nextInt(3);
                    dot(x+(Math.abs(dy)>=Math.abs(dx)?off:0), y+(Math.abs(dy)<Math.abs(dx)?off:0),
                            branch ? tree.wood[shade] : leaves[1+shade/2], branch);
                }
            }
            a=b;
        }
        tips.add(a);
    }

    private void stamp(Point p, int d, int rise, String[] pixels, int[] palette, boolean swap) {
        for (int y=0; y<pixels.length; y++) for (int x=0; x<pixels[y].length(); x++) {
            int shade = pixels[y].charAt(x)-'0', h=pixels.length-1-y;
            if (shade>0) dot(p.x+d*(swap?h:x), p.y+rise*(swap?x:h), palette[shade], false);
        }
    }

    private void cluster(Point p, int d, int rise) {
        switch (tree) {
            case ORIGIN, FLOWERING_OAK -> stamp(p,d,rise,tree==Tree.ORIGIN && rng.nextBoolean()
                    ? GenerateSprays.OAK : GenerateSprays.LOBED, leaves, rng.nextBoolean());
            case RAINBOW_BIRCH, SNOWBLOSSOM -> stamp(p,d,rise,GenerateSprays.BIRCH,leaves,rng.nextBoolean());
            case CYPRESS -> {
                stamp(p,d,rise,SCALE,leaves,false);
                stamp(p,-d,rise,NEEDLE,leaves,false);
            }
            case FIR -> {
                // Comb-like pairs along a lateral twig.
                for (int j=0; j<9; j++) {
                    int x=p.x+d*j, y=p.y+rise*j/4;
                    dot(x,y,leaves[2],false);
                    if (j%3==0) for(int side : new int[]{-1,1}) {
                        for (int k=1; k<=4; k++) dot(x+d*k/2,y+k*side,leaves[(side<0?3:1)+k/4],false);
                    }
                }
            }
            case PINE -> {
                // Groups of long, splayed needles.
                for(int angle=0;angle<3;angle++) {
                    int n=8+rng.nextInt(4);
                    for(int k=0;k<n;k++) {
                        int x=p.x+d*k*(angle+1)/3, y=p.y+rise*k*(3-angle)/3;
                        dot(x,y,leaves[1+angle],false);
                        dot(x+d,y,leaves[2+angle],false);
                    }
                }
            }
            case RED_MAPLE, ORANGE_MAPLE, YELLOW_MAPLE, PINK_MAPLE, MAGENTA_MAPLE, PURPLE_MAPLE ->
                    stamp(p,d,rise,MAPLE_BLADE,leaves,rng.nextBoolean());
            case REDWOOD -> {
                // Flattened lateral twig with two staggered rows of short needles.
                for (int k=0; k<11; k++) {
                    int x=p.x+d*k, y=p.y+rise*k/3, side=k%2==0 ? -1 : 1;
                    dot(x,y,leaves[2],false);
                    for (int j=1; j<=5-k/4; j++)
                        dot(x+d*(j+1)/2,y+side*j,leaves[(side<0?3:1)+j/4],false);
                }
            }
            case MAHOGANY -> {
                boolean across=rng.nextBoolean();
                stamp(p,d,rise,LEAFLET,leaves,across);
                stamp(p,across?d:-d,across?-rise:rise,LEAFLET,leaves,across);
            }
            case JACARANDA -> {
                if (rng.nextInt(5)==0) stamp(p,d,rise,GenerateSprays.ACACIA,JACARANDA_GREEN,true);
                else stamp(p,d,rise,TRUMPETS,leaves,rng.nextBoolean());
            }
            case PALM -> {
                // Long parallel blades that arc down from the ribs.
                int length=11+rng.nextInt(5);
                for (int k=0; k<length; k++) {
                    int x=p.x+d*k, y=p.y+rise*k/2+k*k/25;
                    dot(x,y,leaves[3+k/10],false);
                    if (k<length-1) dot(x,y+1,leaves[2],false);
                    if (k<length/2) dot(x,y+2,leaves[1],false);
                }
            }
            case WILLOW -> {
                // A narrow blade follows the length of the drooping card.
                int length=11+rng.nextInt(5);
                for (int k=0; k<length; k++) {
                    int x=p.x+d*(k/3+Math.min(3,k/2)), y=p.y+rise*k;
                    dot(x,y,leaves[k<length/2?2:3],false);
                    if (k>1 && k<length-1) dot(x+d,y,leaves[k<length/2?3:4],false);
                    if (k<length*2/3) dot(x-d,y,leaves[1],false);
                }
            }
            case DEAD -> stamp(p,d,rise,DRY,leaves,rng.nextBoolean());
            case MAGIC -> stamp(p,d,rise,CRYSTAL,rng.nextBoolean()?BLUE:leaves,rng.nextBoolean());
            case UMBRAN -> stamp(p,d,rise,SHADOW,leaves,rng.nextBoolean());
            case HELLBARK -> stamp(p,d,rise,THORN,leaves,rng.nextBoolean());
            case EMPYREAL -> {
                stamp(p,d,rise,PLUME,leaves,false);
                stamp(p,-d,rise,PLUME,leaves,true);
            }
            case NULL -> stamp(p,d,rise,GLYPH,rng.nextBoolean()?NULL_ALT:leaves,rng.nextBoolean());
        }
    }

    private void draw() throws Exception {
        int[][] paths = branch ? GenerateSprays.WOOD[slot-5] : slot==4 ? CROWN
                : slot==3 ? GenerateSprays.WOOD[2] : GenerateSprays.PATHS[slot];
        for (var path : paths) stem(path);
        int target = TARGET[slot];
        // Thin the dry outer tufts while retaining an opaque crown for log contacts.
        if (tree == Tree.DEAD && slot < 4) target -= 10;
        boolean snow = tree==Tree.SNOWBLOSSOM;
        boolean blooms = snow || tree==Tree.FLOWERING_OAK && leaves!=BIOME;
        for (int i=0; i<1000; i++) {
            boolean tip = i<tips.size();
            var p = tip ? tips.get(i) : stems.get(rng.nextInt(stems.size()));
            int d=(p.x<32 ? -1 : 1)*(!tip && rng.nextBoolean() ? -1 : 1);
            int rise=tip || rng.nextInt(4)!=0 ? -1 : 1;
            if (blooms && (i==0 || snow && rng.nextInt(4)!=0)) {
                stamp(p,d,rise,branch && slot==5 ? GenerateSprays.BUD : GenerateSprays.BLOOM,snow?SNOW:CREAM,false);
            } else cluster(p,d,rise);
            if (branch ? bark*100 <= (target+2)*covered : covered*100 >= 4096*target) break;
        }
        if (blooms && !branch) {
            int offset = rng.nextInt(tips.size());
            for(int i=0;i<(snow?8:7);i++) {
                var p=tips.get((offset+i)%tips.size());
                stamp(p,p.x<32?-1:1,p.y<16?1:-1,i%3==1?GenerateSprays.BUD:GenerateSprays.BLOOM,
                        snow?SNOW:CREAM,false);
            }
        }
        String name=tree.name().toLowerCase(java.util.Locale.ROOT)+"_"+IDS[slot];
        System.out.printf("%s %d pixels %.1f%% bark%n",name,covered,100.0*bark/covered);
        if (branch ? Math.abs(100.0*bark/covered-target)>6 : covered*100<4096*target)
            throw new IllegalStateException(name);
        ImageIO.write(image,"png",ROOT.resolve("textures/block/bop/"+name+".png").toFile());
        Files.writeString(ROOT.resolve("models/block/bop/"+name+".json"),
                "{\"textures\":{\"particle\":\"foliagereborn:block/bop/"+name+"\"}}\n");
    }

    public static void main(String[] args) throws Exception {
        for (var dir : List.of("models","textures")) Files.createDirectories(ROOT.resolve(dir+"/block/bop"));
        for (var tree : Tree.values()) for (int slot=0;slot<IDS.length;slot++) new GenerateBopSprays(tree,slot).draw();
    }
}
