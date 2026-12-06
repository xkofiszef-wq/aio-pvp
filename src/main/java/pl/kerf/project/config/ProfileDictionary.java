package pl.kerf.project.config;

import java.nio.charset.StandardCharsets;

/**
 * Słownik kompresji kodów profili AIO2-: nazwy modułów i ustawień znane w wersji 1.0.74, najczęstsze na końcu.
 * NIE ZMIENIAJ tej stałej: kod AIO2- wygenerowany ze starym słownikiem przestałby się rozpakowywać.
 * Nowsze moduły po prostu nie ma tu, więc ich nazwy zajmują w kodzie trochę więcej miejsca.
 */
final class ProfileDictionary {
	static final byte[] BYTES = (
		"{\"n\":\"\",\"d\":{\"always_names\":\"anim_fix\":\"animate_only_visible\":\"anti_amethyst\":\"anti_break\":\"anti_str"
		+ 		"ip\":\"armor\":\"armor_hud\":\"artist_color\":\"author\":\"auto_reconnect\":\"beacon\":\"beacon_width\":\"beam_width"
		+ 		"\":\"behavior\":\"below\":\"block_outline\":\"boat_view\":\"bobber\":\"border\":\"border_color\":\"brackets\":\"break_"
		+ 		"limit\":\"brightness\":\"brush\":\"button_background\":\"card_style\":\"chat\":\"chat_history\":\"clear_view\":\"clo"
		+ 		"ck\":\"colored\":\"combo\":\"command_keys\":\"compass\":\"coordinates\":\"cps\":\"crit\":\"crosshair\":\"custom\":\"cust"
		+ 		"om_accent\":\"damage_calc\":\"damage_tint\":\"day\":\"death_animation\":\"death_counter\":\"death_waypoint\":\"dea"
		+ 		"ths\":\"debug_log\":\"delay\":\"delay_fix\":\"direction\":\"distance\":\"edge\":\"entity_culling\":\"entity_distance"
		+ 		"\":\"entity_fire\":\"environment\":\"eyes\":\"fast_xp\":\"favorites\":\"fight_report\":\"fill\":\"fill_enabled\":\"fog"
		+ 		"\":\"fog_occlusion\":\"food_preview\":\"format\":\"fps\":\"frame_maps\":\"freelook\":\"frost\":\"fullbright\":\"ground"
		+ 		"_arrows\":\"gui_theme\":\"head_distance\":\"head_fade\":\"head_name\":\"head_size\":\"heads\":\"health\":\"hide\":\"hi"
		+ 		"de_ambient\":\"hide_idle\":\"hide_zero\":\"hit_color\":\"hitboxes\":\"hostile_color\":\"hotbar\":\"hotbar_lift\":\"h"
		+ 		"our\":\"hud_caching\":\"hud_tweaker\":\"icons\":\"in_wall\":\"info\":\"instant_hit\":\"inventory_blur\":\"inventory_"
		+ 		"move\":\"inventory_viewer\":\"invisible_hand\":\"item_physics\":\"item_preview\":\"items\":\"key_mode\":\"key_over"
		+ 		"lay\":\"label\":\"label_background\":\"label_background_color\":\"label_size\":\"lag_detector\":\"language\":\"lav"
		+ 		"a_fog\":\"lava_particles\":\"leader\":\"light_overlay\":\"limit\":\"lines\":\"locator_bar\":\"low_fire\":\"maps_only"
		+ 		"\":\"marker\":\"markers\":\"max_width\":\"media\":\"member_heads\":\"menu_opacity\":\"menu_scale\":\"mob_color\":\"mob"
		+ 		"s\":\"motion_blur\":\"names\":\"nametags\":\"next_color\":\"night\":\"no_attack_dip\":\"no_error_context\":\"no_poti"
		+ 		"on_particles\":\"offset\":\"offset_y\":\"old_animations\":\"optimization\":\"other\":\"other_color\":\"others\":\"ow"
		+ 		"n_only\":\"owner_suffix\":\"panel_acrylic\":\"party\":\"party_list\":\"party_notes\":\"party_vote\":\"passive\":\"pe"
		+ 		"rsonal_notes\":\"ping\":\"pixels\":\"play_background\":\"play_color\":\"player_color\":\"position_interval\":\"pot"
		+ 		"ion_status\":\"prev_color\":\"prot_chest\":\"prot_feet\":\"prot_head\":\"prot_legs\":\"pumpkin\":\"radius\":\"reach_"
		+ 		"display\":\"recolor\":\"remember_risky\":\"resistance\":\"saved_party\":\"send_gap\":\"server_address\":\"shadow\":"
		+ 		"\"shared\":\"sharpness\":\"shield\":\"shiny_potions\":\"show_art\":\"show_block\":\"show_controls\":\"show_coordina"
		+ 		"tes\":\"show_description\":\"show_distance\":\"show_name\":\"show_owner\":\"size\":\"sleep_timer\":\"smooth_font\":"
		+ 		"\"sounds\":\"span\":\"spawner\":\"speedometer\":\"splash\":\"sprint_status\":\"spyglass\":\"stopwatch\":\"stuck_arrow"
		+ 		"s\":\"survival\":\"swap_labels\":\"sword_block\":\"target_color\":\"target_pixels\":\"targets\":\"text_shadow\":\"th"
		+ 		"eme\":\"time\":\"time_weather\":\"title_color\":\"tnt_timer\":\"totem\":\"unfocused_fps\":\"value_color\":\"view\":\"v"
		+ 		"iew_model\":\"volume\":\"vote_animation\":\"vote_background\":\"vote_no_color\":\"vote_rounding\":\"vote_sound\":"
		+ 		"\"vote_style\":\"vote_yes_color\":\"warning\":\"water_fog\":\"waypoints\":\"weapon\":\"weather\":\"whisper_command\""
		+ 		":\"white_text\":\"world_color\":\"x_color\":\"xp_bar\":\"y_color\":\"z_color\":\"absorption\":\"accent\":\"animate\":\""
		+ 		"data\":\"decimals\":\"duration\":\"hostile\":\"mode\":\"players\":\"sound\":\"strength\":\"threshold\":\"background_co"
		+ 		"lor\":\"background_enabled\":\"position\":\"rounding\":\"saturation\":\"scale\":\"opacity\":\"width\":\"layout\":\"sty"
		+ 		"le\":\"background\":\"color\":\"enabled\":true,\"enabled\":false"
	).getBytes(StandardCharsets.UTF_8);

	private ProfileDictionary() {
	}
}
