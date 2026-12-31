package dev.foliagereborn;

import com.google.common.cache.CacheBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Atlas-local folds. Cache by wall mask, panel slot, variant and shade band. */
final class SprigMeshes {
    enum Style {
        OAK(0), BIRCH(0x9c5b4a2ef1758bd1L), SPRUCE(0x58ab30fd7c2169e3L),
        JUNGLE(0x276ab954913f35e1L), ACACIA(0xa7924186c5d38a2bL),
        DARK_OAK(0xcb21789175a40bd3L), MANGROVE(0x46c985fe1305b8adL),
        CHERRY(0x82de3bbb4c9e5f71L), AZALEA(0x5421a178781db107L),
        FLOWERING_AZALEA(0xdd8c271d215902b1L);

        final long salt;

        Style(long salt) {
            this.salt = salt;
        }
    }

    // Optional species share an existing fold family, never its textures or cache.
    enum Bop {
        ORIGIN(Style.OAK, 0xa002adc3f58d7b19L),
        FLOWERING_OAK(Style.OAK, 0xb1963d51771590f1L),
        CYPRESS(Style.SPRUCE, 0xc7b347809c476fa5L),
        SNOWBLOSSOM(Style.CHERRY, 0xd08a9d9ce1508732L),
        RAINBOW_BIRCH(Style.BIRCH, 0xe9929e1c4ea5a221L),
        FIR(Style.SPRUCE, 0xff7b2552e3a1d746L),
        PINE(Style.SPRUCE, 0x7c249d5a1e536183L),
        RED_MAPLE(Style.OAK, 0xb7af64d9a29d1683L),
        ORANGE_MAPLE(Style.OAK, 0x10a84f539bef6725L),
        YELLOW_MAPLE(Style.OAK, 0x944a2c5be80375dfL),
        REDWOOD(Style.SPRUCE, 0x67d384e9b8a2605bL),
        MAHOGANY(Style.JUNGLE, 0x25bfa773e0589cb4L),
        JACARANDA(Style.CHERRY, 0x7bcb8402afb17539L),
        PALM(Style.JUNGLE, 0xcbea57d62f4c9301L),
        WILLOW(Style.MANGROVE, 0xdfe29b184ac7f501L),
        DEAD(Style.BIRCH, 0x64e283dce91b7a05L),
        MAGIC(Style.OAK, 0x1ea4b9756cf08d2bL),
        UMBRAN(Style.DARK_OAK, 0x8a425c119e67bd03L),
        HELLBARK(Style.ACACIA, 0xe3ab7dc09f164258L),
        EMPYREAL(Style.CHERRY, 0x38c649d2f517ab0eL),
        NULL(Style.OAK, 0x976f0dc83ea254b1L),
        PINK_MAPLE(Style.OAK, 0x6dc7dbf22019a5ceL),
        MAGENTA_MAPLE(Style.OAK, 0x3f259b612b0ecad7L),
        PURPLE_MAPLE(Style.OAK, 0xc84f0a37b652d19eL);

        final Style family;
        final long salt;
        final String key = name().toLowerCase(java.util.Locale.ROOT);

        Bop(Style family, long salt) {
            this.family = family;
            this.salt = salt;
        }
    }

    // Each immutable mesh owns its panel cache, so the size needs no packed key bits.
    private final float cardScale;
    private final float supportScale;
    // The old corner already contains two independent cards. Budget per original
    // card, counting both windings and charging a second pair for each fold.
    static final float FULL_MULTIPLIER = 1.5f;
    static final float MEDIUM_MULTIPLIER = 1.5f;
    private static final int VARIANTS = 16;
    static final int CORNER_PROFILES = 32;
    private static final int DOWN = 1 << Direction.DOWN.ordinal();
    private static final int UP = 1 << Direction.UP.ordinal();
    private static final int CORE = 4;
    private static final int DROOP = 6;
    private static final int SPRAY = 7;
    private static final int SNOW = 8;
    private static final int FRINGE = 9;
    private static final int LOG_START = 10;
    private static final int DRAPE_START = LOG_START + 6;
    private static final int RIM_START = DRAPE_START + 4;
    private static final int LOWER_SEAM = RIM_START + 6;
    private static final int UPPER_SEAM = LOWER_SEAM + 1;
    private static final boolean FACE_NORMALS = Boolean.getBoolean("foliagereborn.faceNormals");
    private static final boolean CANOPY_NORMALS = !FACE_NORMALS && Boolean.getBoolean("foliagereborn.canopyNormals");
    private static final float SHALLOW = 0.205f;
    private static final float OUTER_FOLD = Boolean.getBoolean("foliagereborn.shallowFold")
            ? SHALLOW : (float) Math.toRadians(25);
    private static final Direction[] FACES = Direction.values();
    private final Style style;
    final Bop bop;
    private final TextureAtlasSprite crown;
    // Nine horizontal exposure directions at most, including the balanced case.
    // The optional field estimates the local canopy axis from existing neighbor reads.
    private record Lighting(int shade, int x, int z, int petal, boolean mossy) {
        static Lighting of(int leafMask, int logs, boolean mossy) {
            int x = 0, z = 0;
            if (CANOPY_NORMALS) {
                for (var side : FACES) {
                    if (((leafMask | logs) & (1 << side.ordinal())) != 0) {
                        x -= side.getStepX();
                        z -= side.getStepZ();
                    }
                }
            }
            return new Lighting(Integer.bitCount(leafMask) / 2, x, z, 0, mossy);
        }

        int key() {
            return ((x + 1) * 3 + z + 1) * 4 + shade;
        }

        float brightness(long seed) {
            return (1 + jitter(seed, 8, 0.025f)) * (1 - 0.035f * shade);
        }
    }

    private record Root(float u0, float u1, float base, float tip) {
        Root withFringe() {
            float end = tip < base ? 0.08f : 15.92f;
            float half = Math.max(6.4f, Math.abs(end - base) / 2);
            return new Root(8 - half, 8 + half, base, end);
        }
    }

    private final Root root;
    private final Root fringe;
    private final Root backingUV;
    private final List<TextureAtlasSprite> outer;
    private final List<TextureAtlasSprite> branches;
    private static final int BRANCH_START = 8;
    private final float branchChance;
    // Bound the cross product of shape, texture and uncommon wall masks per atlas and species.
    private final ConcurrentMap<Long, List<BakedQuad>> panels = CacheBuilder.newBuilder()
            .maximumSize(16384).<Long, List<BakedQuad>>build().asMap();
    private final List<BakedQuad> preview;

    private final FoliageConfig.Shape shape;

    SprigMeshes withShape(FoliageConfig.Shape updated) {
        updated = forSpecies(bop, updated);
        return shape.equals(updated) ? this : new SprigMeshes(style, crown, outer, branches, updated, bop);
    }

    private static FoliageConfig.Shape forSpecies(Bop bop, FoliageConfig.Shape shape) {
        if (shape.leafSize() == shape.bopSize()) return shape;
        int size = bop == null ? shape.leafSize() : shape.bopSize();
        return new FoliageConfig.Shape(shape.density(), shape.clustering(), shape.size(),
                shape.rotation(), shape.tilt(), shape.branches(), shape.branchChance(), size, size);
    }

    SprigMeshes(Style style, TextureAtlasSprite crown, List<TextureAtlasSprite> outer, FoliageConfig.Shape shape) {
        this(style, crown, outer, List.of(), shape);
    }

    SprigMeshes(Style style, TextureAtlasSprite crown, List<TextureAtlasSprite> outer,
                List<TextureAtlasSprite> branches, FoliageConfig.Shape shape) {
        this(style, crown, outer, branches, shape, null);
    }

