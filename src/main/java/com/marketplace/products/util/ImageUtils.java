package com.marketplace.products.util;

import com.marketplace.products.config.AppPaths;
import com.marketplace.products.model.ProductImage;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public final class ImageUtils {
    private ImageUtils() { }

    public static Image safeLoad(String path) {
        if (path == null || path.isBlank()) return null;
        try {
            File file = new File(path);
            if (!file.exists()) return null;
            return new Image(file.toURI().toString(), true);
        } catch (Exception e) {
            return null;
        }
    }

    public static void bindPreview(ImageView imageView, String path) {
        imageView.setImage(safeLoad(path));
    }

    public static ProductImage importImage(File source, boolean primary) {
        try {
            if (source.length() > 5 * 1024 * 1024) {
                throw new IllegalArgumentException("Image exceeds 5 MB.");
            }
            BufferedImage buffered = ImageIO.read(source);
            if (buffered == null) {
                throw new IllegalArgumentException("Unsupported or corrupt image file.");
            }
            String extension = getExtension(source.getName()).toLowerCase();
            if (!(extension.equals(".png") || extension.equals(".jpg") || extension.equals(".jpeg"))) {
                throw new IllegalArgumentException("Only JPG and PNG images are supported.");
            }
            String fileName = UUID.randomUUID() + extension;
            Path target = AppPaths.imageDir().resolve(fileName);
            Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            return new ProductImage(0, 0, target.toString(), primary);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to import image: " + source.getName());
        }
    }

    public static String getExtension(String fileName) {
        int idx = fileName.lastIndexOf('.');
        return idx == -1 ? ".png" : fileName.substring(idx);
    }
}
