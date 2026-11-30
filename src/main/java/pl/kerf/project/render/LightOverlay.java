package pl.kerf.project.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import pl.kerf.project.module.Modules;

/** Light Overlay: krzyżyki na blokach, na których przy obecnym świetle mogą się pojawić moby. */
public final class LightOverlay {
	private static final int RED = 0xFFFF3030;
	private static final int YELLOW = 0xFFFFD030;
	/** Skan co 10 klatek; między skanami rysujemy z listy (pełny skan zasięgu 16 to ~14 tys. bloków). */
	private static final int SCAN_EVERY = 10;
	private static final List<long[]> SPOTS = new ArrayList<>();
	private static int countdown;

	private LightOverlay() {
	}

	public static void submit(Minecraft client) {
		if (--countdown <= 0) {
			countdown = SCAN_EVERY;
			scan(client);
		}

		for (long[] spot : SPOTS) {
			BlockPos pos = BlockPos.of(spot[0]);
			int color = spot[1] == 0L ? RED : YELLOW;
			double y = pos.getY() + 0.02;
			Gizmos.line(new Vec3(pos.getX() + 0.2, y, pos.getZ() + 0.2), new Vec3(pos.getX() + 0.8, y, pos.getZ() + 0.8), color, 2.0F);
			Gizmos.line(new Vec3(pos.getX() + 0.8, y, pos.getZ() + 0.2), new Vec3(pos.getX() + 0.2, y, pos.getZ() + 0.8), color, 2.0F);
		}
	}

	// shortcut: przybliżenie zasad spawnu (pełny blok pod spodem, puste miejsce, światło bloków 0), bez typów mobów i biomów.
	private static void scan(Minecraft client) {
		SPOTS.clear();
		int r = Modules.LIGHT_OVERLAY.radius.i();
		boolean night = Modules.LIGHT_OVERLAY.night.on();
		BlockPos center = client.player.blockPosition();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dy = -8; dy <= 4; dy++) {
					pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
					BlockState state = client.level.getBlockState(pos);
					if (!state.getCollisionShape(client.level, pos).isEmpty() || !state.getFluidState().isEmpty()) {
						continue;
					}

					below.setWithOffset(pos, Direction.DOWN);
					if (!client.level.getBlockState(below).isFaceSturdy(client.level, below, Direction.UP)
						|| client.level.getBrightness(LightLayer.BLOCK, pos) > 0) {
						continue;
					}

					boolean sky = client.level.getBrightness(LightLayer.SKY, pos) > 7;
					if (!sky || night) {
						SPOTS.add(new long[] {pos.asLong(), sky ? 1L : 0L});
					}
				}
			}
		}
	}
}
