import java.io.File;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Run with Java 17 on the fixed, shader-free 10 x 6 overhead panel captures. */
public class MeasureOak {
    // Screen height / 2 times the vertical projection scale divided by camera distance.
    private static final double PITCH = 330 * 1.2571725 / 7;
    private static final int LAG = (int) Math.round(PITCH);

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
        if (args.length == 0) throw new IllegalArgumentException("Pass one or more 1080 x 660 panel PNGs");
        int width = 2 * (int) Math.round(5 * PITCH);
        int height = 2 * (int) Math.round(3 * PITCH);
        System.out.println("image,sky_pixels,total_pixels,sky_percent,rho_x,rho_z,mean,gaps_ge_100px");
        for (String path : args) {
            var file = new File(path);
            var image = ImageIO.read(file);
            if (image == null || image.getWidth() != 1080 || image.getHeight() != 660) {
                throw new IllegalArgumentException("Unexpected image or camera resolution in " + path);
            }
            boolean[][] sky = new boolean[height][width];
            int count = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = image.getRGB(x + (1080 - width) / 2, y + (660 - height) / 2);
                    int green = (rgb >>> 8) & 255, blue = rgb & 255;
                    // Include white clouds and the sun as visible sky.
                    sky[y][x] = blue >= 155 && blue >= green - 8;
                    if (sky[y][x]) count++;
                }
            }
            double x = correlation(sky, LAG, 0), z = correlation(sky, 0, LAG);
            System.out.printf(Locale.ROOT, "%s,%d,%d,%.4f,%.6f,%.6f,%.6f,%d%n", file.getName(),
                    count, width * height, 100.0 * count / (width * height), x, z, (x + z) / 2, largeGaps(sky));
        }
    }
}
