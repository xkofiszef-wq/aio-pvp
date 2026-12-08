package pl.kerf.project.render;

/** Enemy Info: kolor (ARGB) doklejany mixinem do ItemStackRenderState trzymanej tarczy; 0 = bez barwienia. */
public interface ItemTintExt {
	int aio$tint();

	void aio$setTint(int tint);
}
