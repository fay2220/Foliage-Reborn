import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Report temporal pixel changes in the fixed Phase 6 spruce view, in capture order. */
public class MeasureWind {
    private record Region(String name, int x, int y, int width, int height) {
        double changed(BufferedImage a, BufferedImage b) {
            int count = 0;
            for (int j = y; j < y + height; j++) {
                for (int i = x; i < x + width; i++) {
                    if (a.getRGB(i, j) != b.getRGB(i, j)) count++;
                }
            }
            return count * 100.0 / (width * height);
        }
    }

    private static final Region[] REGIONS = {
            new Region("spruce", 410, 190, 260, 420),
            new Region("bark", 510, 420, 48, 21),
            new Region("grass", 100, 420, 110, 210)
    };

    public static void main(String[] args) throws IOException {
        if (args.length < 2) throw new IllegalArgumentException("Pass two or more ordered 1080 x 660 PNGs");
        BufferedImage previous = null;
        double[] totals = new double[REGIONS.length];
        System.out.print("pair");
        for (Region region : REGIONS) System.out.print("," + region.name + "_changed_pct");
        System.out.println();
        for (int i = 0; i < args.length; i++) {
            BufferedImage frame = ImageIO.read(new File(args[i]));
            if (frame == null || frame.getWidth() != 1080 || frame.getHeight() != 660) {
                throw new IllegalArgumentException("Wrong image or camera resolution in " + args[i]);
            }
            if (previous != null) {
                System.out.print(i);
                for (int k = 0; k < REGIONS.length; k++) {
                    double value = REGIONS[k].changed(previous, frame);
                    totals[k] += value;
                    System.out.printf(Locale.ROOT, ",%.4f", value);
                }
                System.out.println();
            }
            previous = frame;
        }
        System.out.print("mean");
        for (double total : totals) System.out.printf(Locale.ROOT, ",%.4f", total / (args.length - 1));
        System.out.println();
    }
}
