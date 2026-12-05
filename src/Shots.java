import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.imageio.ImageIO;

/** Saves a component as a PNG. */
final class Shots {
    private Shots() { }

    static File save(Container c, File target) {
        try {
            File out = target;
            if (out == null) {
                File dir = new File("screenshots");
                if (!dir.exists() && !dir.mkdirs()) return null;
                out = new File(dir, "dashboard_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".png");
            }
            BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            c.paint(g);
            g.dispose();
            ImageIO.write(img, "png", out);
            return out;
        } catch (Exception ex) {
            return null;
        }
    }
}
