undef $/; my $f = shift; open(F,"<",$f); my $s=<F>; close F;
$s =~ s/\tpublic static final class ItemLook extends Module \{.*?\n\t\}\n\}\n/ITEMBLOCK/s or die "block";
my $block = <<'J';
	public static final class ItemPhysics extends Module {
		public static final int MODE_VANILLA = 0;
		public static final int MODE_STILL = 1;
		public static final int MODE_PHYSICS = 2;
		public static final int MODE_FLAT_2D = 3;
		public final Setting.Mode mode = this.add(new Setting.Mode("mode", "Tryb itemów na ziemi", MODE_PHYSICS,
			"Standard (bujają się)", "Bez bujania i obracania", "Fizyka: leżą na ziemi", "Płaskie 2D, zwrócone do gracza"));
		public final Setting.Num size = this.add(new Setting.Num("size", "Rozmiar leżących itemów", 100, 50, 200, 5, "%"));
		public final Setting.Bool shinyPotions = this.add(new Setting.Bool("shiny_potions", "Błyszczące mikstury", true));

		ItemPhysics() {
			super("item_physics", "Item Physics", "Itemy leżą na ziemi zamiast się kręcić (albo są płaskie 2D), mają własny rozmiar, a mikstury błyszczą.", Category.ITEMS, false);
		}

		public boolean active(Setting.Bool option) {
			return this.on() && option.on();
		}

		/** Czy item ma się nie bujać i nie obracać (każdy tryb poza standardowym). */
		public boolean still() {
			return this.on() && this.mode.get() != MODE_VANILLA;
		}
	}
}
J
$s =~ s/ITEMBLOCK/$block/;
open(O,">",$f); print O $s;
