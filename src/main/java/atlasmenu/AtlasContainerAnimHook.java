package atlasmenu;

public interface AtlasContainerAnimHook {
    float atlasmenu$getIntroProgress();

    /** Closes the screen for real once the close animation has played. */
    void atlasmenu$finishCloseIfDue();

    long atlasmenu$getOpenStartNanos();

    void atlasmenu$inheritOpenStartNanos(long startNanos);
}
