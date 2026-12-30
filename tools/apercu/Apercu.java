import com.pelleetbalayette.manuel.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.zip.*;

/** Aperçu hors jeu des modes d'emploi : java Apercu <minecraft.jar> <dossier assets> <sortie> scène instant [scène instant…] */
public class Apercu {
    public static void main(String[] a) throws Exception {
        ZipFile jar = new ZipFile(a[0]);
        Plateau plateau = new Plateau(id -> {
            try {
                String[] s = id.split(":", 2);
                InputStream in;
                if (s[0].equals("minecraft")) {
                    ZipEntry e = jar.getEntry("assets/minecraft/" + s[1]);
                    if (e == null) { System.out.println("manque " + id); return null; }
                    in = jar.getInputStream(e);
                } else in = new FileInputStream(a[1] + "/" + s[1]);
                return image(ImageIO.read(in));
            } catch (IOException e) { throw new UncheckedIOException(e); }
        });
        Rendu r = new Rendu(720, 330, image(ImageIO.read(new File(a[1], "textures/entity/materiaux.png"))));
        plateau.r = r;
        for (int i = 3; i < a.length; i += 2) {
            Scene s = Scenes.toutes().get(Scenes.numero(a[i]));
            for (String quand : a[i + 1].split(",")) {
                float t = Float.parseFloat(quand);
                long t0 = System.nanoTime();
                int[] ciel = s.ciel(t);
                r.effacer(ciel[0], ciel[1]);
                r.camera(s.cx, -0.35f, s.cz, s.lacet, 32, s.blocs);
                s.dessiner(plateau, t);
                double ms = (System.nanoTime() - t0) / 1e6;
                BufferedImage im = new BufferedImage(r.w, r.h, BufferedImage.TYPE_INT_RGB);
                im.setRGB(0, 0, r.w, r.h, r.pixels, 0, r.w);
                String nom = s.cle + "_" + quand;
                ImageIO.write(im, "png", new File(a[2], nom + ".png"));
                System.out.printf("%s %.1f ms%n", nom, ms);
            }
        }
    }
    static Rendu.Texture image(BufferedImage im) {
        return new Rendu.Texture(im.getWidth(), im.getHeight(), im.getRGB(0, 0, im.getWidth(), im.getHeight(), null, 0, im.getWidth()));
    }
}
