import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.SplittableRandom;
import javax.imageio.ImageIO;

/** Offline pixel art for the three optional sprays. Run with Java 17 from the project root. */
class GenerateSprays {
    private static final Path ASSETS = Path.of("src/main/resources/assets/foliagereborn");
    private static final String[] SHAPES = {"fork", "fan", "spire"};
    private static final String[] BIRCH = {
        ".....4.", "...4433", "..43332", ".443322", "432212.", "33312..", "2212...", "11....."
    };
    private static final String[] LOBED = {
        "....443.", "..443332", "...4322.", ".443322.", "3432221.", ".33221..", "2221....", "11......"
    };
    static final String[] JUNGLE = {
        "..........33","........4432",".....4443432","...344433332",
        "...44334332.",".3443343322.",".3433432.21.",".333423221..",
        "23342222....","2321111.....","11.........."
    };
    static final String[] ACACIA = {"..444","34332","3322.","21..."};
    static final String[] OAK = {
        ".....443..","..34.4332.","..44443223","3344432322","343334322.",
        ".3333222..","23332122..","23322111..","222111....","11........"
    };
    static final String[] MANGROVE = {
        "......3","....443","...4432","..44332",".433322",".43332.",
        "333322.","23222..","2221...","111...."
    };
    static final String[] BLOOM = {
        "..44.44..",".4434334.",".4332332.","43.212.34","433151333",
        "232111232",".2332322.",".332.332.","..2...2.."
    };
    static final String[] BUD = {".43..","43443",".3522","23232",".21.."};
    static final int[] PINK = {0,0xad4671,0xdc789c,0xf5a9c1,0xf4d2d4,0xffe8b0};
    static final int[] PALE = {0,0xc44e78,0xf08eab,0xf9bfd0,0xffe7df,0xffebae};

    private record Species(String name, int shade, int coverage, String[] blade) {}
    private static final Species[] TYPES = {
        new Species("oak", 144, 36, LOBED),
        new Species("birch", 159, 35, BIRCH),
        new Species("spruce", 148, 38, null),
        new Species("jungle", 164, 43, JUNGLE),
        new Species("acacia", 162, 35, ACACIA),
        new Species("dark_oak", 141, 45, OAK),
        new Species("mangrove", 149, 36, MANGROVE),
        new Species("cherry", 0, 44, BLOOM)
    };

    // Each path starts on an existing branch. Keep the base near the center of the bottom edge.
    private static final int[][][] PATHS = {
        {
            {31,59, 32,46, 21,32, 18,14}, {32,46, 43,33, 46,12},
            {21,32, 11,24}, {43,33, 52,27}, {18,14, 24,10},
            {32,46, 14,44}, {32,46, 50,49}, {43,33, 36,22}
        }, {
            {32,59, 32,48, 29,31, 32,14}, {32,48, 9,35}, {32,48, 55,36},
            {32,48, 18,19}, {32,48, 45,17}, {29,31, 12,28}, {29,31, 51,25},
            {32,48, 19,52}, {32,48, 46,51}
        }, {
            {31,59, 28,46, 35,29, 31,10}, {28,46, 10,49}, {28,46, 52,42},
            {35,29, 17,32}, {35,29, 46,23}, {31,10, 25,19},
            {28,46, 14,39}, {35,29, 32,47}, {35,29, 53,34}
        }
    };

    private final BufferedImage pixels = new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
    private final Species type;
    private final SplittableRandom random;
    private int count;

    private GenerateSprays(Species type, int shape) {
        this.type = type;
        random = new SplittableRandom(type.name.hashCode() * 31L + shape);
    }

    private int vary(int amount) {
        return random.nextInt(-amount, amount + 1);
    }

    private int tint(int value) {
        int gray = Math.min(228, Math.max(70, value));
        return gray * 0x010101 + (type.name.equals("oak") ? 0x180016 : 0);
    }

    private void dot(int x, int y, int rgb) {
        if (x < 1 || y < 1 || x > 62 || y > 62) return;
        if (pixels.getRGB(x,y) == 0) count++;
        pixels.setRGB(x,y,0xff000000 | rgb);
    }

    private record Point(int x, int y) {}
    private final ArrayList<Point> stems = new ArrayList<>();

    private void line(int x, int y, int u, int v, int shade, boolean stem) {
        int length = Math.max(1, Math.max(Math.abs(x-u), Math.abs(y-v)));
        for (int i=0; i<=length; i++) {
            int a = x + Math.round((u-x)*i/(float)length);
            int b = y + Math.round((v-y)*i/(float)length);
            if (stem) stems.add(new Point(a,b));
            int color = shade + 16*i/length;
            dot(a,b, type.blade == BLOOM ? 0x984e60 : tint(color));
            dot(a+1,b, type.blade == BLOOM ? 0xb46374 : tint(color+12));
        }
    }

