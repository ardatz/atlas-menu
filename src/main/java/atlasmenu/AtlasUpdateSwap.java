package atlasmenu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Puts a downloaded jar in the place of the running one. Only the JDK is used: where the running jar cannot be touched
 * while the game is open (Windows), this class is started as a small program that waits for the game to end.
 */
public final class AtlasUpdateSwap {
    private AtlasUpdateSwap() {
    }

    /** False, with nothing changed, if the old jar cannot be moved away. */
    static boolean swap(Path old, Path staged, Path target) {
        Path aside = old.resolveSibling(old.getFileName() + ".old");
        try {
            Files.move(old, aside, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            return false;
        }
        try {
            Files.move(staged, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.move(aside, old);
            } catch (IOException again) {
                System.err.println("Update failed, the previous jar is at " + aside + ": " + again);
            }
            return false;
        }
        try {
            Files.delete(aside);
        } catch (IOException e) {
            // a leftover .old file is not loaded by the game
        }
        return true;
    }

    /** Arguments: the game's process id, the old jar, the downloaded file, the new jar's place. */
    public static void main(String[] args) throws Exception {
        var game = ProcessHandle.of(Long.parseLong(args[0]));
        if (game.isPresent()) {
            game.get().onExit().get();
        }
        for (int i = 0; i < 20 && !swap(Path.of(args[1]), Path.of(args[2]), Path.of(args[3])); i++) {
            Thread.sleep(500);
        }
    }
}
