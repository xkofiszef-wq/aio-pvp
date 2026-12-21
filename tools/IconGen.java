import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.imageio.ImageIO;

/**
 * Ikony menu "Panel": białe ikony liniowe 64x64 z wygładzaniem, po jednej na moduł, kategorię i narzędzie.
 * Gra rysuje je w rozdzielczości ekranu z filtrowaniem i koloruje przy rysowaniu, więc są gładkie przy każdej skali.
 * Uruchomienie (z katalogu repo): java tools/IconGen.java
 */
public final class IconGen {
	private static final int S = 64;
	private static final float W = 6.5F;
	/** Wypełnienie zamkniętych kształtów: półprzezroczysta biel (gra koloruje ikonę kolorem kategorii, więc to jaśniejsze wnętrze). Ikony interfejsu (tool_) bez wypełnienia. */
	private static final Color FILL = new Color(255, 255, 255, 72);
	private static boolean fill;
	private static Graphics2D g;

	public static void main(String[] args) throws Exception {
		Map<String, Consumer<Graphics2D>> icons = new LinkedHashMap<>();

		// Kategorie i narzędzia.
		icons.put("cat_all", x -> { box(10, 10, 18, 18, 4); box(36, 10, 18, 18, 4); box(10, 36, 18, 18, 4); box(36, 36, 18, 18, 4); });
		icons.put("cat_favorites", x -> star(32, 33, 23, 10));
		icons.put("cat_hud", x -> { box(8, 12, 48, 32, 5); line(24, 52, 40, 52); line(32, 44, 32, 52); });
		icons.put("cat_combat", x -> sword(14, 50, 50, 14));
		icons.put("cat_visuals", x -> eye());
		icons.put("cat_items", x -> cube());
		icons.put("cat_misc", x -> { dot(16, 32, 4); dot(32, 32, 4); dot(48, 32, 4); });
		icons.put("tool_party", x -> { person(22, 24, 8); person(42, 24, 8); });
		icons.put("tool_waypoints", x -> pin(32, 30));
		icons.put("tool_hud_editor", x -> { box(8, 8, 48, 48, 5); box(14, 14, 16, 10, 2); box(36, 40, 14, 10, 2); });
		icons.put("tool_profiles", x -> person(32, 26, 11));
		icons.put("tool_settings", x -> gear());
		icons.put("tool_close", x -> { thick(8); line(14, 14, 50, 50); line(50, 14, 14, 50); });
		icons.put("tool_check", x -> { thick(9); path(p -> { p.moveTo(12, 34); p.lineTo(26, 48); p.lineTo(52, 18); }); });
		icons.put("tool_back", x -> { thick(7); line(52, 32, 12, 32); path(p -> { p.moveTo(28, 14); p.lineTo(10, 32); p.lineTo(28, 50); }); });
		icons.put("tool_search", x -> { thick(7); circle(27, 27, 16); line(39, 39, 54, 54); });
		icons.put("combo", x -> { path(p -> { p.moveTo(10, 46); p.lineTo(22, 22); p.lineTo(34, 46); p.closePath(); }); path(p -> { p.moveTo(30, 40); p.lineTo(42, 16); p.lineTo(54, 40); p.closePath(); }); });
		icons.put("speedometer", x -> { arc(32, 40, 24, 0, 180); line(32, 40, 46, 22); dot(32, 40, 4); line(10, 52, 54, 52); });
		icons.put("server_address", x -> { box(10, 8, 44, 18, 4); box(10, 34, 44, 18, 4); dot(20, 17, 3); dot(20, 43, 3); line(30, 17, 44, 17); line(30, 43, 44, 43); });
		icons.put("stopwatch", x -> { circle(32, 36, 20); line(32, 36, 32, 24); line(26, 8, 38, 8); line(32, 8, 32, 16); line(48, 18, 52, 14); });
		icons.put("hide", x -> { path(p -> { p.moveTo(6, 32); p.quadTo(32, 8, 58, 32); p.quadTo(32, 56, 6, 32); p.closePath(); }); circle(32, 32, 8); slash(); });
		icons.put("world_color", x -> { circle(32, 32, 24); path(p -> { p.moveTo(32, 8); p.lineTo(32, 56); }); dot(22, 24, 4); dot(22, 40, 4); });
		icons.put("fog", x -> { line(8, 18, 48, 18); line(16, 30, 56, 30); line(8, 42, 44, 42); line(20, 54, 56, 54); });
		icons.put("time_weather", x -> { circle(24, 24, 10); line(24, 4, 24, 8); line(4, 24, 8, 24); line(10, 10, 13, 13); box(22, 34, 36, 18, 9); });
		icons.put("light_overlay", x -> { box(8, 8, 48, 48, 4); line(20, 20, 44, 44); line(44, 20, 20, 44); });
		icons.put("damage_tint", x -> { box(6, 10, 52, 44, 6); path(p -> { p.moveTo(32, 44); p.curveTo(14, 32, 20, 18, 32, 26); p.curveTo(44, 18, 50, 32, 32, 44); p.closePath(); }); });
		icons.put("item_physics", x -> { path(p -> { p.moveTo(32, 8); p.lineTo(54, 20); p.lineTo(54, 44); p.lineTo(32, 56); p.lineTo(10, 44); p.lineTo(10, 20); p.closePath(); }); line(10, 20, 32, 32); line(54, 20, 32, 32); line(32, 32, 32, 56); });
		icons.put("tnt_timer", x -> { box(10, 22, 44, 34, 3); line(10, 34, 54, 34); line(10, 44, 54, 44); line(32, 22, 32, 12); dot(36, 8, 4); });
		icons.put("inventory_blur", x -> { box(8, 12, 48, 40, 5); box(16, 20, 14, 14, 3); box(34, 20, 14, 14, 3); line(18, 44, 46, 44); });
		icons.put("entity_distance", x -> { person(16, 24, 8); person(46, 30, 5); line(26, 52, 58, 52); line(52, 48, 58, 52); line(52, 56, 58, 52); });
		icons.put("auto_reconnect", x -> { arc(32, 32, 20, 30, 280); path(p -> { p.moveTo(50, 12); p.lineTo(50, 24); p.lineTo(38, 24); }); });
		icons.put("unfocused_fps", x -> { box(8, 10, 48, 34, 4); line(22, 54, 42, 54); line(32, 44, 32, 54); line(18, 18, 46, 36); });
		icons.put("tool_prev", x -> { thick(8); path(p -> { p.moveTo(40, 12); p.lineTo(20, 32); p.lineTo(40, 52); }); });
		icons.put("tool_next", x -> { thick(8); path(p -> { p.moveTo(24, 12); p.lineTo(44, 32); p.lineTo(24, 52); }); });

		// HUD.
		icons.put("armor_hud", x -> path(p -> { p.moveTo(20, 10); p.lineTo(10, 16); p.lineTo(14, 28); p.lineTo(18, 26); p.lineTo(18, 54); p.lineTo(46, 54); p.lineTo(46, 26); p.lineTo(50, 28); p.lineTo(54, 16); p.lineTo(44, 10); p.lineTo(38, 16); p.lineTo(26, 16); p.closePath(); }));
		icons.put("item_preview", x -> { box(10, 10, 20, 20, 3); box(34, 10, 20, 20, 3); box(10, 34, 20, 20, 3); circle(44, 44, 9); });
		icons.put("potion_status", x -> flask(false));
		icons.put("key_overlay", x -> { box(10, 14, 44, 38, 6); line(24, 26, 28, 24); line(28, 24, 28, 42); line(23, 42, 33, 42); line(38, 30, 46, 30); });
		icons.put("elytra_pitch", x -> { path(p -> { p.moveTo(32, 18); p.curveTo(22, 20, 12, 30, 10, 46); p.curveTo(18, 40, 26, 38, 32, 40); }); path(p -> { p.moveTo(32, 18); p.curveTo(42, 20, 52, 30, 54, 46); p.curveTo(46, 40, 38, 38, 32, 40); }); });
		icons.put("bow_pitch", x -> { arc(18, 32, 26, -70, 140); line(27, 8, 27, 56); line(14, 32, 54, 32); line(48, 27, 54, 32); line(48, 37, 54, 32); });
		icons.put("coordinates", x -> { line(16, 48, 16, 12); line(16, 48, 52, 48); line(16, 48, 34, 32); line(11, 17, 16, 12); line(21, 17, 16, 12); line(47, 43, 52, 48); line(47, 53, 52, 48); });
		icons.put("fps", x -> { arc(32, 38, 24, 0, 180); line(32, 38, 44, 24); dot(32, 38, 4); });
		icons.put("ping", x -> { bar(12, 44, 8, 10); bar(26, 34, 8, 20); bar(40, 22, 8, 32); });
		icons.put("cps", x -> { g.draw(new RoundRectangle2D.Float(18, 8, 28, 48, 26, 26)); line(32, 8, 32, 26); line(18, 26, 46, 26); });
		icons.put("reach_display", x -> { line(10, 32, 54, 32); line(10, 22, 10, 42); line(54, 22, 54, 42); line(16, 26, 10, 32); line(16, 38, 10, 32); line(48, 26, 54, 32); line(48, 38, 54, 32); });
		icons.put("day", x -> { circle(32, 32, 10); for (int i = 0; i < 8; i++) { double a = Math.PI / 4 * i; line(32 + Math.cos(a) * 17, 32 + Math.sin(a) * 17, 32 + Math.cos(a) * 24, 32 + Math.sin(a) * 24); } });
		icons.put("clock", x -> { circle(32, 32, 22); line(32, 32, 32, 18); line(32, 32, 42, 38); });
		icons.put("sprint_status", x -> { path(p -> { p.moveTo(14, 16); p.lineTo(30, 32); p.lineTo(14, 48); }); path(p -> { p.moveTo(32, 16); p.lineTo(48, 32); p.lineTo(32, 48); }); });
		icons.put("lag_detector", x -> { path(p -> { p.moveTo(32, 8); p.lineTo(56, 52); p.lineTo(8, 52); p.closePath(); }); line(32, 24, 32, 38); dot(32, 45, 3); });
		icons.put("compass", x -> { circle(32, 32, 23); path(p -> { p.moveTo(32, 16); p.lineTo(38, 32); p.lineTo(32, 48); p.lineTo(26, 32); p.closePath(); }); });
		icons.put("media", x -> { line(26, 46, 26, 14); line(26, 14, 48, 10); line(48, 10, 48, 40); circle(20, 46, 7); circle(42, 40, 7); });
		icons.put("party_vote", x -> { box(10, 10, 44, 44, 6); path(p -> { p.moveTo(20, 32); p.lineTo(29, 41); p.lineTo(45, 23); }); });
		icons.put("party_notes", x -> { box(14, 8, 36, 48, 4); line(22, 22, 42, 22); line(22, 32, 42, 32); line(22, 42, 34, 42); });
		icons.put("party_list", x -> { person(18, 26, 7); person(32, 22, 8); person(46, 26, 7); });
		icons.put("hud_tweaker", x -> { box(8, 8, 48, 48, 5); line(8, 22, 56, 22); line(24, 22, 24, 56); });
		icons.put("saturation", x -> path(p -> { p.moveTo(32, 8); p.curveTo(44, 24, 50, 32, 50, 40); p.curveTo(50, 50, 42, 56, 32, 56); p.curveTo(22, 56, 14, 50, 14, 40); p.curveTo(14, 32, 20, 24, 32, 8); p.closePath(); }));
		icons.put("locator_bar", x -> { line(8, 44, 56, 44); pin(36, 24); line(18, 40, 18, 48); });

		// Combat.
		icons.put("crosshair", x -> { circle(32, 32, 16); line(32, 6, 32, 20); line(32, 44, 32, 58); line(6, 32, 20, 32); line(44, 32, 58, 32); });
		icons.put("hitboxes", x -> { dashedBox(12, 8, 40, 48); person(32, 26, 7); });
		icons.put("hit_color", x -> { sword(12, 52, 40, 24); for (int i = 0; i < 4; i++) { double a = -Math.PI / 4 + Math.PI / 6 * i - 0.6; line(46 + Math.cos(a) * 6, 18 + Math.sin(a) * 6, 46 + Math.cos(a) * 14, 18 + Math.sin(a) * 14); } });
		icons.put("health", x -> heart());
		icons.put("enemy_info", x -> { path(p -> { p.moveTo(26, 8); p.lineTo(42, 14); p.lineTo(42, 28); p.curveTo(42, 40, 34, 47, 26, 52); p.curveTo(18, 47, 10, 40, 10, 28); p.lineTo(10, 14); p.closePath(); }); circle(46, 46, 10); dot(46, 46, 3); });
		icons.put("fight_report", x -> { box(12, 8, 40, 48, 4); bar(20, 36, 6, 12); bar(29, 26, 6, 22); bar(38, 30, 6, 18); });
		icons.put("instant_hit", x -> path(p -> { p.moveTo(36, 6); p.lineTo(16, 36); p.lineTo(30, 36); p.lineTo(26, 58); p.lineTo(48, 26); p.lineTo(34, 26); p.closePath(); }));
		icons.put("damage_calc", x -> { box(14, 8, 36, 48, 5); box(20, 14, 24, 10, 2); dot(24, 34, 3); dot(32, 34, 3); dot(40, 34, 3); dot(24, 44, 3); dot(32, 44, 3); dot(40, 44, 3); });
		icons.put("cooldown_fix", x -> { line(18, 8, 46, 8); line(18, 56, 46, 56); path(p -> { p.moveTo(20, 8); p.lineTo(20, 18); p.lineTo(32, 32); p.lineTo(20, 46); p.lineTo(20, 56); }); path(p -> { p.moveTo(44, 8); p.lineTo(44, 18); p.lineTo(32, 32); p.lineTo(44, 46); p.lineTo(44, 56); }); });

		// Visuals.
		icons.put("low_fire", x -> { flame(32, 54, 0.75); line(10, 56, 54, 56); });
		icons.put("no_potion_particles", x -> { flask(true); slash(); });
		icons.put("no_explosion_particles", x -> { star(32, 32, 22, 12); slash(); });
		icons.put("fullbright", x -> { circle(32, 26, 15); line(26, 44, 38, 44); line(27, 51, 37, 51); });
		icons.put("block_outline", x -> cube());
		icons.put("nametags", x -> { path(p -> { p.moveTo(8, 32); p.lineTo(22, 16); p.lineTo(56, 16); p.lineTo(56, 48); p.lineTo(22, 48); p.closePath(); }); dot(22, 32, 3); });
		icons.put("own_name", x -> { box(14, 6, 36, 12, 3); person(32, 34, 9); });
		icons.put("no_camera_shake", x -> { box(8, 18, 40, 30, 5); path(p -> { p.moveTo(48, 28); p.lineTo(58, 22); p.lineTo(58, 44); p.lineTo(48, 38); }); line(16, 56, 40, 56); });
		icons.put("motion_blur", x -> { circle(40, 32, 14); line(6, 24, 20, 24); line(4, 32, 22, 32); line(6, 40, 20, 40); });
		icons.put("clear_view", x -> eye());
		icons.put("freelook", x -> { eye(); arc(32, 32, 28, 200, 70); line(8, 40, 6, 32); });
		icons.put("optimization", x -> { arc(32, 40, 24, 0, 180); line(32, 40, 18, 24); line(8, 40, 14, 40); line(50, 40, 56, 40); });

		// Items.
		icons.put("view_model", x -> { sword(10, 54, 44, 20); box(36, 36, 20, 20, 4); });
		icons.put("shield", x -> path(p -> { p.moveTo(32, 6); p.lineTo(52, 14); p.lineTo(52, 30); p.curveTo(52, 44, 42, 52, 32, 58); p.curveTo(22, 52, 12, 44, 12, 30); p.lineTo(12, 14); p.closePath(); }));
		icons.put("totem", x -> { box(22, 6, 20, 16, 3); line(14, 30, 50, 30); box(24, 22, 16, 22, 3); line(26, 44, 26, 58); line(38, 44, 38, 58); });
		icons.put("boat_view", x -> { path(p -> { p.moveTo(6, 32); p.lineTo(58, 32); p.lineTo(50, 48); p.lineTo(14, 48); p.closePath(); }); line(32, 32, 32, 10); line(20, 14, 44, 26); });
		icons.put("fast_xp", x -> { circle(24, 36, 14); path(p -> { p.moveTo(40, 14); p.lineTo(48, 22); p.lineTo(56, 14); }); path(p -> { p.moveTo(40, 26); p.lineTo(48, 34); p.lineTo(56, 26); }); });
		icons.put("invisible_hand", x -> { dashedBox(14, 14, 36, 40); line(22, 14, 22, 6); line(32, 14, 32, 4); line(42, 14, 42, 6); });
		icons.put("old_animations", x -> { sword(12, 52, 46, 18); arc(32, 32, 26, 120, 120); });

		// Misc.
		icons.put("chat_history", x -> { path(p -> { p.moveTo(10, 12); p.lineTo(54, 12); p.lineTo(54, 42); p.lineTo(26, 42); p.lineTo(14, 54); p.lineTo(16, 42); p.lineTo(10, 42); p.closePath(); }); line(20, 22, 44, 22); line(20, 32, 36, 32); });
		icons.put("no_sign_gui", x -> { box(10, 10, 44, 28, 4); line(32, 38, 32, 56); slash(); });
		icons.put("waypoints", x -> pin(32, 30));
		icons.put("markers", x -> { line(16, 8, 16, 58); path(p -> { p.moveTo(16, 10); p.lineTo(50, 18); p.lineTo(16, 30); }); });
		icons.put("party", x -> { person(22, 24, 8); person(42, 24, 8); });
		icons.put("sounds", x -> { path(p -> { p.moveTo(8, 24); p.lineTo(18, 24); p.lineTo(30, 12); p.lineTo(30, 52); p.lineTo(18, 40); p.lineTo(8, 40); p.closePath(); }); arc(30, 32, 12, -50, 100); arc(30, 32, 22, -50, 100); });
		icons.put("command_keys", x -> { box(6, 18, 52, 30, 5); for (int i = 0; i < 4; i++) { dot(16 + i * 11, 28, 2.5); } line(20, 38, 44, 38); });
		icons.put("gui_theme", x -> gear());
		icons.put("item_tracker", x -> { line(32, 4, 32, 22); path(p -> { p.moveTo(32, 24); p.lineTo(46, 38); p.lineTo(32, 56); p.lineTo(18, 38); p.closePath(); }); line(18, 38, 46, 38); line(8, 14, 14, 20); line(56, 14, 50, 20); });
		icons.put("chat_tweaks", x -> { path(p -> { p.moveTo(6, 10); p.lineTo(50, 10); p.lineTo(50, 38); p.lineTo(24, 38); p.lineTo(12, 50); p.lineTo(14, 38); p.lineTo(6, 38); p.closePath(); }); line(14, 20, 30, 20); line(14, 29, 24, 29); circle(48, 44, 12); line(48, 44, 48, 37); line(48, 44, 53, 47); });
		icons.put("hotbar_guard", x -> { box(4, 26, 16, 16, 3); box(24, 26, 16, 16, 3); box(44, 26, 16, 16, 3); line(32, 8, 32, 18); path(p -> { p.moveTo(26, 13); p.lineTo(32, 19); p.lineTo(38, 13); }); line(4, 52, 60, 52); });
		icons.put("quick_move", x -> { box(8, 30, 48, 26, 4); line(8, 40, 56, 40); line(32, 40, 32, 46); line(32, 4, 32, 22); path(p -> { p.moveTo(24, 15); p.lineTo(32, 23); p.lineTo(40, 15); }); });
		icons.put("enchant_preview", x -> { box(8, 24, 48, 32, 4); line(32, 24, 32, 56); line(15, 35, 26, 35); line(15, 44, 26, 44); line(38, 35, 49, 35); line(38, 44, 49, 44); star(32, 12, 9, 4); });
		icons.put("custom_f3", x -> { box(6, 10, 52, 44, 4); line(14, 22, 30, 22); line(14, 32, 44, 32); line(14, 42, 36, 42); });
		icons.put("nick_alarm", x -> { path(p -> { p.moveTo(32, 6); p.lineTo(59, 54); p.lineTo(5, 54); p.closePath(); }); line(32, 22, 32, 38); line(32, 45, 32, 46); });
		icons.put("tooltips", x -> { path(p -> { p.moveTo(8, 8); p.lineTo(56, 8); p.lineTo(56, 42); p.lineTo(22, 42); p.lineTo(14, 52); p.lineTo(14, 42); p.lineTo(8, 42); p.closePath(); }); line(16, 18, 48, 18); line(16, 26, 40, 26); line(16, 34, 30, 34); });

		File out = new File(args.length > 0 ? args[0] : "src/main/resources/assets/aio_pvp/textures/gui/icons");
		out.mkdirs();
		for (Map.Entry<String, Consumer<Graphics2D>> icon : icons.entrySet()) {
			BufferedImage image = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
			g = image.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g.setColor(Color.WHITE);
			fill = !icon.getKey().startsWith("tool_");
			g.setStroke(new BasicStroke(W, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			icon.getValue().accept(g);
			g.dispose();
			ImageIO.write(image, "png", new File(out, icon.getKey() + ".png"));
			// "blur": gra rysuje ikonę z filtrowaniem liniowym (gładko), a nie piksel w piksel.
			java.nio.file.Files.writeString(new File(out, icon.getKey() + ".png.mcmeta").toPath(), "{\"texture\": {\"blur\": true, \"clamp\": true}}\n");
		}

		System.out.println(icons.size() + " icons -> " + out);
	}

	// --- prymitywy ---

	/** Grubsza kreska dla małych ikon interfejsu (krzyżyk, ptaszek, strzałka), żeby nie znikały przy 6-10 px. */
	private static void thick(float width) {
		g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
	}

	private static void line(double x1, double y1, double x2, double y2) {
		g.draw(new Line2D.Double(x1, y1, x2, y2));
	}

	private static void box(double x, double y, double w, double h, double r) {
		fillShape(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
		g.draw(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
	}

	private static void bar(double x, double y, double w, double h) {
		g.fill(new RoundRectangle2D.Double(x, y, w, h, 3, 3));
	}

	private static void circle(double cx, double cy, double r) {
		fillShape(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
		g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
	}

	private static void dot(double cx, double cy, double r) {
		g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
	}

	private static void arc(double cx, double cy, double r, double start, double extent) {
		g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, start, extent, Arc2D.OPEN));
	}

	private static void path(Consumer<Path2D> shape) {
		GeneralPath p = new GeneralPath();
		shape.accept(p);
		if (closed(p)) {
			fillShape(p);
		}

		g.draw(p);
	}

	private static void fillShape(java.awt.Shape shape) {
		if (fill) {
			Color old = g.getColor();
			g.setColor(FILL);
			g.fill(shape);
			g.setColor(old);
		}
	}

	/** Ścieżka zamknięta (closePath): ma wnętrze do wypełnienia; otwarte linie (strzałki, łuki) nie. */
	private static boolean closed(Path2D p) {
		for (java.awt.geom.PathIterator it = p.getPathIterator(null); !it.isDone(); it.next()) {
			if (it.currentSegment(new double[6]) == java.awt.geom.PathIterator.SEG_CLOSE) {
				return true;
			}
		}

		return false;
	}

	private static void slash() {
		line(10, 54, 54, 10);
	}

	private static void dashedBox(float x, float y, float w, float h) {
		var old = g.getStroke();
		g.setStroke(new BasicStroke(W, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10.0F, new float[] {6.0F, 8.0F}, 0.0F));
		box(x, y, w, h, 4);
		g.setStroke(old);
	}

	private static void star(double cx, double cy, double outer, double inner) {
		path(p -> {
			for (int i = 0; i < 10; i++) {
				double r = i % 2 == 0 ? outer : inner;
				double a = -Math.PI / 2 + Math.PI / 5 * i;
				if (i == 0) {
					p.moveTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
				} else {
					p.lineTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
				}
			}

			p.closePath();
		});
	}

	private static void sword(double x1, double y1, double x2, double y2) {
		line(x1, y1, x2, y2);
		double mx = x1 + (x2 - x1) * 0.25;
		double my = y1 + (y2 - y1) * 0.25;
		double nx = -(y2 - y1);
		double ny = x2 - x1;
		double len = Math.hypot(nx, ny);
		line(mx - nx / len * 9, my - ny / len * 9, mx + nx / len * 9, my + ny / len * 9);
	}

	private static void person(double cx, double cy, double r) {
		circle(cx, cy - r * 0.6, r * 0.75);
		arc(cx, cy + r * 1.9, r * 1.4, 20, 140);
	}

	private static void pin(double cx, double cy) {
		path(p -> {
			p.moveTo(cx, cy + 26);
			p.curveTo(cx - 6, cy + 14, cx - 16, cy + 6, cx - 16, cy - 6);
			p.curveTo(cx - 16, cy - 16, cx - 8, cy - 22, cx, cy - 22);
			p.curveTo(cx + 8, cy - 22, cx + 16, cy - 16, cx + 16, cy - 6);
			p.curveTo(cx + 16, cy + 6, cx + 6, cy + 14, cx, cy + 26);
		});
		circle(cx, cy - 6, 5);
	}

	private static void eye() {
		path(p -> { p.moveTo(6, 32); p.curveTo(18, 14, 46, 14, 58, 32); p.curveTo(46, 50, 18, 50, 6, 32); p.closePath(); });
		circle(32, 32, 8);
	}

	private static void cube() {
		path(p -> { p.moveTo(32, 8); p.lineTo(54, 20); p.lineTo(54, 44); p.lineTo(32, 56); p.lineTo(10, 44); p.lineTo(10, 20); p.closePath(); });
		path(p -> { p.moveTo(10, 20); p.lineTo(32, 32); p.lineTo(54, 20); });
		line(32, 32, 32, 56);
	}

	private static void heart() {
		path(p -> {
			p.moveTo(32, 54);
			p.curveTo(18, 44, 8, 34, 8, 22);
			p.curveTo(8, 14, 14, 9, 21, 9);
			p.curveTo(26, 9, 30, 12, 32, 16);
			p.curveTo(34, 12, 38, 9, 43, 9);
			p.curveTo(50, 9, 56, 14, 56, 22);
			p.curveTo(56, 34, 46, 44, 32, 54);
			p.closePath();
		});
	}

	private static void flask(boolean small) {
		path(p -> { p.moveTo(26, 8); p.lineTo(38, 8); p.moveTo(28, 8); p.lineTo(28, 24); p.lineTo(14, 48); p.curveTo(12, 53, 15, 56, 20, 56); p.lineTo(44, 56); p.curveTo(49, 56, 52, 53, 50, 48); p.lineTo(36, 24); p.lineTo(36, 8); });
		if (!small) {
			line(20, 42, 44, 42);
		}
	}

	private static void flame(double cx, double base, double k) {
		path(p -> {
			p.moveTo(cx, base);
			p.curveTo(cx - 18 * k, base, cx - 20 * k, base - 22 * k, cx - 8 * k, base - 34 * k);
			p.curveTo(cx - 6 * k, base - 24 * k, cx, base - 22 * k, cx + 2 * k, base - 46 * k);
			p.curveTo(cx + 16 * k, base - 34 * k, cx + 20 * k, base - 20 * k, cx + 16 * k, base - 10 * k);
			p.curveTo(cx + 12 * k, base - 2 * k, cx + 6 * k, base, cx, base);
		});
	}

	private static void gear() {
		circle(32, 32, 9);
		path(p -> {
			for (int i = 0; i < 16; i++) {
				double r = i % 2 == 0 ? 24 : 18;
				double a = Math.PI / 8 * i;
				if (i == 0) {
					p.moveTo(32 + Math.cos(a) * r, 32 + Math.sin(a) * r);
				} else {
					p.lineTo(32 + Math.cos(a) * r, 32 + Math.sin(a) * r);
				}
			}

			p.closePath();
		});
	}
}