    private void stamp(String[] mask, int x, int y, int side, int rise, int shade, int[] palette) {
        boolean swap = random.nextBoolean();
        for (int j=0; j<mask.length; j++) {
            for (int i=0; i<mask[j].length(); i++) {
                int index = mask[j].charAt(i)-'0';
                if (index < 1) continue;
                int h = mask.length-1-j;
                int color = palette == null ? tint(shade+(index-2)*20+vary(6)) : palette[index];
                dot(x+side*(swap ? h : i), y+rise*(swap ? i : h), color);
            }
        }
    }

    private void cluster(Point p, boolean tip) {
        int x = p.x, y = p.y;
        int side = (x < 32 ? -1 : 1) * (!tip && random.nextInt(4)==0 ? -1 : 1);
        int rise = !tip && random.nextInt(4)==0 ? 1 : -1;
        int shade = type.shade + vary(19) + (tip ? 9 : -4);
        if (type.blade == BLOOM) {
            stamp(ACACIA, x, y, side, rise, 105, null);
            stamp(!tip && random.nextInt(3)==0 ? BUD : BLOOM, x, y, side, rise, 0,
                    random.nextInt(3)==0 ? PALE : PINK);
        } else if (type.blade == ACACIA) {
            int u = x+side*(4+vary(2)), v = y+rise*(3+vary(2));
            line(x,y,u,v,shade-28,false);
            stamp(ACACIA,x,y,side,rise,shade-7,null);
            stamp(ACACIA,u,v,side,rise,shade+6,null);
        } else if (type.blade == null) {
            // Spruce needles point away from the woody stem in short groups.
            line(x,y,x+side*(7+vary(2)),y+rise*(3+vary(2)),shade-12,false);
            line(x,y,x+side*(4+vary(2)),y+rise*(8+vary(2)),shade,false);
            line(x,y,x+side*2,y+rise*(8+vary(2)),shade-22,false);
        } else {
            stamp(type.blade,x,y,side,rise,shade,null);
        }
    }

    private Point joint(int x, int y) {
        int reach = Math.abs(x-32);
        return switch (type.name) {
            case "birch" -> new Point(x, y-reach/4);
            case "spruce" -> new Point(x, y+reach/4);
            case "acacia" -> new Point(x, 36+(y-36)*4/5-reach/6);
            case "mangrove" -> new Point(x+(55-y)/9, y+reach/5);
            case "jungle" -> new Point(x-(55-y)/10, y+reach/7);
            case "cherry" -> new Point(x, y+(x-32)/5);
            case "dark_oak" -> new Point(x, y+(32-x)/6);
            default -> new Point(x,y);
        };
    }

    private void generate(int shape) throws Exception {
        var tips = new ArrayList<Point>();
        for (int[] path : PATHS[shape]) {
            Point start = joint(path[0],path[1]);
            for (int k=2; k<path.length; k+=2) {
                Point end = joint(path[k],path[k+1]);
                line(start.x,start.y,end.x,end.y,type.shade-55,true);
                start = end;
            }
            tips.add(start);
        }
        for (Point tip : tips) cluster(tip,true);
        int target = (type.coverage + (shape == 1 ? 2 : 0))*4096/100;
        for (int i=0; count<target && i<600; i++) {
            cluster(stems.get(random.nextInt(stems.size())),false);
        }
        if (count<target) throw new IllegalStateException(type.name+" "+shape+" "+count);
        String name = type.name + "_" + SHAPES[shape];
        ImageIO.write(pixels, "png", ASSETS.resolve("textures/block/"+name+".png").toFile());
        Files.writeString(ASSETS.resolve("models/block/"+name+".json"),
                "{\"textures\":{\"particle\":\"foliagereborn:block/"+name+"\"}}\n");
    }

    // The five shades of the vanilla cherry log side, from shadow to lit bark.
    private static final int[] BARK = {0x271620,0x301d29,0x3b232d,0x462c39,0x543543};
    private static final int[] LEAVES = {0,0x39442c,0x526038,0x727940,0x99a457};
    private static final String[] BRANCHES = {"bough","arch","twig"};
    private static final int[][][] WOOD = {
        {{31,62, 29,46, 19,34, 16,18}, {29,46, 43,32, 48,16},
         {19,34, 9,28}, {16,18, 26,10}, {43,32, 55,29}, {29,46, 42,50}, {43,32, 35,22}},
        {{31,62, 35,42, 28,29, 15,25, 8,34}, {35,42, 49,35, 55,44},
         {28,29, 32,13}, {49,35, 45,19}, {35,42, 19,48}, {15,25, 11,15}},
        {{31,62, 25,46, 37,28, 34,10}, {25,46, 12,38, 10,25},
         {37,28, 50,18}, {25,46, 43,44, 54,38}, {37,28, 20,20}, {43,44, 50,53}, {34,10, 25,13}}
    };

