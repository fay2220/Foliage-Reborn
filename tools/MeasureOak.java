import java.io.File;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Measure the fixed shader-free overhead panel or two-layer wall (--side). Add --multi for five lags. */
public class MeasureOak {
    // Screen height / 2 times the vertical projection scale divided by camera distance.
    private static final double PITCH = 330 * 1.2571725 / 7;

    // Pearson correlation between overlapping parts of the binary mask, without wrapping.
    private static double correlation(boolean[][] mask, int dx, int dy) {
        long n = 0, left = 0, right = 0, both = 0;
        for (int y = 0; y < mask.length - dy; y++) {
            for (int x = 0; x < mask[y].length - dx; x++) {
                boolean a = mask[y][x], b = mask[y + dy][x + dx];
                n++;
                if (a) left++;
                if (b) right++;
                if (a && b) both++;
            }
        }
        double denominator = Math.sqrt((double) left * (n - left) * right * (n - right));
        return denominator == 0 ? Double.NaN : (n * both - left * right) / denominator;
    }

    // Count four-connected sky regions, including regions cut by the measurement border.
    private static int largeGaps(boolean[][] mask) {
        int width = mask[0].length;
        int[] queue = new int[width * mask.length];
        boolean[] seen = new boolean[queue.length];
        int[] steps = {-1, 1, -width, width};
        int gaps = 0;
        for (int i = 0; i < queue.length; i++) {
            if (seen[i] || !mask[i / width][i % width]) continue;
            seen[i] = true;
            queue[0] = i;
            int size = 1;
            for (int head = 0; head < size; head++) {
                int current = queue[head];
                for (int step : steps) {
                    int next = current + step;
                    if (next < 0 || next >= queue.length || seen[next]) continue;
                    if (Math.abs(step) == 1 && current / width != next / width) continue;
                    if (mask[next / width][next % width]) {
                        seen[next] = true;
                        queue[size++] = next;
                    }
                }
            }
            if (size >= 100) gaps++;
        }
        return gaps;
    }

    public static void main(String[] args) throws IOException {
        boolean side = false, species = false, forest = false, multi = false, checkMesh = false;
        int first = 0;
        while (first < args.length && args[first].startsWith("--")) {
            switch (args[first++]) {
                case "--check-mesh" -> checkMesh = true;
                case "--species" -> species = true;
                case "--forest" -> forest = true;
                case "--side" -> side = true;
                case "--multi" -> multi = true;
                default -> throw new IllegalArgumentException("Unknown option " + args[first - 1]);
            }
        }
        if (args.length == first) throw new IllegalArgumentException("Pass one or more 1080 x 660 panel PNGs");
        // The wall midpoint is 9.5 blocks away. Exclude the ground and outer silhouette.
        double pitch = side ? 330 * 1.2571725 / 9.5 : PITCH;
        double[] distances = multi ? new double[]{0.5, 1, 2, 4, 8} : new double[]{1};
        int width = side ? 730 : 2 * (int) Math.round(5 * PITCH);
        int height = side ? 276 : 2 * (int) Math.round(3 * PITCH);
        int top = side ? 125 : (660 - height) / 2;
        // CardLab showcase row and mixed forest. Perspective depth varies:
        // only the panel is calibrated in blocks, these are reference planes.
        if (species || forest) {
            pitch = 330 * 1.2571725 / (species ? 10.2 : 7);
            width = 920;
            height = species ? 60 : 300;
            top = species ? 300 : 100;
        }
        if (multi) System.out.print("blocks,lag_px,");
        System.out.printf("image,sky_pixels,total_pixels,sky_percent,rho_x,rho_%s,mean,gaps_ge_100px%n", (side || forest || species) ? "y" : "z");
        for (int i = first; i < args.length; i++) {
            var file = new File(args[i]);
            var image = ImageIO.read(file);
            if (image == null || image.getWidth() != 1080 || image.getHeight() != 660) {
                throw new IllegalArgumentException("Unexpected image or camera resolution in " + file);
            }
            boolean[][] sky = new boolean[height][width];
            int count = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = image.getRGB(x + (1080 - width) / 2, y + top);
                    int green = (rgb >>> 8) & 255, blue = rgb & 255;
                    // Include white clouds and the sun as visible sky.
                    sky[y][x] = blue >= 155 && blue >= green - 8;
                    // Avoid classifying pink blossom pixels as sky in the species row.
                    if (species && (rgb >>> 16 & 255) > blue + 8) sky[y][x] = false;
                    if (sky[y][x]) count++;
                }
            }
            int gaps = largeGaps(sky);
            for (double distance : distances) {
                int lag = (int) Math.round(distance * pitch);
                double x = correlation(sky, lag, 0), vertical = correlation(sky, 0, lag);
                if (multi) System.out.printf(Locale.ROOT, "%.1f,%d,", distance, lag);
                System.out.printf(Locale.ROOT, "%s,%d,%d,%.4f,%.6f,%.6f,%.6f,%d%n", file.getName(),
                        count, width * height, 100.0 * count / (width * height), x, vertical,
                        Double.isNaN(vertical) ? x : Double.isNaN(x) ? vertical : (x + vertical) / 2, gaps);
                // Only for MeshChecks' orthographic v1.2.2 fixture, never for in-game screenshots.
                if (checkMesh && distance == 1 && (Math.abs(count - 13186) > 50 || gaps != 12
                        || !(Math.abs(x - 0.065141) < 0.002 && Math.abs(vertical - 0.063823) < 0.002))) {
                    throw new AssertionError("Oak underside mask changed. Inspect " + file);
                }
            }
        }
    }
}
