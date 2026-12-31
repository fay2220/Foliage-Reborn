package dev.foliagereborn;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import static net.minecraft.client.renderer.texture.TextureAtlasSprite.load;

public final class MeshChecks {
    private static final FoliageConfig.Shape DEFAULT = new FoliageConfig.Shape(100, 100, 100, 0, 0, 65, 20, 100, 100);

    private static SprigMeshes meshes(SprigMeshes.Style style) throws IOException {
        String type = style.name().toLowerCase(Locale.ROOT) + "_";
        String prefix = style == SprigMeshes.Style.OAK ? "" : type;
        var outer = new ArrayList<TextureAtlasSprite>();
        outer.add(load(prefix + "leaf"));
        if (prefix.isEmpty()) outer.add(load("oak_twig"));
        for (var name : List.of("fork", "fan", "spire")) outer.add(load(type + name));
        if (style == SprigMeshes.Style.CHERRY) {
            for (var name : List.of("bough", "arch", "twig")) outer.add(load(type + name));
        }
        return new SprigMeshes(style, load(prefix + "crown"), outer, List.of(load(type + "branch_80"),
                load(type + "branch_50"), load(type + "branch_20")), DEFAULT);
    }

    private static List<BakedQuad> sample(SprigMeshes mesh, int i, LodGrid.Detail detail) {
        int walls = i & 63;
        int logs = (i & 64) == 0 ? 0 : walls & ((i >> 2) | 1);
        int leaves = (i >> 4) & 63 & ~walls;
        boolean snow = (walls & 2) == 0 && (leaves & 2) == 0 && (i & 128) != 0;
        return mesh.get(i % 31 - 16, i % 17 - 64, i / 31 - 16, walls, leaves, snow,
                ((walls | leaves) & 1) == 0, logs, 0, 0, logs & 60, 0, null, detail);
    }

    private static float value(BakedQuad q, int index) {
        return Float.intBitsToFloat(q.data()[index]);
    }

    private static void check(List<BakedQuad> a, List<BakedQuad> b, int i) {
        check(a, b, i, 32);
    }

    private static void check(List<BakedQuad> a, List<BakedQuad> b, int i, int limit) {
        if (a.isEmpty() || a.size() > limit || a.size() != b.size()) throw new AssertionError("quad count " + i);
        for (int j = 0; j < a.size(); j++) {
            var q = a.get(j);
            var other = b.get(j);
            if (!Arrays.equals(q.data(), other.data()) || q.tint() != other.tint() || q.side() != other.side()
                    || !q.sprite().name().equals(other.sprite().name())) throw new AssertionError("cache order " + i);
            for (int offset = 0; offset < 32; offset += 8) {
                for (int axis = 0; axis < 3; axis++) {
                    float p = value(q, offset + axis);
                    if (!(p >= -0.701f && p <= 1.701f)) throw new AssertionError("position " + p + " at " + i);
                    int lowFace = axis == 0 ? 4 : axis == 1 ? 0 : 2;
                    if ((i & 64) == 0 && (((i >> lowFace & 1) != 0 && p < 0.009f)
                            || ((i >> (lowFace + 1) & 1) != 0 && p > 0.991f))) {
                        throw new AssertionError("wall " + i + " at " + p);
                    }
                }
                for (int axis = 4; axis <= 5; axis++) {
                    float uv = value(q, offset + axis);
                    if (!(uv >= 0 && uv <= 1)) throw new AssertionError("UV " + uv);
                }
            }
        }
    }