    private void branch(int shape) throws Exception {
        var tips = new ArrayList<Point>();
        for (int[] path : WOOD[shape]) {
            for (int i=2; i<path.length; i+=2) {
                int x=path[i-2], y=path[i-1], dx=path[i]-x, dy=path[i+1]-y;
                int n=Math.max(Math.abs(dx),Math.abs(dy));
                for (int j=0; j<=n; j++) {
                    int a=x+Math.round(dx*j/(float)n), b=y+Math.round(dy*j/(float)n);
                    int width=2+(b>36 ? 1 : 0)+(b>51 ? 1 : 0);
                    for (int k=0; k<width; k++) {
                        int s=k-width/2;
                        dot(a+(Math.abs(dy)>=Math.abs(dx)?s:0),b+(Math.abs(dy)<Math.abs(dx)?s:0),
                                BARK[k==0 ? random.nextInt(2) : 2+random.nextInt(3)]);
                    }
                }
            }
            tips.add(new Point(path[path.length-2],path[path.length-1]));
        }
        for (var p : tips) {
            int d=p.x<32 ? -1 : 1;
            stamp(BIRCH,p.x,p.y,-d,1,0,LEAVES);
            stamp(ACACIA,p.x,p.y,d,1,0,LEAVES);
            stamp(BUD,p.x,p.y,-d,-1,0,PINK);
            stamp(random.nextInt(4)==0 ? BUD : BLOOM,p.x,p.y,d,-1,0,random.nextBoolean()?PALE:PINK);
        }
        String id="cherry_"+BRANCHES[shape];
        ImageIO.write(pixels,"png",ASSETS.resolve("textures/block/"+id+".png").toFile());
        Files.writeString(ASSETS.resolve("models/block/"+id+".json"),
                "{\"textures\":{\"particle\":\"foliagereborn:block/"+id+"\"}}\n");
    }

    private static final int[] AZALEA = {0,0x3a4c26,0x50692c,0x6c8031,0x70922d};
    private static final int[] LILAC = {0,0x773e68,0x9e5088,0xba62ce,0xd07be3,0xffd192};
    private static final String[] ROUND = {"..443.",".44332","433322","332221","22211.","11...."};
    private static final String[] AZALEA_SHAPES = {"fork","fan","spire","leaf","crown"};
    // Preserve the original resource IDs for pack overrides. Leave more of the same bark exposed.
    private static final String[] BRANCH_IDS = {"branch_80","branch_50","branch_20"};
    private static final int[] WOOD_PERCENT = {86,62,30};

    // Log side palettes, darkest to lightest. Both azaleas grow on oak logs.
    private int[] bark() {
        return switch (type.name) {
            case "birch" -> new int[]{0x36342a,0x605e54,0xbebeae,0xd8d8ce,0xf0eeeb};
            case "spruce" -> new int[]{0x2e1608,0x311e0b,0x3b2713,0x4d3317,0x553a1f};
            case "jungle" -> new int[]{0x3e3013,0x503f16,0x59461a,0x684e20,0x7d5d26};
            case "acacia" -> new int[]{0x504b40,0x585349,0x696259,0x7b7368,0x8d8477};
            case "dark_oak" -> new int[]{0x292011,0x332715,0x3f311d,0x4a381e,0x584428};
            case "mangrove" -> new int[]{0x3c2f23,0x443522,0x4e3f27,0x5a482c,0x675230};
            case "cherry" -> BARK;
            default -> new int[]{0x382b18,0x4c3d26,0x5f4a2b,0x745a36,0x917142};
        };
    }

    private int[] foliage() {
        return switch (type.name) {
            case "birch" -> new int[]{0,0x354425,0x536231,0x697f43,0x819d51};
            case "spruce" -> new int[]{0,0x203828,0x2c4a37,0x3a6449,0x4b7a55};
            case "jungle", "mangrove" -> new int[]{0,0x233b16,0x345b20,0x49832b,0x629833};
            case "acacia" -> new int[]{0,0x54461f,0x75652c,0x8e803b,0xaba24c};
            case "azalea", "flowering_azalea" -> AZALEA;
            case "cherry" -> LEAVES;
            default -> new int[]{0,0x213c16,0x325c22,0x4c792d,0x69933b};
        };
    }

