package ServerClasses;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;

public class ImageStorage {

    private static final Path FOLDER =
            Paths.get("uploads").toAbsolutePath();

    public static String save(String imagePath) throws SQLException {
        if (imagePath == null || imagePath.trim().isEmpty() || imagePath.startsWith("http")) {
            return imagePath;
        }

        try {
            boolean isUri = imagePath.startsWith("file:");
            Path source = isUri ? Paths.get(URI.create(imagePath)) : Paths.get(imagePath);

            if (!Files.exists(source)) {
                return imagePath;
            }

            Files.createDirectories(FOLDER);
            Path target = FOLDER.resolve(System.currentTimeMillis() + "_" + source.getFileName());
            Files.copy(source, target);

            return isUri ? target.toUri().toString() : target.toString();

        } catch (IOException ex) {
            throw new SQLException("Could not save the image: " + ex.getMessage(), ex);
        }
    }

    public static byte[] load(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty() || imagePath.startsWith("http")) {
            return null;
        }

        try {
            Path path = imagePath.startsWith("file:")
                    ? Paths.get(URI.create(imagePath)) : Paths.get(imagePath);
            return Files.exists(path) ? Files.readAllBytes(path) : null;

        } catch (IOException | IllegalArgumentException ex) {
            System.out.println("Could not read image: " + imagePath);
            return null;
        }
    }
}