    // A trunk or branch can continue in either direction along the shared
    // face. Keep the leaf mask constant so the cache must distinguish joins.
    private static void barkChecks(SprigMeshes mesh, SprigMeshes reverse) {
        int[] coordinates = {1, 2, 0}; // Direction pairs DOWN/UP, NORTH/SOUTH, WEST/EAST
        for (var detail : LodGrid.Detail.values()) {
            for (int face = 0; face < 6; face++) {
                int log = 1 << face;
                for (int axis = 0; axis < 3; axis++) {
                    if (axis == face / 2) continue;
                    int leaves = 3 << (2 * axis);
                    for (int i = 0; i < 16; i++) {
                        int side = 2 * (3 - face / 2 - axis) + (i & 1);
                        var corner = Direction.values()[side];
                        var linked = mesh.get(i, -49, 15, log, leaves, false, false, log, 0, 0, log, leaves, corner, detail);
                        // A linear strip stays outside the log if all four corners
                        // clear the same diagonal separating plane.
                        var strip = linked.get(linked.size() - 4);
                        for (int k = 0; k < 32; k += 8) {
                            float normal = value(strip, k + coordinates[face / 2]);
                            float tangent = value(strip, k + coordinates[side / 2]);
                            float along = value(strip, k + coordinates[axis]);
                            if (face % 2 != 0) normal = 1 - normal;
                            if (side % 2 == 0) tangent = 1 - tangent;
                            if (!(Math.abs(normal + tangent - 1.14f) < 0.0001f && (along == 0 || along == 1)
                                    && normal >= -0.251f && tangent <= 1.431f))
                                throw new AssertionError("corner intersects log or adjacent wall");
                        }
                        var samples = new ArrayList<List<BakedQuad>>();
                        for (int mask = 0; mask < 4; mask++) {
                            int joins = mask << (2 * axis);
                            var quads = mesh.get(i, -49, 15, log, leaves, false, false, log, 0, 0, log, joins, null, detail);
                            samples.add(quads);
                            if (linked.size() != quads.size()) throw new AssertionError("extra corner quads");
                            // The final eight quads contain backing, blade and two rim pairs.
                            var backing = quads.get(quads.size() - 8);
                            var blade = quads.get(quads.size() - 6);
                            for (int k = 0; k < 32; k += 8) {
                                float depth = value(backing, k + coordinates[face / 2]);
                                if (face % 2 != 0) depth = 1 - depth;
                                if (!(depth > 0.001f && depth < 0.0625f)) throw new AssertionError("bark clearance");
                            }
                            int offset = coordinates[axis];
                            float a = value(blade, offset), b = value(blade, offset + 8);
                            if ((mask & 1) != 0 && Math.min(a, b) >= 0) throw new AssertionError("missing low join");
                            if ((mask & 2) != 0 && Math.max(a, b) <= 1) throw new AssertionError("missing high join");
                            for (var quad : List.of(backing, blade)) {
                                for (int k = 0; k < 32; k += 8) {
                                    for (int f = 0; f < 6; f++) {
                                        float pos = value(quad, k + coordinates[f / 2]);
                                        float limit = f == face ? 0.0051f : quad == blade && (joins & (1 << f)) != 0
                                                ? 0.116f : 0.0001f;
                                        if ((f % 2 == 0 ? -pos : pos - 1) > limit) throw new AssertionError("unsafe join");
                                    }
                                }
                            }
                        }
                        for (int mask = 3; mask >= 0; mask--) {
                            var again = reverse.get(i, -49, 15, log, leaves, false, false, log, 0, 0, log,
                                    mask << (2 * axis), null, detail);
                            check(samples.get(mask), again, 64);
                        }
                    }
                }
            }
        }
    }

    private static final FoliageConfig.Shape SMALL = new FoliageConfig.Shape(100, 100, 100, 0, 0, 65, 20, 60, 60);

    private static float length(BakedQuad q, int offset) {
        float sum = 0;
        for (int axis = 0; axis < 3; axis++) {
            float delta = value(q, offset + axis) - value(q, axis);
            sum += delta * delta;
        }
        return (float) Math.sqrt(sum);
    }

