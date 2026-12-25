package pl.kerf.project.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import pl.kerf.project.AioPvp;
import pl.kerf.project.mixin.SpriteContentsAccessor;
import pl.kerf.project.module.ColorModule;
import pl.kerf.project.module.Modules;

/**
 * Custom Health / Hunger / XP Color: recolors the sprites of the active resource pack, so the shape, shading and highlights
 * of the pack stay and only the hue changes. Poisoned, withered, frozen and absorption hearts and the food icons
 * of the Hunger effect keep their own colors, because those carry information.
 */
public final class HudColors {
	private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
	private static final Identifier FOOD = Identifier.withDefaultNamespace("hud/food_full");
	private static final Identifier XP = Identifier.withDefaultNamespace("hud/experience_bar_progress");
	/** Paler than this (saturation 0-1) is the bone of the food icon, which keeps its color. */
	private static final float BONE = 0.3F;

	/** Recolored copy of one sprite; another sprite object means that the resource packs were reloaded. */
	private record Copy(TextureAtlasSprite sprite, int color, Identifier texture) {
	}

	private static final Map<Identifier, Copy> COPIES = new HashMap<>();

	private HudColors() {
	}

	/** Texture to draw instead of this heart, or null to leave it alone. */
	public static Identifier heart(Identifier sprite) {
		return switch (sprite.getPath()) {
			case "hud/heart/full", "hud/heart/half", "hud/heart/full_blinking", "hud/heart/half_blinking",
				"hud/heart/hardcore_full", "hud/heart/hardcore_half", "hud/heart/hardcore_full_blinking", "hud/heart/hardcore_half_blinking"
				-> copy(Modules.CUSTOM_HEALTH, sprite, HEART);
			default -> null;
		};
	}

	/** Texture to draw instead of this food icon, or null to leave it alone. */
	public static Identifier food(Identifier sprite) {
		return switch (sprite.getPath()) {
			case "hud/food_full", "hud/food_half" -> copy(Modules.CUSTOM_HUNGER, sprite, FOOD);
			default -> null;
		};
	}

	/** Texture to draw instead of the filled part of the XP bar, or null to leave it alone. */
	public static Identifier xp(Identifier sprite) {
		return sprite.equals(XP) ? copy(Modules.CUSTOM_XP, sprite, XP) : null;
	}

	private static Identifier copy(ColorModule module, Identifier id, Identifier reference) {
		if (!module.on()) {
			return null;
		}

		TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
		TextureAtlasSprite sprite = atlas.getSprite(id);
		int color = module.color.rgb();
		Copy copy = COPIES.get(id);
		if (copy == null || copy.sprite != sprite || copy.color != color) {
			int w = sprite.contents().width();
			int h = sprite.contents().height();
			int[] pixels = recolor(pixels(sprite), pixels(atlas.getSprite(reference)), color, reference.equals(FOOD));
			NativeImage image = new NativeImage(w, h, true);
			for (int i = 0; i < pixels.length; i++) {
				image.setPixel(i % w, i / w, pixels[i]);
			}

			Identifier texture = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "recolored/" + id.getPath());
			Textures.register(texture, () -> "Kerf Client " + texture, image);
			copy = new Copy(sprite, color, texture);
			COPIES.put(id, copy);
		}

		return copy.texture;
	}

	/** shortcut: first frame only, animated pack sprites stand still; copy all frames when a pack needs it. */
	private static int[] pixels(TextureAtlasSprite sprite) {
		int w = sprite.contents().width();
		NativeImage image = ((SpriteContentsAccessor) sprite.contents()).aio$image();
		int[] argb = new int[w * sprite.contents().height()];
		for (int i = 0; i < argb.length; i++) {
			argb[i] = image.getPixel(i % w, i / w);
		}

		return argb;
	}

	/**
	 * Swaps the hue for the chosen color. The brightness of each pixel stays relative to the brightest colored pixel of the reference
	 * sprite and pale pixels stay pale, so shading, highlights and the damage flash still read. All pixels are ARGB.
	 */
	public static int[] recolor(int[] argb, int[] reference, int color, boolean keepBone) {
		float topSaturation = 0.0F;
		for (int c : reference) {
			if (c >>> 24 != 0 && value(c) >= 90) {
				topSaturation = Math.max(topSaturation, saturation(c));
			}
		}

		int topValue = 0;
		for (int c : reference) {
			if (c >>> 24 != 0 && value(c) >= 90 && saturation(c) >= topSaturation * 0.6F) {
				topValue = Math.max(topValue, value(c));
			}
		}

		int[] out = new int[argb.length];
		for (int i = 0; i < argb.length; i++) {
			int c = argb[i];
			float saturation = saturation(c);
			// In a gray pack every pixel is pale, so there the whole icon takes the color.
			boolean gray = topSaturation < 0.15F;
			if (keepBone && !gray && saturation < BONE) {
				out[i] = c;
				continue;
			}

			float amount = gray ? 1.0F : Math.min(1.0F, saturation / (topSaturation * 0.7F));
			float light = Math.min(1.0F, value(c) / (float) (topValue == 0 ? 255 : topValue));
			int pixel = c & 0xFF000000;
			for (int shift = 0; shift <= 16; shift += 8) {
				pixel |= Math.round(light * (255.0F + amount * ((color >> shift & 0xFF) - 255.0F))) << shift;
			}

			out[i] = pixel;
		}

		return out;
	}

	private static int value(int c) {
		return Math.max(c >> 16 & 0xFF, Math.max(c >> 8 & 0xFF, c & 0xFF));
	}

	private static float saturation(int c) {
		int value = value(c);
		return value == 0 ? 0.0F : (value - Math.min(c >> 16 & 0xFF, Math.min(c >> 8 & 0xFF, c & 0xFF))) / (float) value;
	}
}
