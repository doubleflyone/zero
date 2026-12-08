package com.example.inspection.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalImageStorageTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void savesOptimizedJpegAndDeletesIt() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(temporaryDirectory.toString());
        MockMultipartFile image = new MockMultipartFile("image", "cover.png", "image/png", createPng(2400, 1200));

        String publicPath = storage.save(image);
        Path savedFile = temporaryDirectory.resolve(publicPath.substring("/api/blog-images/files/".length()));
        assertTrue(Files.exists(savedFile));
        assertTrue(publicPath.endsWith(".jpg"));

        BufferedImage optimized = ImageIO.read(savedFile.toFile());
        assertEquals(1600, optimized.getWidth());
        assertEquals(800, optimized.getHeight());

        storage.delete(publicPath);
        assertFalse(Files.exists(savedFile));
    }

    @Test
    void rejectsUnsupportedFileExtension() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(temporaryDirectory.toString());
        MockMultipartFile file = new MockMultipartFile("image", "payload.exe", "application/octet-stream", new byte[]{1});
        assertThrows(IllegalArgumentException.class, () -> storage.save(file));
    }

    @Test
    void acceptsWechatOctetStreamForValidPng() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(temporaryDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
                "image", "wechat-upload.png", "application/octet-stream", createPng(320, 180));

        String publicPath = storage.save(image);

        assertTrue(publicPath.endsWith(".jpg"));
        assertTrue(Files.exists(temporaryDirectory.resolve(
                publicPath.substring("/api/blog-images/files/".length()))));
    }

    @Test
    void stillRejectsInvalidWechatOctetStreamContents() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(temporaryDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
                "image", "fake.png", "application/octet-stream", new byte[]{1, 2, 3});

        assertThrows(IllegalArgumentException.class, () -> storage.save(image));
    }

    @Test
    void rejectsInvalidImageContents() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(temporaryDirectory.toString());
        MockMultipartFile image = new MockMultipartFile("image", "cover.png", "image/png", new byte[]{1, 2, 3});
        assertThrows(IllegalArgumentException.class, () -> storage.save(image));
    }

    private byte[] createPng(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(30, 90, 160));
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        image.flush();
        return output.toByteArray();
    }
}
