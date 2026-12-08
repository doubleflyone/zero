package com.example.inspection.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalImageStorage {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final Set<String> PASSTHROUGH_EXTENSIONS = Set.of("webp", "gif");
    private static final int MAX_IMAGE_EDGE = 1600;
    private static final long MAX_SOURCE_PIXELS = 50_000_000L;
    private static final long MAX_PASSTHROUGH_BYTES = 2L * 1024 * 1024;
    private static final float JPEG_QUALITY = 0.82f;
    private final Path uploadDirectory;

    public LocalImageStorage(@Value("${app.upload-dir:./data/uploads}") String uploadDirectory) throws IOException {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDirectory);
    }

    public String save(MultipartFile image) throws IOException {
        if (image == null || image.isEmpty()) return null;
        String originalName = image.getOriginalFilename() == null ? "" : image.getOriginalFilename();
        int dot = originalName.lastIndexOf('.');
        String extension = dot >= 0 ? originalName.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        String contentType = normalizeContentType(image.getContentType(), extension);
        if (!ALLOWED_EXTENSIONS.contains(extension) || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("仅支持 JPG、PNG、WEBP 或 GIF 图片");
        }

        if (PASSTHROUGH_EXTENSIONS.contains(extension)) {
            return savePassthroughImage(image, extension);
        }
        return saveOptimizedJpeg(image);
    }

    private String normalizeContentType(String contentType, String extension) {
        if (contentType != null && !contentType.isBlank()
                && !"application/octet-stream".equalsIgnoreCase(contentType)) {
            return contentType.toLowerCase(Locale.ROOT);
        }

        // 部分微信真机客户端会把拍照/相册图片标记为 octet-stream。
        // 只对后续会经 ImageIO 解码验证的 JPG/PNG 容错，不降低文件内容校验。
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> contentType == null ? "" : contentType;
        };
    }

    private String savePassthroughImage(MultipartFile image, String extension) throws IOException {
        if (image.getSize() > MAX_PASSTHROUGH_BYTES) {
            throw new IllegalArgumentException("GIF 或 WEBP 图片不能超过 2MB，请先压缩后上传");
        }
        String filename = UUID.randomUUID() + "." + extension;
        Path target = uploadDirectory.resolve(filename).normalize();
        if (!target.startsWith(uploadDirectory)) throw new IllegalArgumentException("非法文件名");
        Files.copy(image.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        return "/api/blog-images/files/" + filename;
    }

    private String saveOptimizedJpeg(MultipartFile image) throws IOException {
        BufferedImage source = readImageSafely(image);
        int sourceWidth = source.getWidth();
        int sourceHeight = source.getHeight();
        double scale = Math.min(1d, (double) MAX_IMAGE_EDGE / Math.max(sourceWidth, sourceHeight));
        int targetWidth = Math.max(1, (int) Math.round(sourceWidth * scale));
        int targetHeight = Math.max(1, (int) Math.round(sourceHeight * scale));

        BufferedImage optimized = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = optimized.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, targetWidth, targetHeight);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
            source.flush();
        }

        String filename = UUID.randomUUID() + ".jpg";
        Path target = uploadDirectory.resolve(filename).normalize();
        if (!target.startsWith(uploadDirectory)) throw new IllegalArgumentException("非法文件名");
        try {
            writeJpeg(optimized, target);
        } catch (IOException | RuntimeException exception) {
            Files.deleteIfExists(target);
            throw exception;
        } finally {
            optimized.flush();
        }
        return "/api/blog-images/files/" + filename;
    }

    private BufferedImage readImageSafely(MultipartFile image) throws IOException {
        try (InputStream stream = image.getInputStream();
             ImageInputStream imageInput = ImageIO.createImageInputStream(stream)) {
            if (imageInput == null) throw new IllegalArgumentException("图片文件内容无效");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) throw new IllegalArgumentException("图片文件内容无效");

            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_SOURCE_PIXELS) {
                    throw new IllegalArgumentException("图片分辨率过高，请使用小于 5000 万像素的图片");
                }
                ImageReadParam readParam = reader.getDefaultReadParam();
                BufferedImage result = reader.read(0, readParam);
                if (result == null) throw new IllegalArgumentException("图片文件内容无效");
                return result;
            } finally {
                reader.dispose();
            }
        }
    }

    private void writeJpeg(BufferedImage image, Path target) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) throw new IOException("当前环境不支持 JPEG 图片编码");
        ImageWriter writer = writers.next();
        try (OutputStream stream = Files.newOutputStream(target);
             ImageOutputStream imageOutput = ImageIO.createImageOutputStream(stream)) {
            writer.setOutput(imageOutput);
            ImageWriteParam writeParam = writer.getDefaultWriteParam();
            if (writeParam.canWriteCompressed()) {
                writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                writeParam.setCompressionQuality(JPEG_QUALITY);
            }
            writer.write(null, new IIOImage(image, null, null), writeParam);
        } finally {
            writer.dispose();
        }
    }

    public void delete(String publicPath) {
        if (publicPath == null) return;
        String filename;
        if (publicPath.startsWith("/api/blog-images/files/")) {
            filename = publicPath.substring("/api/blog-images/files/".length());
        } else if (publicPath.startsWith("/uploads/")) {
            filename = publicPath.substring("/uploads/".length());
        } else {
            return;
        }
        Path target = uploadDirectory.resolve(filename).normalize();
        if (!target.startsWith(uploadDirectory)) return;
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // 数据删除不应因旧图片清理失败而中断。
        }
    }

    public Path uploadDirectory() {
        return uploadDirectory;
    }
}