    SprigMeshes(Style style, TextureAtlasSprite crown, List<TextureAtlasSprite> outer,
                List<TextureAtlasSprite> branches, FoliageConfig.Shape shape, Bop bop) {
        this.bop = bop;
        this.shape = forSpecies(bop, shape);
        cardScale = this.shape.leafSize() / 100f;
        // Keep the tested minimum reach at trunk joins, drapes and snow supports.
        supportScale = Math.max(LeafSize.LEGACY_SMALL / 100f, cardScale);
        branchChance = this.shape.branchChance() / 100f;
        this.branches = List.copyOf(branches);
        this.style = style;
        this.outer = List.copyOf(outer);
        this.crown = crown;
        root = findRoot(crown);
        fringe = root.withFringe();
        backingUV = findBacking(crown);
        preview = get(0, 0, 0, 0, 0, false, true, 0, 0, 0, 0, 0, null, LodGrid.Detail.FULL);
    }

    List<BakedQuad> preview() {
        return preview;
    }

    boolean coniferTip() {
        return bop != null && style == Style.SPRUCE;
    }

    List<BakedQuad> get(int x, int y, int z, int walls, int leafMask, boolean snowAbove,
                        boolean openBelow, int logs, int drapes, int edges, int bark, int joins,
                        Direction corner, LodGrid.Detail detail) {
        return get(x, y, z, walls, leafMask, snowAbove, openBelow, logs, drapes, edges, bark,
                joins, corner, detail, false);
    }

    List<BakedQuad> get(int x, int y, int z, int walls, int leafMask, boolean snowAbove,
                        boolean openBelow, int logs, int drapes, int edges, int bark, int joins,
                        Direction corner, LodGrid.Detail detail, boolean mossy) {
        long position = positionKey(x, y, z) ^ (bop == null ? style.salt : bop.salt);
        // Opposite parity for all six face neighbours, including negative coordinates.
        int layout = cardScale < 1 ? 2 * (1 + detail.ordinal()) + ((x ^ y ^ z) & 1) : 0;
        int snowVariant = variant(position, SNOW);
        if (snowAbove && snowVariant < 6) walls |= UP;
        var lighting = Lighting.of(leafMask, logs, mossy);
        boolean enclosed = leafMask == 63;
        var result = new ArrayList<BakedQuad>(enclosed ? 8 : 32);
        // Use decoration slots first. At junctions with three or more logs,
        // trade corner slots for contacts, retaining both cores and the snow fold.
        int contacts = Integer.bitCount(logs);
        int reserved = contacts + (snowAbove ? 1 : 0);
        int start = enclosed ? CORE : Math.max(0, reserved - 2);
        float patch = enclosed ? 0 : noise(x, y, z);
        int occupied = leafMask | walls;
        // Keep isolated blocks, log junctions and snow supports in their original envelope.
        int air = leafMask == 0 || logs != 0 || snowAbove ? 0 : 63 & ~occupied;
        // A single layer needs its full footprint on both sides. Blossom
        // clusters have shorter lobes and can still vary in height.
        if (style != Style.CHERRY && (air & (UP | DOWN)) == (UP | DOWN)) air = 0;
        float contour = air == 0 ? 0 : noise(x + 29, y - 13, z + 7);
        int openX = blocked(occupied, Direction.WEST) - blocked(occupied, Direction.EAST);
        int openZ = blocked(occupied, Direction.NORTH) - blocked(occupied, Direction.SOUTH);
        int phase = (int) (sample(position, 24) * 4);
        // One roll per block. Prefer a regular corner, never replace a log joint or snow support.
        int branch = -1;
        int branchType = -1;
        // Only move the threshold. A higher percentage keeps existing twigs and their variants.
        if (!branches.isEmpty() && sample(position, 121) < branchChance) {
            branchType = (int) (sample(position, 123) * branches.size());
            int first = (int) (sample(position, 122) * CORE);
            branch = CORE;
            for (int i = 0; i < CORE; i++) {
                int slot = (first + i) % CORE;
                if (slot >= start && (drapes & (1 << (Direction.NORTH.ordinal() + slot))) == 0) {
                    branch = slot;
                    break;
                }
            }
        }
        // All levels sample the same slots and variants. Distant ordinary
        // panels use one double-sided plane instead of two folded wings.
        for (int slot = start; slot < DROOP; slot++) {
            int side = Direction.NORTH.ordinal() + slot;
            if (slot == branch) {
                int profile = slot < CORE ? cornerProfile(position, slot, phase, patch, openX, openZ) : variant(position, slot);
                int texture = BRANCH_START + branchType;
                append(result, panel(slot, profile, walls, lighting, layout, detail == LodGrid.Detail.FAR, texture,
                        slot < CORE ? exposure(position, slot, profile, air, contour) : 0));
            } else if (slot < CORE && (drapes & (1 << side)) != 0) {
                append(result, panel(DRAPE_START + slot, variant(position, slot), 0, lighting, layout, false));
            } else if (slot < CORE) {
                int profile = cornerProfile(position, slot, phase, patch, openX, openZ);
                append(result, outerPanel(position, slot, profile, walls, lighting, layout, detail == LodGrid.Detail.FAR,
                        exposure(position, slot, profile, air, contour)));
            } else {
                append(result, panel(slot, variant(position, slot), walls, lighting, layout, detail == LodGrid.Detail.FAR));
            }
        }
        if (!enclosed) {
            for (int bits = logs; bits != 0; bits &= bits - 1) {
                int face = Integer.numberOfTrailingZeros(bits);
                int profile = variant(position, LOG_START + face);
                // LOG slots reuse the six wall bits. The face bit selects bark
                // instead of end grain, perpendicular bits mark safe joins.
                int contact = (bark & (1 << face)) == 0 ? 0 : (1 << face) | joins;
                // Adjacent overlapping roots must never be coplanar, even if
                // the hash selects identical profiles on both sides.
                int rootProfile = joins == 0 ? profile : (profile & ~2) | (((x ^ y ^ z) & 1) << 1);
                append(result, panel(LOG_START + face, rootProfile, contact, lighting, layout, cardScale < 1 && detail == LodGrid.Detail.FAR));
                // Snow and additional contacts have priority over the rim.
                if (contacts == 1 && !snowAbove) {
                    // Rim slots use wall bits for air edges and texture bits for
                    // an optional covered corner (0 = none, 1..6 = direction).
                    append(result, panel(RIM_START + face, profile, edges, lighting, layout, false,
                            corner == null ? 0 : corner.ordinal() + 1, 0));
                }
            }
            if (detail == LodGrid.Detail.FULL && contacts == 0) {
                float skip = 0.10f + 0.10f * patch;
                if (shape.density() != 100) skip = Math.max(0, 1 - (1 - skip) * shape.density() / 100f);
                // Thin only optional sprays. Keep the two cores, corner folds and attachment points.
                if (branchType == 0) skip = 1 - (1 - skip) * 0.50f;
                if (branchType == 1) skip = 1 - (1 - skip) * 0.75f;
                if (sample(position, 10) >= skip) {
                    int slot = openBelow && sample(position, 13) < 0.25f + 0.5f * patch ? FRINGE : DROOP;
                    if ((leafMask & ~walls & (1 << Direction.DOWN.ordinal())) != 0) slot = LOWER_SEAM;
                    append(result, outerPanel(position, slot, variant(position, DROOP), walls, lighting, layout, false,
                            exposure(position, slot, 0, air, contour)));
                }
                if (!snowAbove && sample(position, 11) >= skip) {
                    int slot = (leafMask & ~walls & UP) != 0 ? UPPER_SEAM : SPRAY;
                    append(result, outerPanel(position, slot, variant(position, SPRAY), walls, lighting, layout, false,
                            exposure(position, slot, 0, air, contour)));
                }
            }
            if (snowAbove) {
                append(result, panel(SNOW, snowVariant, walls & ~UP, lighting, layout, false));
            }
        }
        return List.copyOf(result);
    }

    // ArrayList.addAll would allocate a temporary array for every 2–4 quads.
    private static void append(List<BakedQuad> output, List<BakedQuad> panel) {
        for (int i = 0; i < panel.size(); i++) output.add(panel.get(i));
    }

    // Pack signed Minecraft coordinates, then avalanche each salt independently.
    private static long positionKey(int x, int y, int z) {
        return ((long) x & 0x3ffffffL) << 38 | ((long) z & 0x3ffffffL) << 12 | (y & 4095);
    }

