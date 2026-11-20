
package backend.Service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.nio.file.InvalidPathException;

@Service
public class FileStorageService {

    private final Path uploadDirectory =
            Paths.get("uploads").toAbsolutePath().normalize();

    public FileStorageService() throws IOException {
        Files.createDirectories(uploadDirectory);
    }

    public String storeFile(MultipartFile file) throws IOException {

        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null || originalFileName.isBlank()) {
            throw new IOException("Invalid file name.");
        }

        String extension = "";

        int dotIndex = originalFileName.lastIndexOf(".");

        if (dotIndex >= 0) {
            extension = originalFileName.substring(dotIndex).toLowerCase();
        }

        String storedFileName = UUID.randomUUID() + extension;

        Path destination = uploadDirectory.resolve(storedFileName);

        Files.copy(
                file.getInputStream(),
                destination,
                StandardCopyOption.REPLACE_EXISTING
        );

        return "uploads/" + storedFileName;
    }
    public byte[] loadFile(String storedFilePath) throws IOException {

        Path fileName = Paths.get(storedFilePath).getFileName();

        if (fileName == null) {
            throw new IOException("Invalid file path.");
        }

        Path filePath = uploadDirectory.resolve(fileName).normalize();

        if (!filePath.startsWith(uploadDirectory)) {
            throw new IOException("Invalid file location.");
        }

        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IOException("File not found.");
        }

        return Files.readAllBytes(filePath);
    }

    // Delete an uploaded file
    public void deleteFile(String storedFilePath) throws IOException {

        if (storedFilePath == null || storedFilePath.isBlank()) {
            return;
        }

        Path fileName = Paths.get(storedFilePath).getFileName();

        if (fileName == null) {
            throw new IOException("Invalid file path.");
        }

        Path filePath = uploadDirectory.resolve(fileName).normalize();

        if (!filePath.startsWith(uploadDirectory)) {
            throw new IOException("Invalid file location.");
        }

        Files.deleteIfExists(filePath);
    }

}
