package bioskop.util;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Data stays beside the portable app, regardless of the launcher working directory. */
public final class AppPaths {
    private AppPaths() { }

    public static Path home() {
        String override = System.getProperty("cinetix.home");
        if (override != null && !override.isBlank()) return Path.of(override).toAbsolutePath().normalize();
        try {
            Path location = Path.of(AppPaths.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (Files.isRegularFile(location) && location.getFileName().toString().endsWith(".jar")) {
                Path dir = location.toAbsolutePath().getParent();
                // Windows jpackage app-image: CineTix/app/CineTix.jar, runtime/ beside app/.
                if (dir.getFileName().toString().equals("app") && dir.getParent() != null
                        && Files.isDirectory(dir.getParent().resolve("runtime"))) return dir.getParent();
                return dir;
            }
        } catch (URISyntaxException | IllegalArgumentException e) {
            throw new IllegalStateException("Lokasi aplikasi tidak valid.", e);
        }
        return Path.of("").toAbsolutePath().normalize();
    }
}