    private static float sample(long seed, int salt) {
        long value = seed + 0x9e3779b97f4a7c15L * (salt + 1);
        value = (value ^ value >>> 30) * 0xbf58476d1ce4e5b9L;
        value = (value ^ value >>> 27) * 0x94d049bb133111ebL;
        return ((value ^ value >>> 31) >>> 40) * 0x1.0p-24f;
    }

    private static int variant(long position, int slot) {
        return (int) (sample(position, slot) * VARIANTS);
    }

    // Trilinear value noise on a four-block lattice, including at negative coordinates.
    private static float noise(int x, int y, int z) {
        float value = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = (i >> 1) & 1, dz = i >> 2;
            long key = positionKey((x >> 2) + dx, (y >> 2) + dy, (z >> 2) + dz);
            float wx = dx == 0 ? 4 - (x & 3) : x & 3;
            float wy = dy == 0 ? 4 - (y & 3) : y & 3;
            float wz = dz == 0 ? 4 - (z & 3) : z & 3;
            value += wx * wy * wz * sample(key, 12);
        }
        return value / 64;
    }

    private static int blocked(int mask, Direction side) {
        return (mask >>> side.ordinal()) & 1;
    }

    private static int cornerProfile(long position, int slot, int phase, float patch, int openX, int openZ) {
        // Shuffle the heights as a group so the four corners cannot all rise or sink.
        int rank = slot ^ phase;
        int height = (int) (0.70f * rank + 0.65f * sample(position, slot) + 1.20f * patch);
        // Project the exposed side onto the tangent at this corner. Bias the
        // turn without making all branches on one side point the same way.
        int sx = (slot & 1) == 0 ? -1 : 1;
        int sz = (slot & 2) == 0 ? -1 : 1;
        int turn = sample(position, 28 + slot) < 0.5f + 0.18f * (openX * sz - openZ * sx) ? 1 : 0;
        int shape = (int) (sample(position, 36 + slot) * 4);
        return height << 3 | shape << 1 | turn;
    }

    // Three local axes pointing out of this corner and four displacement bands.
    // Nearby sprays share a broad contour, with independent variation at the tips.
    private static int exposure(long position, int slot, int profile, int air, float contour) {
        if (air == 0) return 0;
        if (slot == LOWER_SEAM || slot == UPPER_SEAM) {
            // Reuse the low bits for the face of an exposed vertical stack.
            int sides = air & ~(UP | DOWN);
            if (sides == 0) return 0;
            int pick = (int) (sample(position, 64 + slot) * Integer.bitCount(sides));
            for (int i = 0; i < pick; i++) sides &= sides - 1;
            return Integer.numberOfTrailingZeros(sides);
        }
        int axes = 0;
        if (slot < CORE) {
            axes = blocked(air, (slot & 1) == 0 ? Direction.WEST : Direction.EAST)
                    | blocked(air, (slot & 2) == 0 ? Direction.NORTH : Direction.SOUTH) << 1
                    | blocked(air, profile < 16 ? Direction.DOWN : Direction.UP) << 2;
        } else if (slot == SPRAY && (air & UP) != 0) {
            axes = 4;
        }
        if (axes == 0) return 0;
        float bias = (contour - 0.5f) * 5 + jitter(position, 64 + slot, 1.1f);
        int band = Math.max(0, Math.min(3, (int) (2 + bias)));
        return axes | band << 3;
    }

    private List<BakedQuad> outerPanel(long position, int slot, int variant, int walls, Lighting lighting, int layout, boolean flat,
                                       int exposure) {
        // Position salts are independent of the profile, including after a detail change.
        // Reserve one sixteenth for the denser cutout, as in the original outer mix.
        float pick = sample(position, 48 + slot) * 16;
        int texture = pick >= 15 ? outer.size() : (int) (pick * outer.size() / 15);
        if (style == Style.CHERRY && outer.size() == 7) {
            // Keep the original cherry blossom slider separate from the rare branch roll.
            float fraction = sample(position, 88 + slot);
            texture = fraction * 100 < shape.branches() ? 4 + (int) (pick * 3 / 16)
                    : (int) (pick * 4 / 16);
        }
        return panel(slot, variant, walls, lighting, layout, flat, texture, exposure);
    }

    private List<BakedQuad> panel(int slot, int variant, int walls, Lighting lighting, int layout, boolean flat) {
        return panel(slot, variant, walls, lighting, layout, flat, 0, 0);
    }

    private List<BakedQuad> panel(int slot, int variant, int walls, Lighting lighting, int layout, boolean flat, int texture,
                                  int exposure) {
        // Exposure (5), flat (1), lighting (6), walls (6), texture (4), slot (5), profile (5).
        int key = exposure << 27 | (flat ? 1 << 26 : 0) | lighting.key() << 20 | walls << 14
                | texture << 10 | slot << 5 | variant;
        // Bits 0..31 above remain unchanged. Bit 32 = coordinate parity,
        // 33..34 = 0 legacy / 1 full / 2 medium / 3 far. Bit 35 = mossy willow.
        long cacheKey = Integer.toUnsignedLong(key) | ((long) layout << 32);
        if (lighting.mossy) cacheKey |= 1L << 35;
        var cached = panels.get(cacheKey);
        if (cached != null) return cached;
        // Preserve the 16-profile seeds for cores, contacts, snow and spruce drapes.
        int seed = slot < CORE ? slot * CORNER_PROFILES + variant : slot * VARIANTS + variant;
        return panels.computeIfAbsent(cacheKey, ignored -> bake(seed, slot, variant, walls, lighting, layout, flat, texture, exposure));
    }

    private static float jitter(long seed, int salt, float radius) {
        return (2 * sample(seed, salt) - 1) * radius;
    }

    private List<BakedQuad> bake(long seed, int slot, int variant, int walls, Lighting lighting, int layout, boolean flat,
                                 int texture, int exposure) {
        boolean seam = slot == LOWER_SEAM || slot == UPPER_SEAM;
        if (!seam && slot >= LOG_START) {
            if (slot >= RIM_START) return anchor(seed, FACES[slot - RIM_START], lighting, true, walls,
                    texture == 0 ? null : FACES[texture - 1]);
            if (slot >= DRAPE_START) return drape(seed, FACES[Direction.NORTH.ordinal() + slot - DRAPE_START], lighting, layout);
            if (walls != 0) return barkContact(seed, FACES[slot - LOG_START], lighting, walls & ~(1 << (slot - LOG_START)), flat);
            return anchor(seed, FACES[slot - LOG_START], lighting, false, 0, null);
        }
        float scale = 0.8f + 0.5f * sample(seed, 0);
        float yaw = 6.283185f * sample(seed, 1);
        // Interleave shallow, diagonal and steep ridges.
        float band = ((variant * 7 + slot * 3) & 15) / 15f;
        float tilt = 0.14f + 0.55f * band;
        var center = new Vector3f(0.5f);
        float radius = 0.44f;
        boolean core = slot == CORE || slot == CORE + 1;
        boolean hanging = slot == CORE || slot == DROOP || slot == FRINGE
                || (slot < CORE && sample(seed, 11) < 0.5f);
        if (slot < CORE) {
            // Let spreading folds reach the four-block junction. The hanging
            // folds start closer to the center and already slope outwards.
            float reach = hanging ? 0.33f : 0.40f;
            float sweep = ((variant & 1) == 0 ? -1 : 1) * (0.42f + jitter(seed, 1, 0.37f));
            var offset = new Vector3f(((slot & 1) == 0 ? -reach : reach) + jitter(seed, 3, 0.15f),
                    ((variant >>> 3) - 1.5f) * 0.19f + jitter(seed, 5, 0.095f),
                    ((slot & 2) == 0 ? -reach : reach) + jitter(seed, 4, 0.15f));
            offset.rotateY(sweep * 0.36f);
            center.add(offset);
            radius = 0.47f;
            if (hanging) {
                // Point the upper end back into the canopy so the tip has a visible root.
                yaw = (float) Math.atan2(offset.x, offset.z) + sweep;
                tilt = 0.32f + 0.48f * band;
            } else {
                // Simultaneous outward jitter on both axes can leave a small
                // spray visibly detached. Keep its root inside the core folds.
                if (offset.lengthSquared() > 0.53f * 0.53f) {
                    center.set(0.5f).add(offset.normalize(0.53f));
                }
                if (style == Style.SPRUCE) yaw = (float) Math.atan2(offset.x, offset.z) + sweep;
                radius = 0.49f;
            }
        } else if (core) {
            radius = 0.61f;
            center.add(jitter(seed, 3, 0.11f), jitter(seed, 4, 0.13f), jitter(seed, 5, 0.11f));
        } else if (seam) {
            // Use the existing decoration budget across shared horizontal
            // boundaries. Stagger both height and depth along each row.
            center.set(0.5f + jitter(seed, 3, 0.33f),
                    (slot == LOWER_SEAM ? 0.02f : 1.02f) + jitter(seed, 4, 0.15f),
                    0.5f + jitter(seed, 5, 0.33f));
            radius = 0.43f;
            tilt = 0.78f + 0.65f * band;
        } else if (slot == SPRAY) {
            center.add(jitter(seed, 3, 0.31f), 0.25f + jitter(seed, 4, 0.17f), jitter(seed, 5, 0.31f));
        } else if (slot == SNOW) {
            center.y = variant < 6 ? 1.065f : 1.1f + jitter(seed, 3, 0.03f);
            tilt = variant < 6 ? 0.035f : 0.34f + jitter(seed, 2, 0.07f);
            radius = 0.84f;
        } else {
            radius = 0.38f;
            center.set(0.5f + jitter(seed, 3, 0.34f), 0.11f + jitter(seed, 4, 0.16f),
                    0.5f + jitter(seed, 5, 0.34f));
            if (slot == FRINGE) center.y -= 0.17f;
        }
        if (hanging) tilt = (float) (Math.PI / 2) - tilt;
        boolean flipV = sample(seed, 10) < 0.5f;
        // The two cores and the snow fold are shared by every species.
        // Positive tilt lowers the tip when the sprite stem is at the bottom.
        if (!core && slot != SNOW && !seam) {
            switch (style) {
                case OAK -> { }
                case AZALEA, FLOWERING_AZALEA -> {
                    radius *= 0.98f;
                    flipV = false;
                    tilt = hanging ? 0.54f + 0.44f * band : -0.10f - 0.32f * band;
                }
                case BIRCH -> {
                    radius *= 0.97f;
                    if (hanging) flipV = false;
                    else {
                        tilt = -tilt;
                        center.y += 0.045f;
                    }
                }
                case SPRUCE -> {
                    flipV = false;
                    if (slot < CORE) {
                        tilt = (hanging ? 0.58f : 0.17f) + 0.54f * band;
                    } else if (slot == SPRAY) {
                        tilt = 0.28f + 0.30f * band;
                    }
                }
                case JUNGLE -> {
                    // Wide tropical fans alternate with trailing fronds.
                    flipV = false;
                    radius *= 1.07f;
                    tilt = hanging ? 0.82f + 0.46f * band : 0.18f + 0.49f * band;
                }
                case ACACIA -> {
                    // Spread fine sprays into a shallow umbrella.
                    center.y = 0.5f + (center.y - 0.5f) * 0.72f;
                    tilt = hanging ? 0.38f + 0.36f * band : -0.08f - 0.28f * band;
                    radius *= 0.98f;
                }
                case DARK_OAK -> {
                    radius *= 1.06f;
                    center.y -= 0.035f;
                    tilt = hanging ? 0.68f + 0.44f * band : 0.26f + 0.34f * band;
                }
                case MANGROVE -> {
                    // Keep the roots high and trail the lowest sprays.
                    flipV = false;
                    tilt = hanging ? 1.01f + 0.37f * band : 0.36f + 0.44f * band;
                    if (slot == FRINGE) center.y -= 0.07f;
                }
                case CHERRY -> {
                    // Lift the upper blossoms over shorter hanging clusters.
                    radius *= 0.96f;
                    tilt = hanging ? 0.65f + 0.42f * band : -0.16f - 0.38f * band;
                }
            }
        }
        // Adjust only the exposed sprays for each BOP silhouette.
        // Leave the seam, trunk and snow geometry on the stable path.
        if (bop != null && !core && slot != SNOW && !seam) {
            flipV = false;
            switch (bop) {
                case ORIGIN -> tilt = hanging ? 0.60f + 0.38f * band : 0.09f + 0.37f * band;
                case FLOWERING_OAK -> tilt = hanging ? 0.62f + 0.47f * band : -0.12f - 0.27f * band;
                case CYPRESS -> {
                    radius *= 0.96f;
                    tilt = hanging ? 0.90f + 0.37f * band : -0.72f - 0.48f * band;
                }
                case FIR -> tilt = hanging ? 0.60f + 0.41f * band : 0.17f + 0.19f * band;
                case PINE -> {
                    radius *= 1.04f;
                    tilt = hanging ? 0.71f + 0.42f * band : -0.05f - 0.38f * band;
                }
                case RED_MAPLE, ORANGE_MAPLE, YELLOW_MAPLE, PINK_MAPLE, MAGENTA_MAPLE, PURPLE_MAPLE ->
                        tilt = hanging ? 0.61f + 0.43f * band : -0.24f + 0.53f * band;
                case REDWOOD -> {
                    radius *= 0.97f;
                    tilt = hanging ? 0.78f + 0.39f * band : 0.24f + 0.33f * band;
                }
                case MAHOGANY -> tilt = hanging ? 0.63f + 0.42f * band : 0.06f + 0.33f * band;
                case JACARANDA -> tilt = hanging ? 0.70f + 0.54f * band : -0.54f + 0.85f * band;
                case PALM -> {
                    // Raised upper fronds and a skirt of trailing lower blades.
                    tilt = hanging ? 1.02f + 0.36f * band : -0.22f + 0.82f * band;
                    if (slot == FRINGE) center.y -= 0.06f;
                }
                case WILLOW -> {
                    tilt = hanging ? 1.19f + 0.32f * band : 0.54f + 0.49f * band;
                    if (hanging) center.y -= 0.06f;
                }
                case DEAD -> {
                    radius *= 0.94f;
                    tilt = hanging ? 0.86f + 0.36f * band : -0.24f + 0.64f * band;
                }
                case MAGIC -> tilt = hanging ? 0.55f + 0.48f * band : -0.20f - 0.44f * band;
                case UMBRAN -> tilt = hanging ? 0.79f + 0.45f * band : 0.13f + 0.40f * band;
                case HELLBARK -> tilt = hanging ? 0.68f + 0.54f * band : -0.26f - 0.62f * band;
                case EMPYREAL -> tilt = hanging ? 0.63f + 0.39f * band : -0.49f + 0.62f * band;
                case NULL -> tilt = hanging ? 0.78f + 0.33f * band : -0.13f + 0.40f * band;
                case RAINBOW_BIRCH, SNOWBLOSSOM -> { } // Keep birch lift and cherry's paired blooms.
            }
            // Lift two opposite sprays across the upper bark edge. Keep their
            // horizontal reach short so the bases stay inside the crown.
            if ((bop == Bop.JACARANDA || bop == Bop.PALM) && (slot == 0 || slot == 3)
                    && (walls & ~(UP | DOWN)) != 0 && (walls & UP) == 0) {
                center.set(0.5f + (center.x - 0.5f) * 0.43f, 0.89f + jitter(seed, 29, 0.035f),
                        0.5f + (center.z - 0.5f) * 0.43f);
                tilt = -1.15f - 0.34f * band;
            }
        }
        if (seam && exposure != 0) {
            // Span the joint with a steep fold facing out of the stack. Offset
            // each side of the joint along the tangent to avoid paired tips.
            var side = FACES[exposure];
            float tangent = (sample(seed, 23) < 0.5f ? -1 : 1) * (0.34f + jitter(seed, 24, 0.15f));
            float depth = 0.21f + jitter(seed, 25, 0.21f);
            center.x = 0.5f + side.getStepX() * depth + side.getStepZ() * tangent;
            center.z = 0.5f + side.getStepZ() * depth - side.getStepX() * tangent;
            center.y -= 0.06f;
            yaw = (float) Math.atan2(side.getStepX(), side.getStepZ()) + jitter(seed, 26, 0.58f);
            tilt = 1.12f + 0.57f * band;
            radius = 0.49f;
        } else if (exposure != 0) {
            int level = exposure >>> 3;
            int axes = exposure & 7;
            float shift = (level - 1.5f) * 0.18f + jitter(seed, 25, 0.07f);
            if (slot < CORE) {
                // Round exposed corners while retaining both cores and every coverage slot.
                int faces = Integer.bitCount(axes);
                if (faces > 1) {
                    radius *= faces == 3 ? 0.84f : 0.93f;
                    shift = shift * 0.56f - 0.065f * (faces - 1);
                }
                if ((axes & 1) != 0) center.x += (slot & 1) == 0 ? -shift : shift;
                if ((axes & 2) != 0) center.z += (slot & 2) == 0 ? -shift : shift;
                if ((axes & 4) != 0) center.y += variant < 16 ? -shift : shift;
                if (style == Style.SPRUCE && (axes & 3) != 0) {
                    center.y += (variant < 16 ? -0.10f : 0.10f) + jitter(seed, 26, 0.14f);
                }
                // Keep the inner end of even the most displaced sprays embedded.
                var offset = new Vector3f(center).sub(0.5f, 0.5f, 0.5f);
                if (offset.lengthSquared() > 0.72f * 0.72f) center.set(0.5f).add(offset.normalize(0.72f));
            } else {
                center.y += shift;
            }
            if (style == Style.CHERRY && bop == null) {
                // The palette is derived from the same cached exposure band.
                lighting = new Lighting(lighting.shade, lighting.x, lighting.z, 2 * level - 3, false);
            }
        }
        // A compact cutout leaves more transparent padding around the stem.
        // Keep low sprays attached, including on a single block without a trunk.
        if (bop != null && !core && slot != SNOW && !seam) {
            float limit = slot < CORE ? 0.49f : 0.38f;
            var offset = new Vector3f(center).sub(0.5f, 0.5f, 0.5f);
            if (offset.lengthSquared() > limit * limit) center.set(0.5f).add(offset.normalize(limit));
            if (slot == FRINGE || slot == DROOP) tilt = Math.max(0.87f, tilt);
        }
        // Limit long exposed ridges without narrowing the square UV footprint.
        float size = radius * scale;
        if (slot != SNOW) size = Math.min(size, core ? 0.68f : 0.56f);
        if (!core && slot != SNOW) {
            if (shape.clustering() != 100) {
                center.sub(0.5f, 0.5f, 0.5f).mul(1 + (100 - shape.clustering()) * 0.005f)
                        .add(0.5f, 0.5f, 0.5f);
            }
            size *= shape.size() / 100f;
            yaw += (float) Math.toRadians(shape.rotation());
            tilt += (float) Math.toRadians(shape.tilt());
        }
        float fold = core || slot == SNOW ? SHALLOW : OUTER_FOLD;
        var across = new Vector3f(1, 0, 0).rotateY(yaw);
        var along = new Vector3f(0, 0, 1).rotateX(tilt).rotateY(yaw);
        var normal = new Vector3f(along).cross(across);
        center.fma(jitter(seed, 6, 0.012f), normal);
        if (flat) {
            // Approximate the mean depth of both wings, then fit the square
            // against the same walls as the original folded panel.
            center.fma(-0.5f * size * (float) Math.sin(fold), normal);
            fold = 0;
        }
        float light = lighting.brightness(seed);
        if (layout != 0) {
            boolean branch = texture >= BRANCH_START;
            boolean paired = !flat && !branch && (slot < CORE || style == Style.CHERRY && slot != SNOW);
            boolean dense = slot == SNOW || (core ? sample(seed, 7) < 0.8f : texture == outer.size());
            var sprite = branch ? branches.get(texture - BRANCH_START)
                    : dense ? crown : outer.get(texture % outer.size());
            float cardRadius = paired ? size * (slot < CORE ? 0.73f : 0.70f) : size;
            return smallSpray(seed, slot, layout, sprite, center, along, across, cardRadius,
                    walls, lighting, light, flipV && !(style == Style.CHERRY && !core));
        }
        if (texture >= BRANCH_START) {
            return foldedPanel(branches.get(texture - BRANCH_START), center, along, across, size,
                    walls, fold, lighting, light, sample(seed, 9) < 0.5f, false);
        }
        int index = texture % outer.size();
        boolean original = core || slot == SNOW || outer.size() == 1;
        boolean dense = original ? slot == SNOW || sample(seed, 7) < (core ? 0.8f : 0.35f)
                : texture == outer.size();
        var blade = dense ? crown : outer.get(original ? 0 : index);
        boolean cherry = style == Style.CHERRY && slot != SNOW;
        if (cherry && !original && outer.size() == 7) flipV = false;
        if (!flat && (slot < CORE || cherry)) {
            var second = blade;
            if (cherry && !original) {
                second = outer.get((index + 1) % outer.size());
                if (outer.size() == 7) {
                    int start = index >= 4 ? 4 : 0;
                    int count = start == 4 ? 3 : 4;
                    second = outer.get(start + (index - start + 1 + (int) (sample(seed, 62) * (count - 1))) % count);
                }
            }
            if (slot < CORE) {
                return cornerSprig(blade, second, center, along, across, size, walls, lighting, light, flipV);
            }
            return blossoms(seed, center, along, across, size, walls, lighting, light,
                    original ? crown : blade, second, flipV);
        }
        return foldedPanel(blade, center, along, across, size,
                walls, fold, lighting, light, sample(seed, 9) < 0.5f, flipV);
    }

    // Keep the host's jittered pivot and seam reach. Scatter the smaller pieces
    // across that footprint, with independent turns about all three local axes.
    private List<BakedQuad> smallSpray(long seed, int slot, int layout, TextureAtlasSprite blade,
                                       Vector3f center, Vector3f along, Vector3f across, float radius,
                                       int walls, Lighting lighting, float light, boolean flipV) {
        int level = layout >>> 1;
        boolean full = level == 1;
        boolean far = level == 3;
        boolean corner = slot < CORE;
        boolean core = slot == CORE || slot == CORE + 1;
        boolean drape = slot >= DRAPE_START && slot < RIM_START;
        boolean paired = (corner || (style == Style.CHERRY && slot != SNOW)) && !branches.contains(blade);
        float multiplier = full ? FULL_MULTIPLIER : MEDIUM_MULTIPLIER;
        int count = far ? 1 : Math.round((paired ? 2 : 1) * multiplier);
        // One corner and the two cores reserve room for the short central fold.
        if (full && (slot == CORE - 1 || core)) count = 2;
        if (!full && !far && !paired && slot == CORE + 1) count = 1;
        if (full && slot >= DROOP && !drape) count = 3;
        long key = seed * 101 + slot * 7L + (layout & 1);
        // Fade out extra cards as size approaches 100. Keep the original 60% layout
        // below that threshold and never spend extra geometry on distant foliage.
        if (count > 1 && shape.leafSize() > LeafSize.LEGACY_SMALL && slot != SNOW && !drape) {
            int base = paired ? 2 : 1;
            float extras = (count - base) * (100 - shape.leafSize()) / 40f;
            count = base + (int) Math.floor(extras + sample(key, 90));
        }
        var result = new ArrayList<BakedQuad>(2 * count + 2);
        for (int i = 0; i < count; i++) {
            long id = key * 3 + i;
            float scale = (drape || slot == SNOW ? supportScale : cardScale) * (1 + 0.08f * ((int) (sample(id, 80) * 3) - 1));
            float sign = i == 0 ? -1 : i == 1 ? 1 : 0;
            float lateral = count == 1 ? 0 : sign * (paired ? 0.59f : 0.39f);
            float depth = count == 1 || drape ? 0 : count == 3 ? (i == 2 ? 0.49f : -0.24f) : sign * 0.28f;
            var pivot = new Vector3f(center).fma(radius * (lateral + jitter(id, 81, 0.09f)), across)
                    .fma(radius * (depth + jitter(id, 82, 0.09f)), along);
            float turn = sign * 0.54f + jitter(id, 83, 0.43f);
            float pitch = jitter(id, 84, 0.51f);
            float roll = jitter(id, 85, 0.48f);
            if (drape || slot == SNOW) {
                turn *= 0.28f;
                pitch *= 0.26f;
                roll *= 0.26f;
            }
            var axis = new Vector3f(across).rotateY(turn);
            var stem = new Vector3f(along).rotateY(turn).rotateAxis(pitch, axis.x, axis.y, axis.z);
            axis.rotateAxis(roll, stem.x, stem.y, stem.z);
            float fold = full && slot == CORE && i == 0 ? SHALLOW : 0;
            // Keep the same pivots and rotations for A/B comparisons. Scale
            // only the physical square. Both wings share the original sprite.
            var radial = new Vector3f(pivot).sub(0.5f, 0.5f, 0.5f);
            boolean flipU = sample(id, 89) < 0.5f;
            if (!drape && slot != SNOW) {
                float shift = radius * (1 - scale) * 0.58f;
                pivot.fma(shift * Math.max(-1, Math.min(1, axis.dot(radial) * 2.65f)), axis)
                        .fma(shift * Math.max(-1, Math.min(1, stem.dot(radial) * 2.65f)), stem);
            }
            append(result, foldedPanel(blade, pivot, stem, axis, radius * scale, walls, fold, lighting, light,
                    flipU, flipV));
        }
        return List.copyOf(result);
    }

    // A fixed pair of square cards, transformed by the existing placement.
    private List<BakedQuad> cornerSprig(TextureAtlasSprite first, TextureAtlasSprite second,
                                        Vector3f center, Vector3f along, Vector3f across,
                                        float radius, int walls, Lighting lighting, float light, boolean flipV) {
        var result = new ArrayList<BakedQuad>(4);
        for (int sign = -1; sign <= 1; sign += 2) {
            var offset = new Vector3f(center).fma(sign * radius * 0.34f, across)
                    .fma(sign * radius * 0.18f, along);
            var axis = new Vector3f(across).rotateY(sign * 0.52f);
            var stem = new Vector3f(along).rotateY(sign * 0.52f)
                    .rotateAxis(sign * 0.37f, axis.x, axis.y, axis.z);
            append(result, foldedPanel(sign < 0 ? first : second, offset, stem, axis, radius * 0.73f, walls,
                    0, lighting, light, sign < 0, flipV));
        }
        return List.copyOf(result);
    }

    // Spend the same two double-sided faces on offset clusters. Each has a
    // complete cutout, a different slope and no shared straight ridge.
    private List<BakedQuad> blossoms(long seed, Vector3f center, Vector3f along, Vector3f across,
                                     float radius, int walls, Lighting lighting, float light,
                                     TextureAtlasSprite first, TextureAtlasSprite second, boolean flipV) {
        var result = new ArrayList<BakedQuad>(4);
        for (int i = 0; i < 2; i++) {
            int sign = i == 0 ? -1 : 1;
            var offset = new Vector3f(center).fma(sign * radius * 0.39f, across)
                    .fma(sign * radius * 0.17f, along);
            float turn = sign * (0.49f + jitter(seed, 15 + i, 0.19f));
            float pitch = sign * (0.54f + jitter(seed, 17 + i, 0.17f));
            var axis = new Vector3f(across).rotateY(turn);
            var stem = new Vector3f(along).rotateY(turn).rotateAxis(pitch, axis.x, axis.y, axis.z);
            float size = radius * (0.70f + jitter(seed, 19 + i, 0.055f));
            append(result, foldedPanel(i == 0 ? first : second, offset, stem, axis,
                    size, walls, 0, lighting, light, sample(seed, 21 + i) < 0.5f, flipV));
        }
        return List.copyOf(result);
    }

    // Start above the log, cross its rim before descending below y=0,
    // then stay within the single air cell to that side. The inverted
    // fold lifts the two wings away from the bark.
    private List<BakedQuad> drape(long seed, Direction side, Lighting lighting, int layout) {
        var outward = new Vector3f(side.getStepX(), 0, side.getStepZ());
        var across = new Vector3f(outward.z, 0, -outward.x);
        float tilt = 1.12f + jitter(seed, 1, 0.05f);
        var along = new Vector3f(outward).rotateAxis(tilt, across.x, 0, across.z);
        float radius = 0.48f + jitter(seed, 0, 0.01f);
        var center = new Vector3f(0.5f, 0.27f, 0.5f).fma(0.41f, outward).fma(radius, along);
        if (layout != 0) {
            // Translate the shortened drape back to its original attachment.
            center.fma(radius * (supportScale - 1), along);
            return smallSpray(seed, DRAPE_START, layout, crown, center, along, across, radius, 0,
                    lighting, lighting.brightness(seed), false);
        }
        return foldedPanel(crown, center, along, across, radius, 0, -OUTER_FOLD, lighting,
                lighting.brightness(seed), sample(seed, 9) < 0.5f, false);
    }

    // Find a broad opaque row and map a square of the crown from there
    // towards the tips. Measure once per atlas, including resource packs.
    private static Root findRoot(TextureAtlasSprite sprite) {
        var contents = sprite.contents();
        int w = contents.width(), h = contents.height();
        Root root = new Root(0.08f, 15.92f, 15.92f, 0.08f);
        float best = 0;
        for (int y = h - 1; y >= 0; y--) {
            float v = (y + 0.5f) / h;
            float available = Math.min(0.74f, Math.max(v, 1 - v) - 0.005f);
            int start = 0;
            for (int x = 0; x < w; x++) {
                if (QuadLayout.transparent(contents, x, y)) {
                    start = x + 1;
                    continue;
                }
                float run = Math.min(available, (x + 1 - start) / (float) w);
                if (run <= best) continue;
                best = run;
                // Avoid magnifying a few pixels of a sparse custom sprite.
                float span = Math.min(available, Math.max(0.5f, run));
                float middle = (start + x + 1) / (2f * w);
                float u = Math.max(0.005f, Math.min(0.995f - span, middle - span / 2));
                float tip = v > 0.5f ? v - span : v + span;
                root = new Root(16 * u, 16 * (u + span), 16 * v, 16 * tip);
            }
        }
        return root;
    }

    // Score a fixed grid once per atlas. Prefer a dense crop with opaque
    // borders along the trunk. Even the centre of birch has large cutouts.
    private static Root findBacking(TextureAtlasSprite sprite) {
        var pixels = sprite.contents();
        int[][] alpha = new int[32][32];
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int sx = (2 * x + 1) * pixels.width() / 64;
                int sy = (2 * y + 1) * pixels.height() / 64;
                alpha[y][x] = QuadLayout.transparent(pixels, sx, sy) ? 0 : 1;
            }
        }
        int best = 0;
        Root crop = new Root(4, 12, 12, 4);
        for (int y = 2; y <= 16; y++) {
            for (int x = 2; x <= 16; x++) {
                int score = 0;
                for (int row = y; row < y + 14; row++) {
                    for (int col = x; col < x + 14; col++) score += alpha[row][col];
                    score += 3 * (alpha[row][x] + alpha[row][x + 13]);
                }
                if (score > best) {
                    best = score;
                    crop = new Root(x / 2f, x / 2f + 7, y / 2f + 7, y / 2f);
                }
            }
        }
        return crop;
    }

    // The stationary crown covers
    // the bark through alpha gaps, while a tilted blade crosses the middle.
    private List<BakedQuad> barkContact(long seed, Direction log, Lighting lighting, int joins, boolean flat) {
        var outward = new Vector3f(-log.getStepX(), -log.getStepY(), -log.getStepZ());
        var along = log.getStepY() == 0 ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        if (joins != 0) {
            var axis = FACES[Integer.numberOfTrailingZeros(joins)];
            along.set(Math.abs(axis.getStepX()), Math.abs(axis.getStepY()), Math.abs(axis.getStepZ()));
        } else if ((seed & 1) != 0) {
            along.cross(outward);
        }
        var across = new Vector3f(along).cross(outward);
        if ((seed & 2) != 0) across.negate();
        int positive = Direction.getNearest(along.x, along.y, along.z).ordinal();
        int negative = Direction.getNearest(-along.x, -along.y, -along.z).ordinal();
        boolean lo = (joins & (1 << negative)) != 0;
        boolean hi = (joins & (1 << positive)) != 0;
        var face = new Vector3f(0.5f).fma(-0.5f, outward);
        var result = new ArrayList<BakedQuad>(4);
        float light = lighting.brightness(seed);

        // Meet exactly at joins without overlapping coplanar backings.
        float low = lo ? 0.5f : 0.498f, high = hi ? 0.5f : 0.498f;
        var backing = new Vector3f(face).fma(0.004f, outward).fma(-low, along);
        contactPair(result, backing, across, 0.499f, 0.499f, new Vector3f(along).mul(low + high),
                backingUV, light * 0.72f, lighting);

        // Only the tilted blade overlaps. Vary its root, depth and span
        // independently so adjacent log blocks do not trace the same line.
        float left = lo ? 0.58f + jitter(seed, 22, 0.035f) : 0.49f;
        float right = hi ? 0.58f + jitter(seed, 23, 0.035f) : 0.49f;
        var start = new Vector3f(face).fma(-0.005f, outward).fma(0.46f + jitter(seed, 24, 0.025f), across);
        float length = Math.min(1.04f, (left + right) * Math.abs(root.tip - root.base) / (root.u1 - root.u0));
        float sweep = Math.min(length * 0.90f, 0.89f + jitter(seed, 25, 0.032f));
        var step = new Vector3f(outward).mul((float) Math.sqrt(length * length - sweep * sweep)).fma(-sweep, across);
        // The backing and diagonal join are continuous seam covers, not sprays.
        // Split the moving blade at the face centre and keep both outside endpoints.
        if (cardScale < 1 && joins != 0 && !flat) {
            float width = (left + right) * supportScale;
            contactPair(result, new Vector3f(start).fma(-left, along), along, 0, width,
                    new Vector3f(step).mul(supportScale), root, light, lighting);
            var other = new Vector3f(step).fma(0.09f, outward).normalize(length * supportScale);
            contactPair(result, new Vector3f(start).fma(right, along), along, width, 0,
                    other, root, light, lighting);
        } else if (cardScale < 1 && joins == 0) {
            contactPair(result, start, along, left * supportScale, right * supportScale,
                    step.mul(supportScale), root, light, lighting);
        } else {
            contactPair(result, start, along, left, right, step, root, light, lighting);
        }
        return List.copyOf(result);
    }

    private void contactPair(List<BakedQuad> result, Vector3f start, Vector3f along, float left, float right,
                             Vector3f step, Root uv, float light, Lighting lighting) {
        var a = new Vector3f(start).fma(-left, along);
        var b = new Vector3f(start).fma(right, along);
        var c = new Vector3f(b).add(step);
        var d = new Vector3f(a).add(step);
        result.add(quad(crown, a, b, c, d, uv.u0, uv.u1, uv.base, uv.tip, light, lighting));
        result.add(quad(crown, b, a, d, c, uv.u1, uv.u0, uv.base, uv.tip, light, lighting));
    }

    // Two roots follow adjacent edges and lean across the face. The low
    // two variant bits choose the same quarter turn for both pairs.
    private List<BakedQuad> anchor(long seed, Direction log, Lighting lighting, boolean rim, int edges, Direction corner) {
        var outward = new Vector3f(-log.getStepX(), -log.getStepY(), -log.getStepZ());
        var edge = log.getStepY() == 0 ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        if ((seed & 1) != 0) edge.cross(outward);
        if ((seed & 2) != 0) edge.negate();
        if (rim) edge.negate();
        var uv = rim ? fringe : root;
        float light = lighting.brightness(seed);
        // Start half a percent of a block inside the wood, within the
        // sampled opaque row. All four root corners stay on this log.
        var face = new Vector3f(0.5f).fma(-0.505f, outward);
        var result = new ArrayList<BakedQuad>(4);
        for (int side = 0; side < 2; side++) {
            if (side == 0 && corner != null) {
                // Meet the next strip at exactly the same depth to avoid
                // horizontal cracks. Cross 0.14 blocks outside the corner.
                var tangent = new Vector3f(corner.getStepX(), corner.getStepY(), corner.getStepZ());
                var along = new Vector3f(outward).cross(tangent);
                if (sample(seed, 18) < 0.5f) along.negate();
                var start = new Vector3f(face).fma(0.395f, outward).fma(0.25f, tangent);
                var step = new Vector3f(tangent).sub(outward).mul(0.64f);
                contactPair(result, start, along, 0.5f, 0.5f, step, backingUV, light * 0.85f, lighting);
                edge.cross(outward);
                continue;
            }
            if (edges != 0) {
                int choices = edges;
                int skip = (int) (sample(seed, 12 + side) * Integer.bitCount(edges));
                while (skip-- > 0) choices &= choices - 1;
                int index = Integer.numberOfTrailingZeros(choices);
                edges &= ~(1 << index);
                overhang(result, seed, outward, FACES[index], lighting, light);
                edge.cross(outward);
                continue;
            }
            float reach = 0.438f + jitter(seed, side, 0.022f);
            float turn = jitter(seed, side + 2, 0.058f);
            // Leave 0.01 block on each side, including the sideways
            // displacement from turning the blade around the log axis.
            float width = 0.98f - 2 * reach * Math.abs(turn);
            if (cardScale < 1) width *= supportScale;
            float length = width * Math.abs(uv.tip() - uv.base()) / (uv.u1() - uv.u0());
            float angle = rim ? 0.37f + jitter(seed, side + 4, 0.16f)
                    : 0.88f + jitter(seed, side + 4, 0.12f);
            var axis = new Vector3f(edge).rotateAxis(turn, outward.x, outward.y, outward.z);
            var center = new Vector3f(face).fma(reach, axis);
            var half = new Vector3f(outward).cross(axis).mul(0.5f * width);
            var step = new Vector3f(outward).mul(length * (float) Math.cos(angle))
                    .fma(-length * (float) Math.sin(angle), axis);
            var a = new Vector3f(center).sub(half);
            var b = new Vector3f(center).add(half);
            var c = new Vector3f(b).add(step);
            var d = new Vector3f(a).add(step);
            boolean flip = sample(seed, side + 6) < 0.5f;
            float u0 = flip ? uv.u1() : uv.u0();
            float u1 = flip ? uv.u0() : uv.u1();
            result.add(quad(crown, a, b, c, d, u0, u1, uv.base(), uv.tip(), light, lighting));
            result.add(quad(crown, b, a, d, c, u1, u0, uv.base(), uv.tip(), light, lighting));
            edge.cross(outward);
        }
        return List.copyOf(result);
    }

    // Cross the exposed edge before descending past the log face. At the
    // crossing the minimum tangent position is .43 + .24 * .38 / .88 > .5.
    private void overhang(List<BakedQuad> result, long seed, Vector3f outward, Direction side,
                          Lighting lighting, float light) {
        var tangent = new Vector3f(side.getStepX(), side.getStepY(), side.getStepZ());
        var across = new Vector3f(outward).cross(tangent);
        long profile = seed * 7 + side.ordinal();
        var step = new Vector3f(outward).mul(-0.73f + jitter(profile, 1, 0.08f))
                .fma(0.45f + jitter(profile, 2, 0.07f), tangent);
        float halfWidth = step.length() * 0.5f;
        var start = new Vector3f(0.5f).fma(-0.26f, outward).fma(0.43f, tangent)
                .fma(jitter(profile, 0, 0.49f - halfWidth), across);
        if (cardScale < 1) {
            float half = halfWidth * supportScale;
            contactPair(result, start, across, half, half, step.mul(supportScale),
                    new Root(0.08f, 15.92f, 15.92f, 0.08f), light, lighting);
            return;
        }
        var a = new Vector3f(start).fma(-halfWidth, across);
        var b = new Vector3f(start).fma(halfWidth, across);
        var c = new Vector3f(b).add(step);
        var d = new Vector3f(a).add(step);
        result.add(quad(crown, a, b, c, d, 0.08f, 15.92f, light, false, lighting));
        result.add(quad(crown, b, a, d, c, 15.92f, 0.08f, light, false, lighting));
    }

    private List<BakedQuad> foldedPanel(TextureAtlasSprite blade, Vector3f center, Vector3f along,
                                               Vector3f across, float radius, int walls,
                                               float fold, Lighting lighting, float light,
                                               boolean flipU, boolean flipV) {
        // One half of the square texture per wing. Rotate the wing around the
        // ridge to keep the two texture axes perpendicular and equally scaled.
        var left = new Vector3f(across).negate().rotateAxis(fold, along.x, along.y, along.z);
        var right = new Vector3f(across).rotateAxis(-fold, along.x, along.y, along.z);
        var min = new Vector3f(0).min(left).min(right).sub(new Vector3f(along).absolute());
        var max = new Vector3f(0).max(left).max(right).add(new Vector3f(along).absolute());
        var lower = new Vector3f(bound(walls, Direction.WEST), bound(walls, Direction.DOWN),
                bound(walls, Direction.NORTH));
        var upper = new Vector3f(1 - bound(walls, Direction.EAST), 1 - bound(walls, Direction.UP),
                1 - bound(walls, Direction.SOUTH));
        // Fit the complete fold as a rigid shape. Only opposing constraints can
        // shrink it, and then there is still just one scale for all axes.
        var fit = new Vector3f(upper).sub(lower).div(new Vector3f(max).sub(min));
        radius = Math.min(radius, Math.min(fit.x, Math.min(fit.y, fit.z)));
        center.max(lower.fma(-radius, min)).min(upper.fma(-radius, max));
        var a = new Vector3f(center).fma(-radius, along);
        var b = new Vector3f(center).fma(radius, along);
        if (fold == 0) {
            var la = new Vector3f(a).fma(radius, left);
            var lb = new Vector3f(b).fma(radius, left);
            var ra = new Vector3f(a).fma(radius, right);
            var rb = new Vector3f(b).fma(radius, right);
            float u0 = flipU ? 15.92f : 0.08f;
            float u1 = flipU ? 0.08f : 15.92f;
            return List.of(quad(blade, la, ra, rb, lb, u0, u1, light, flipV, lighting),
                    quad(blade, ra, la, lb, rb, u1, u0, light, flipV, lighting));
        }
        var result = new ArrayList<BakedQuad>(4);
        for (var wing : new Vector3f[]{left, right}) {
            var bottom = new Vector3f(a).fma(radius, wing);
            var top = new Vector3f(b).fma(radius, wing);
            float outerU = (wing == left) != flipU ? 0.08f : 15.92f;
            result.add(quad(blade, a, bottom, top, b, 8, outerU, light, flipV, lighting));
            result.add(quad(blade, bottom, a, b, top, outerU, 8, light, flipV, lighting));
        }
        return List.copyOf(result);
    }

    private static float bound(int walls, Direction face) {
        return (walls & 1 << face.ordinal()) != 0 ? 0.01f : -0.70f;
    }

    private BakedQuad quad(TextureAtlasSprite sprite, Vector3f a, Vector3f b,
                                  Vector3f c, Vector3f d, float u0, float u1, float light, boolean flipV, Lighting lighting) {
        return quad(sprite, a, b, c, d, u0, u1, flipV ? 0.08 : 15.92, flipV ? 15.92 : 0.08, light, lighting);
    }

    private BakedQuad quad(TextureAtlasSprite sprite, Vector3f a, Vector3f b, Vector3f c, Vector3f d,
                           float u0, float u1, double v0, double v1, float light, Lighting lighting) {
        var normal = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a)).normalize();
        var data = new int[4 * QuadLayout.STRIDE];
        var points = new Vector3f[] {a, b, c, d};
        // Reuse one grey fan for the pale moss on BOP's mossy willow state.
        boolean moss = lighting.mossy && sprite == outer.get(2);
        for (int i = 0; i < 4; i++) {
            int offset = i * QuadLayout.STRIDE;
            int position = offset + QuadLayout.POSITION;
            data[position] = Float.floatToRawIntBits(points[i].x);
            data[position + 1] = Float.floatToRawIntBits(points[i].y);
            data[position + 2] = Float.floatToRawIntBits(points[i].z);
            var shading = FACE_NORMALS ? normal : vertexNormal(points[i], lighting);
            int color = vertexColor(points[i], light, lighting.petal);
            if (moss) {
                int green = color & 255;
                color = 0xff000000 | (green * 13 / 16) | green << 8 | (green * 11 / 16) << 16;
            }
            data[offset + QuadLayout.COLOR] = color;
            int uv = offset + QuadLayout.UV0;
            float u = (i == 0 || i == 3 ? u0 : u1) / 16f;
            float v = (float) (i < 2 ? v0 : v1) / 16f;
            data[uv] = Float.floatToRawIntBits(sprite.getU0() + (sprite.getU1() - sprite.getU0()) * u);
            data[uv + 1] = Float.floatToRawIntBits(sprite.getV0() + (sprite.getV1() - sprite.getV0()) * v);
            data[offset + QuadLayout.NORMAL] = pack(shading.x) | pack(shading.y) << 8 | pack(shading.z) << 16;
        }
        // Preserve authored bark and flower colors. The ordinary green sprays retain biome tint.
        boolean colored = style == Style.CHERRY || style == Style.AZALEA || style == Style.FLOWERING_AZALEA
                || moss || branches.contains(sprite);
        if (bop != null && !colored) {
            // BOP supplies location-dependent birch and biome colors at tint 0.
            // Three oak sprays carry cream flowers and must keep their own colors.
            colored = switch (bop) {
                case RAINBOW_BIRCH, PINE, MAHOGANY, PALM, WILLOW -> false;
                case FLOWERING_OAK -> sprite != crown && sprite != outer.get(0);
                default -> true;
            };
        }
        return QuadLayout.create(data, colored ? -1 : 0, Direction.getNearest(normal.x, normal.y, normal.z),
                sprite, FACE_NORMALS);
    }

    // Both windings sample the same outward/upward field at shared vertices.
    private static Vector3f vertexNormal(Vector3f point, Lighting lighting) {
        var radial = new Vector3f(point).sub(0.5f, 0.5f, 0.5f);
        if (CANOPY_NORMALS) {
            radial.mul(0.45f).add(lighting.x(), 0.25f, lighting.z());
        }
        if (radial.lengthSquared() < 1.0e-8f) return radial.set(0, 1, 0);
        return radial.normalize().mul(0.48f).add(0, 0.52f, 0).normalize();
    }

    // Vanilla diffuse shading snaps to a single axis per quad. Bake a gentle
    // height gradient instead, leaving the biome tint and lightmap intact.
    private int vertexColor(Vector3f point, float light, int petal) {
        float height = Math.max(0, Math.min(1, point.y));
        float brightness = light * (FACE_NORMALS ? 1 : 0.615f + 0.16f * height);
        // Preserve the lighter petal palette under the canopy.
        if (style == Style.CHERRY && !FACE_NORMALS) brightness = light * (0.82f + 0.155f * height);
        if (petal != 0) {
            int red = Math.min(255, Math.round(255 * brightness));
            int green = Math.min(255, Math.round((255 + 15 * petal) * brightness));
            int blue = Math.min(255, Math.round((255 + 6 * petal) * brightness));
            return 0xff000000 | red | green << 8 | blue << 16;
        }
        if (style != Style.OAK || bop != null) {
            int channel = Math.min(255, Math.round(255 * brightness));
            return 0xff000000 | channel * 0x010101;
        }
        // ABGR factors offset the warm bias of the two oak sprites.
        return 0xff000000 | Math.round(211 * brightness) | Math.round(247 * brightness) << 8
                | Math.round(229 * brightness) << 16;
    }

    private static int pack(float component) {
        return Math.round(component * 127) & 255;
    }
}
