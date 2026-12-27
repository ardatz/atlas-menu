package atlasmenu;

public interface AtlasRecipeBookHook {
    void atlasmenu$configureLayout(int containerImageWidth, int gap, boolean narrow);

    boolean atlasmenu$isLayoutNarrow();
}
