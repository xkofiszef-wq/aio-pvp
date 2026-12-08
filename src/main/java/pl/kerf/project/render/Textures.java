package pl.kerf.project.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
//? if >=26.4 {
/*import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}

/** Rejestracja tekstury z pikseli. 26.4 wywaliło DynamicTexture, więc tam idzie przez TextureResources + ExternalTextureProvider. */
public final class Textures {
	private Textures() {
	}

	public static void register(Identifier id, Supplier<String> label, NativeImage image) {
		//? if >=26.4 {
		/*Minecraft.getInstance().getTextureManager().registerProvider(id,
			new ExternalTextureProvider(TextureResources.from2dImage(label, image), (path, dir) -> { }));
		*///?} else {
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(label, image));
		//?}
	}
}
