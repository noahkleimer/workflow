package de.levoraweb.cosmetics.cosmetic;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Unveränderliches 3D-Modell: Gelenke (Bones) und texturierte Vierecke, erzeugt von tools/cosmetic-gen
 * (assets/levoracosmetics/models/ID.lcm, Textur textures/cosmetic/ID.png). Jede Ecke hängt an einem
 * Gelenk; Flächen dürfen mehrere Gelenke verbinden, dadurch biegen sich Haare, Schwänze und Membranen
 * ohne Spalten. Frei von Minecraft-Klassen.
 */
public final class Model {
	static final int GLOW = 1, DOUBLE = 2;

	public static final class Bone {
		public final int index, parent;
		public final String name;
		/** Körperteil, an dem ein Wurzel-Gelenk hängt. */
		public final Attach attach;
		/** Versatz zum Eltern-Gelenk (Pixel) und Ruhedrehung (Radiant). */
		public final float px, py, pz, rx, ry, rz;

		Bone(int index, int parent, String name, Attach attach, float[] v) {
			this.index = index;
			this.parent = parent;
			this.name = name;
			this.attach = attach;
			px = v[0];
			py = v[1];
			pz = v[2];
			rx = v[3];
			ry = v[4];
			rz = v[5];
		}
	}

	public final String id;
	public final Bone[] bones;
	public final int quads;
	/** Animierte Textur: Anzahl Bilder (ID_0.png ...) und Bilder pro Sekunde. */
	public final int frames;
	public final float fps;
	final byte[] flags;
	/** Je Ecke (4 pro Viereck): Gelenk, Position relativ zum Gelenk (x, y, z), Textur (u, v). */
	final int[] bone;
	final float[] pos, uv;

	private Model(String id, Bone[] bones, int quads, int frames, float fps, byte[] flags, int[] bone, float[] pos, float[] uv) {
		this.id = id;
		this.bones = bones;
		this.quads = quads;
		this.frames = frames;
		this.fps = fps;
		this.flags = flags;
		this.bone = bone;
		this.pos = pos;
		this.uv = uv;
	}

	/** Textur (ohne Ordner und Endung) zum Zeitpunkt t (Sekunden). */
	public String texture(float t) {
		return frames <= 1 ? id : id + "_" + Math.floorMod((int) (t * fps), frames);
	}

	/** Lädt ein Modell aus den Mod-Ressourcen; bei Fehlern gibt es ein leeres Modell statt eines Absturzes. */
	public static Model load(String id) {
		try (InputStream in = Model.class.getResourceAsStream("/assets/levoracosmetics/models/" + id + ".lcm")) {
			if (in == null) throw new IOException("Datei fehlt");
			return read(id, new DataInputStream(new BufferedInputStream(in)));
		} catch (Throwable e) {
			System.err.println("[LevoraCosmetics] Modell " + id + " nicht ladbar: " + e);
			return new Model(id, new Bone[0], 0, 1, 1f, new byte[0], new int[0], new float[0], new float[0]);
		}
	}

	static Model read(String id, DataInputStream in) throws IOException {
		byte[] magic = new byte[4];
		in.readFully(magic);
		if (!"LCM1".equals(new String(magic, StandardCharsets.US_ASCII))) throw new IOException("falsches Format");
		int frames = in.readUnsignedByte(), fps = in.readUnsignedByte();
		float w = in.readUnsignedShort() * 32f, h = in.readUnsignedShort() * 32f;
		Bone[] bones = new Bone[in.readUnsignedByte()];
		for (int i = 0; i < bones.length; i++) {
			byte[] n = new byte[in.readUnsignedByte()];
			in.readFully(n);
			int parent = in.readByte();
			Attach at = Attach.values()[in.readUnsignedByte()];
			float[] v = new float[6];
			for (int k = 0; k < 6; k++) v[k] = in.readFloat();
			bones[i] = new Bone(i, parent, new String(n, StandardCharsets.US_ASCII), at, v);
		}
		int q = in.readUnsignedShort();
		byte[] flags = new byte[q];
		int[] bone = new int[q * 4];
		float[] pos = new float[q * 12], uv = new float[q * 8];
		for (int i = 0; i < q; i++) {
			flags[i] = in.readByte();
			for (int k = 0; k < 4; k++) {
				int c = i * 4 + k;
				bone[c] = in.readUnsignedByte();
				for (int a = 0; a < 3; a++) pos[c * 3 + a] = in.readShort() / 256f;
				uv[c * 2] = in.readUnsignedShort() / w;
				uv[c * 2 + 1] = in.readUnsignedShort() / h;
			}
		}
		return new Model(id, bones, q, frames, fps, flags, bone, pos, uv);
	}
}
