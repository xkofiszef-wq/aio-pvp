package pl.kerf.libs;

import java.util.function.UnaryOperator;

/**
 * Kerf Libs: biblioteka GUI dla modów Fabric (układ w stylu flexboxa, motywy, animacje, gotowe kontrolki). Mod korzystający
 * z biblioteki podpina tu swoje tłumaczenia i skalę menu; bez tego wszystko działa z domyślnymi wartościami.
 */
public final class KerfLibs {
	public static final String MOD_ID = "kerf_libs";

	/** Tłumaczy teksty etykiet, przycisków i dymków (domyślnie bez zmian). */
	public static UnaryOperator<String> translator = UnaryOperator.identity();

	/** Skala ekranu, który właśnie się rysuje, gdy mod powiększa swoje menu ponad skalę GUI (1 = bez powiększenia). */
	public static float drawScale = 1.0F;

	private KerfLibs() {
	}

	public static String t(String text) {
		return translator.apply(text);
	}
}
