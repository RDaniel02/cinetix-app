import bioskop.util.AppPaths;
import java.nio.file.Path;

public class DistributionPathProbe {
    public static void main(String[] args) {
        Path expected = Path.of(args[0]).toAbsolutePath().normalize();
        Path actual = AppPaths.home();
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", actual " + actual);
        System.out.println("PASS | " + args[1] + " | " + actual);
    }
}