    private static boolean sameOrientations(List<BakedQuad> a, List<BakedQuad> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i += 2) {
            for (int offset : new int[]{8, 24}) {
                var q = a.get(i);
                var r = b.get(i);
                for (int axis = 0; axis < 3; axis++) {
                    float u = (value(q, offset + axis) - value(q, axis)) / length(q, offset);
                    float v = (value(r, offset + axis) - value(r, axis)) / length(r, offset);
                    if (Math.abs(u - v) > 0.00001f) return false;
                }
            }
        }
        return true;
    }

    private static void smallChecks(SprigMeshes original, SprigMeshes reverse, long[][] totals) {
        var small = original.withShape(SMALL);
        var again = reverse.withShape(SMALL);
        for (var detail : LodGrid.Detail.values()) {
            // East log, vertical joins. Both outside tips must cross the seam.
            var joined = small.get(15, -49, 15, 32, 3, false, false, 32, 0, 0, 32, 3, null, detail);
            boolean low = false, high = false;
            int start = joined.size() - (detail == LodGrid.Detail.FAR ? 6 : 8);
            for (int j = start; j < joined.size() - 4; j += 2) {
                var blade = joined.get(j);
                for (int k : new int[]{0, 8}) {
                    if (Math.abs(value(blade, k) - 1.005f) > 0.0001f) throw new AssertionError("Detached root");
                    low |= value(blade, k + 1) < 0;
                    high |= value(blade, k + 1) > 1;
                }
            }
            if (!low || !high) throw new AssertionError("Detached vertical join");
        }
        for (var detail : LodGrid.Detail.values()) {
            var counts = totals[detail.ordinal()];
            for (int i = 0; i < 512; i++) {
                int mask = i % 63;
                int x = i - 256, y = i % 29 - 60, z = 15;
                var old = original.get(x,y,z,0,mask,false,(mask&1)==0,0,0,0,0,0,null,detail);
                var next = small.get(x,y,z,0,mask,false,(mask&1)==0,0,0,0,0,0,null,detail);
                check(next, again.get(x,y,z,0,mask,false,(mask&1)==0,0,0,0,0,0,null,detail), 0, 44);
                if ((detail == LodGrid.Detail.FAR && next.size() != old.size())
                        || (detail == LodGrid.Detail.FULL && next.size() > old.size() * 1.4))
                    throw new AssertionError("Budget " + detail + " " + old.size() + " -> " + next.size());
                for (var q : next) {
                    float du = Math.abs(value(q, 12) - value(q, 4));
                    float dv = Math.abs(value(q, 29) - value(q, 5));
                    if (!(Math.abs(dv - 0.99f) < 0.00001f
                            && (Math.abs(du - 0.99f) < 0.00001f || Math.abs(du - 0.495f) < 0.00001f)
                            && Math.abs(length(q, 8) / du - length(q, 24) / dv) < 0.0001f))
                        throw new AssertionError("Distorted or cropped spray");
                }
                if (i < 64) {
                    for (int axis = 0; axis < 3; axis++) {
                        var adjacent = small.get(x + (axis == 0 ? 1 : 0), y + (axis == 1 ? 1 : 0),
                                z + (axis == 2 ? 1 : 0), 0, mask, false, (mask & 1) == 0,
                                0, 0, 0, 0, 0, null, detail);
                        if (sameOrientations(next, adjacent)) throw new AssertionError("Repeated adjacent sprays");
                    }
                }
                counts[0]++;
                counts[1] += old.size();
                counts[2] += next.size();
                check(sample(small, i, detail), sample(again, i, detail), i, 46);
            }
        }
    }

    private static SprigMeshes bopMeshes(SprigMeshes.Bop tree, FoliageConfig.Shape shape) throws IOException {
        String id = "bop/" + tree.key + "_";
        return new SprigMeshes(tree.family, load(id + "crown"),
                List.of(load(id + "leaf"), load(id + "fork"), load(id + "fan"), load(id + "spire")),
                List.of(load(id + "branch_80"), load(id + "branch_50"), load(id + "branch_20")), shape, tree);
    }

    private static String branchAt(SprigMeshes mesh, int i, LodGrid.Detail detail) {
        var quads = mesh.get(i - 256, -49, 15, 0, i % 2 == 0 ? 63 : 0, false, true,
                0, 0, 0, 0, 0, null, detail);
        String result = null;
        for (var quad : quads) {
            String id = quad.sprite().name();
            if (!id.contains("_branch_")) continue;
            if (result != null && !result.equals(id)) throw new AssertionError("More than one branch variant");
            result = id;
        }
        return result;
    }

    private static void checkChance(SprigMeshes original, boolean small) {
        String[] previous = new String[512];
        for (int percent : new int[]{0, 20, 37, 100}) {
            var mesh = original.withShape(new FoliageConfig.Shape(100, 100, 100, 0, 0, 65, percent, small ? 60 : 100, small ? 60 : 100));
            int selected = 0;
            for (int i = 0; i < previous.length; i++) {
                String id = branchAt(mesh, i, LodGrid.Detail.FULL);
                if (id != null) selected++;
                if (previous[i] != null && !previous[i].equals(id))
                    throw new AssertionError("Increasing branch chance moved or replaced a twig");
                for (var detail : LodGrid.Detail.values()) {
                    if (!java.util.Objects.equals(id, branchAt(mesh, i, detail)))
                        throw new AssertionError("Branch changed with distance");
                }
                previous[i] = id;
            }
            if (percent == 0 && selected != 0 || percent == 100 && selected != previous.length
                    || Math.abs(100f * selected / previous.length - percent) > 8)
                throw new AssertionError("Branch chance " + percent + "% selected " + selected);
        }
    }

    private static void checkWillow(SprigMeshes mesh) {
        boolean seen = false;
        for (int i = 0; i < 128; i++) {
            var plain = mesh.get(i, 70, 5, 0, 0, false, true, 0, 0, 0, 0, 0, null, LodGrid.Detail.FULL);
            var mossy = mesh.get(i, 70, 5, 0, 0, false, true, 0, 0, 0, 0, 0, null, LodGrid.Detail.FULL, true);
            if (plain.size() != mossy.size()) throw new AssertionError("Moss changed geometry count");
            for (int j = 0; j < plain.size(); j++) {
                var q = plain.get(j);
                if (q.sprite().name().endsWith("willow_fan")) {
                    seen = true;
                    if (q.tint() != 0 || mossy.get(j).tint() != -1) throw new AssertionError("Moss tint collision");
                } else if (q.tint() != mossy.get(j).tint()) throw new AssertionError("Moss on wrong spray");
            }
        }
        if (!seen) throw new AssertionError("Missing willow fan");
    }

    private static void checkBop() throws IOException {
        for (var tree : SprigMeshes.Bop.values()) {
            var original = bopMeshes(tree, DEFAULT);
            var independent = new FoliageConfig.Shape(100, 100, 100, 0, 0, 65, 20, 60, 100);
            var other = bopMeshes(tree, independent);
            sizeChecks(original);
            checkChance(original, true);
            if (tree == SprigMeshes.Bop.WILLOW) checkWillow(original);
            if (original.withShape(independent) != original) throw new AssertionError("Small mode leaked into BOP");
            barkChecks(original, other);
            var counts = new java.util.TreeMap<String, Integer>();
            var used = new java.util.HashSet<String>();
            for (var detail : LodGrid.Detail.values()) {
                for (int i=0; i<1024; i++) check(sample(original, i, detail), sample(other, i, detail), i);
            }
            for (int i=0; i<8192; i++) {
                var quads = original.get(i-4096, 70, 16, 0, 0, false, true,
                        0, 0, 0, 0, 0, null, LodGrid.Detail.FULL);
                String branch = null;
                for (var q : quads) {
                    String id = q.sprite().name();
                    if (!id.startsWith("bop/" + tree.key + "_")) throw new AssertionError(id);
                    used.add(id);
                    boolean wood = id.contains("_branch_");
                    if (wood) {
                        if (branch != null && !branch.equals(id)) throw new AssertionError("Multiple branches");
                        branch = id;
                    }
                    boolean tinted = !wood && switch (tree) {
                        case RAINBOW_BIRCH, PINE, MAHOGANY, PALM, WILLOW -> true;
                        case FLOWERING_OAK -> id.endsWith("_leaf") || id.endsWith("_crown");
                        default -> false;
                    };
                    if (q.tint() != (tinted ? 0 : -1)) throw new AssertionError("Tint " + id);
                }
                if (branch != null) counts.merge(branch, 1, Integer::sum);
            }
            if (used.size() != 8 || counts.size() != 3) throw new AssertionError(used);
            for (int count : counts.values()) {
                if (Math.abs(count / 8192.0 - 0.20 / 3) > 0.012) throw new AssertionError(counts);
            }
            System.out.println("BOP branch counts / 8192 " + counts);
        }
    }

    private static void sizeChecks(SprigMeshes original) {
        for (int size = LeafSize.MIN; size < LeafSize.NORMAL; size += LeafSize.STEP) {
            var both = new FoliageConfig.Shape(100, 100, 100, 0, 0, 65, 20, size, size);
            var independent = new FoliageConfig.Shape(100, 100, 100, 0, 0, 65, 20,
                    original.bop == null ? size : 100, original.bop == null ? 100 : size);
            var mesh = original.withShape(both);
            var again = original.withShape(independent);
            if (mesh == original || mesh.withShape(independent) != mesh) throw new AssertionError("Size scope");
            for (var detail : LodGrid.Detail.values()) {
                for (int i = 0; i < 128; i++) {
                    check(sample(mesh, i, detail), sample(again, i, detail), i, 46);
                    var mask = i % 63;
                    var next = mesh.get(i,-49,15,0,mask,false,true,0,0,0,0,0,null,detail);
                    var old = original.get(i,-49,15,0,mask,false,true,0,0,0,0,0,null,detail);
                    if ((detail == LodGrid.Detail.FULL && next.size() > old.size() * 1.4)
                            || detail == LodGrid.Detail.FAR && next.size() != old.size())
                        throw new AssertionError("Size budget " + size + " " + detail);
                }
            }
        }
    }

    private static void menuChecks() {
        for (int i = -10; i <= 120; i++) {
            int size = LeafSize.snap(i);
            if (size < 50 || size > 100 || size % 10 != 0 || size != LeafSize.snap(size)
                    || (i < 50 && size != 50) || (i >= 50 && i <= 100 && Math.abs(size - i) > 5)) throw new AssertionError("Size snapping");
        }
        for (int width = 304; width <= 404; width++) {
            for (int n = 1; n <= 3; n++) {
                var row = new CompatibilityRow(width, n);
                for (int i = 0; i < n; i++) {
                    if (Math.abs(row.span(i) - row.span(0)) > 1 || row.start(0) != 0
                            || row.start(n-1) + row.span(n-1) != width
                            || i > 0 && row.start(i) - row.start(i-1) - row.span(i-1) != 6)
                        throw new AssertionError("Compatibility row");
                }
            }
        }
    }

    private static void fingerprint(java.io.DataOutputStream stream, List<BakedQuad> quads) throws IOException {
        stream.writeInt(quads.size());
        for (var q : quads) {
            stream.writeUTF(q.sprite().name());
            stream.writeInt(q.tint());
            stream.writeInt(q.side().ordinal());
            stream.writeBoolean(q.shade());
            for (int word : q.data()) stream.writeInt(word);
        }
    }

    public static void main(String[] args) throws IOException {
        menuChecks();
        var smallCrc = new java.util.zip.CRC32();
        var smallStream = new java.io.DataOutputStream(new java.util.zip.CheckedOutputStream(
                java.io.OutputStream.nullOutputStream(), smallCrc));
        WindChecks.run();
        checkBop();
        long[][] totals = new long[3][3];
        // Fingerprint the original ordered streams, including sprite, tint, face and every vertex word.
        var crc = new java.util.zip.CRC32();
        var stream = new java.io.DataOutputStream(new java.util.zip.CheckedOutputStream(
                java.io.OutputStream.nullOutputStream(), crc));
        for (var style : SprigMeshes.Style.values()) {
            var forward = meshes(style);
            var reverse = meshes(style);
            checkChance(forward, false);
            checkChance(reverse, true);
            barkChecks(forward, reverse);
            smallChecks(forward, reverse, totals);
            sizeChecks(forward);
            var reduced = forward.withShape(SMALL);
            var details = LodGrid.Detail.values();
            var samples = new ArrayList<List<BakedQuad>>();
            for (var detail : details) {
                for (int i = 0; i < 1024; i++) samples.add(sample(forward, i, detail));
                var enclosed = forward.get(0, 0, 0, 0, 63, false, false, 0, 0, 0, 0, 0, null, detail);
                if (enclosed.size() != (detail == LodGrid.Detail.FAR ? 4 : 8)) throw new AssertionError(style);
            }
            // Include distance changes in the reversed traversal to catch flat/full key collisions.
            for (int n = samples.size() - 1; n >= 0; n--) {
                int i = n % 1024;
                fingerprint(stream, samples.get(n));
                fingerprint(smallStream, sample(reduced, i, details[n / 1024]));
                check(samples.get(n), sample(reverse, i, details[n / 1024]), i);
            }
        }
        if (smallCrc.getValue() != 1512944862L) throw new AssertionError("60% quad stream changed");
        if (crc.getValue() != 2442765793L) throw new AssertionError("Legacy quad stream changed");
        for (var detail : LodGrid.Detail.values()) {
            var c = totals[detail.ordinal()];
            System.out.printf(Locale.ROOT, "%s n=%d old=%.4f small=%.4f%n", detail, c[0],
                    (double) c[1] / c[0], (double) c[2] / c[0]);
        }
        var oak = meshes(SprigMeshes.Style.OAK);
        panel(oak, new File(args[0]));
        panel(oak.withShape(SMALL), new File(new File(args[0]).getParentFile(), "small.png"));
    }

    // Orthographic underside mask. Sample the shipped cutouts without lighting, mipmaps or GPU state.
    private static void panel(SprigMeshes mesh, File output) throws IOException {
        var image = new BufferedImage(1080, 660, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        graphics.setColor(java.awt.Color.WHITE);
        graphics.fillRect(0, 0, 1080, 660);
        graphics.dispose();
        for (int z = 13; z <= 18; z++) {
            for (int x = 11; x <= 20; x++) {
                int leaves = (x > 11 ? 16 : 0) | (x < 20 ? 32 : 0) | (z > 13 ? 4 : 0) | (z < 18 ? 8 : 0);
                var quads = mesh.get(x, -31, z, 0, leaves, false, true, 0, 0, 0, 0, 0, null, LodGrid.Detail.FULL);
                for (var quad : quads) raster(image, quad, x - 16, z - 16);
            }
        }
        output.getParentFile().mkdirs();
        ImageIO.write(image, "png", output);
    }

    private static void raster(BufferedImage image, BakedQuad q, int x, int z) {
        double scale = 330 * 1.2571725 / 7;
        double ox = 540 + (x + value(q, 0)) * scale, oy = 330 + (z + value(q, 2)) * scale;
        double ax = (value(q, 8) - value(q, 0)) * scale, ay = (value(q, 10) - value(q, 2)) * scale;
        double bx = (value(q, 24) - value(q, 0)) * scale, by = (value(q, 26) - value(q, 2)) * scale;
        double det = ax * by - ay * bx;
        if (Math.abs(det) < 1e-7) return;
        int left = (int) (ox + Math.min(0, ax) + Math.min(0, bx));
        int top = (int) (oy + Math.min(0, ay) + Math.min(0, by));
        for (int py = top; py <= top + Math.abs(ay) + Math.abs(by) + 1; py++) {
            for (int px = left; px <= left + Math.abs(ax) + Math.abs(bx) + 1; px++) {
                double dx = px + 0.5 - ox, dy = py + 0.5 - oy;
                double a = (dx * by - dy * bx) / det, b = (dy * ax - dx * ay) / det;
                if (a < 0 || a > 1 || b < 0 || b > 1) continue;
                int u = (int) (64 * (value(q, 4) + a * (value(q, 12) - value(q, 4))));
                int v = (int) (64 * (value(q, 5) + b * (value(q, 29) - value(q, 5))));
                if (!QuadLayout.transparent(q.sprite(), u, v)) image.setRGB(px, py, 0);
            }
        }
    }
}
