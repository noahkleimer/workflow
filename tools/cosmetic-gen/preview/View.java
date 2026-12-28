import de.levoraweb.cosmetics.cosmetic.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
public class View {
	static final String R = "../../../src/main/resources/assets/levoracosmetics/textures/";
	static BufferedImage tex(String n) { try { return ImageIO.read(new File(R + n + ".png")); } catch (Exception e) { System.err.println("fehlt " + n); return null; } }
	public static void main(String[] a) throws Exception {
		int S = Integer.parseInt(a[2]); String[] ys = a[3].split(",");
		List<Cosmetic> l = new ArrayList<>(List.of(a.length > 4 ? ModelRaster.MANNEQUIN_HEAD : ModelRaster.MANNEQUIN));
		for (String id : a[1].split(",")) if (Cosmetics.get(id) != null) l.add(Cosmetics.get(id));
		BufferedImage out = new BufferedImage(S * ys.length, S, BufferedImage.TYPE_INT_RGB);
		var g = out.createGraphics(); g.setColor(new java.awt.Color(0x2A2D3A)); g.fillRect(0, 0, out.getWidth(), S);
		for (int i = 0; i < ys.length; i++) g.drawImage(ModelRaster.renderSmooth(l, Float.parseFloat(ys[i]), 0.18f, S - 16, S - 16, View::tex), i * S + 8, 8, null);
		ImageIO.write(out, "png", new File(a[0]));
	}
}