    // Draw a connected skeleton and decorate tips before adding inner leaves.
    private void mixed(int shape, boolean green) throws Exception {
        int[] wood = bark(), leaves = foliage();
        var tips = new ArrayList<Point>();
        for (int[] path : (green && shape < 3 ? PATHS[shape] : WOOD[shape % 3])) {
            Point a = joint(path[0],path[1]);
            for (int k=2;k<path.length;k+=2) {
                Point b = joint(path[k],path[k+1]);
                int dx=b.x-a.x, dy=b.y-a.y, n=Math.max(Math.abs(dx),Math.abs(dy));
                for (int j=0;j<=n;j++) {
                    int x=a.x+Math.round(dx*j/(float)n), y=a.y+Math.round(dy*j/(float)n);
                    stems.add(new Point(x,y));
                    int width = green ? 2 : (shape==0 ? 3 : 2)+(y>40 ? 1 : 0)+(y>52 ? 1 : 0);
                    for (int u=0;u<width;u++) {
                        int off=u-width/2;
                        int shade = u==0 ? random.nextInt(2) : 2+random.nextInt(3);
                        dot(x+(Math.abs(dy)>=Math.abs(dx)?off:0), y+(Math.abs(dy)<Math.abs(dx)?off:0),
                                green ? leaves[1+shade/2] : wood[shade]);
                    }
                }
                a=b;
            }
            tips.add(a);
        }
        int target = green ? 0 : WOOD_PERCENT[shape];
        int coverage = (shape==4 ? 54 : shape==3 ? 42 : 38)*4096/100;
        int blossoms=0;
        for (int i=0;i<800;i++) {
            Point p = i<tips.size() ? tips.get(i) : stems.get(random.nextInt(stems.size()));
            int d=(p.x<32 ? -1 : 1)*(i>=tips.size() && random.nextBoolean() ? -1 : 1);
            int rise=i<tips.size() || random.nextInt(3)!=0 ? -1 : 1;
            String[] mask = green && shape>=3 && i%2==0 ? OAK : type.blade;
            if (mask==null) {
                for(int needle=0;needle<3;needle++) {
                    for(int k=0;k<8;k++) dot(p.x+d*k*(needle+1)/3,p.y+rise*k*(3-needle)/3,leaves[1+random.nextInt(4)]);
                }
            } else if ((mask==BLOOM || !green && type.name.equals("flowering_azalea")) &&
                       (i==0 || random.nextInt(5)==0) && blossoms++<7) {
                stamp(mask==BLOOM && shape!=0 ? BLOOM : BUD,p.x,p.y,d,rise,0,mask==BLOOM ? PINK : LILAC);
            } else {
                stamp(!green && shape==0 && mask.length>7 ? ROUND : mask==BLOOM ? BIRCH : mask,
                        p.x,p.y,d,rise,0,leaves);
            }
            if (green) {
                if (count>=coverage) break;
            } else if (woodFraction(wood)<=target+1) break;
        }
        // Put flowers on the surface, after filling the canopy, so later leaves can't bury them.
        if (green && type.name.equals("flowering_azalea")) {
            int offset=random.nextInt(tips.size());
            for (int i=0;i<5;i++) {
                Point p=tips.get((i+offset)%tips.size());
                stamp(i==4 ? BUD : BLOOM,p.x,p.y,p.x<32 ? -1 : 1,p.y<17 ? 1 : -1,0,LILAC);
            }
        }
        if (green && count<coverage)
            throw new IllegalStateException(type.name+" "+shape+" "+count+" "+woodFraction(wood));
        String id=type.name+"_"+(green ? AZALEA_SHAPES[shape] : BRANCH_IDS[shape]);
        ImageIO.write(pixels,"png",ASSETS.resolve("textures/block/"+id+".png").toFile());
        Files.writeString(ASSETS.resolve("models/block/"+id+".json"),
                "{\"textures\":{\"particle\":\"foliagereborn:block/"+id+"\"}}\n");
        System.out.printf("%s %d pixels %.1f%% bark%n",id,count,woodFraction(wood));
    }

    private double woodFraction(int[] wood) {
        int bark=0;
        for(int y=0;y<64;y++) for(int x=0;x<64;x++) {
            int rgb=pixels.getRGB(x,y)&0xffffff;
            for(int color:wood) if(color==rgb) bark++;
        }
        return 100.0*bark/count;
    }

    private static void additions() throws Exception {
        for (Species type : TYPES) {
            for (int i=0;i<3;i++) new GenerateSprays(type,20+i).mixed(i,false);
        }
        for (String name : new String[]{"azalea","flowering_azalea"}) {
            var type = new Species(name,0,0,ROUND);
            for (int i=0;i<5;i++) new GenerateSprays(type,30+i).mixed(i,true);
            for (int i=0;i<3;i++) new GenerateSprays(type,20+i).mixed(i,false);
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length>0 && args[0].equals("--additions")) { additions(); return; }
        for (int i=0; i<BRANCHES.length; i++) new GenerateSprays(TYPES[7],10+i).branch(i);
        if (args.length>0 && args[0].equals("--cherry-branches")) return;
        for (Species type : TYPES) {
            for (int shape=0; shape<SHAPES.length; shape++) new GenerateSprays(type,shape).generate(shape);
        }
        additions();
    }
}
