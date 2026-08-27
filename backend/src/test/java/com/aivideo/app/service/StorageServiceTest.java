package com.aivideo.app.service;

import com.aivideo.app.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StorageServiceTest {

    @TempDir
    Path tempDir;

    private StorageService storageService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.setStoragePath(tempDir.toString());
        storageService = new StorageService(props);
    }

    @Test
    void testExtensionOf() {
        assertEquals("mp3", storageService.extensionOf("song.mp3"));
        assertEquals("png", storageService.extensionOf("IMAGE.PNG"));
        assertEquals("", storageService.extensionOf("noextension"));
        assertEquals("", storageService.extensionOf(null));
    }

    @Test
    void testValidateAudioExtension() {
        assertDoesNotThrow(() -> storageService.validateAudioExtension("track.mp3"));
        assertDoesNotThrow(() -> storageService.validateAudioExtension("track.wav"));
        assertDoesNotThrow(() -> storageService.validateAudioExtension("track.m4a"));
        assertThrows(IllegalArgumentException.class, () -> storageService.validateAudioExtension("track.exe"));
    }

    @Test
    void testValidateImageExtension() {
        assertDoesNotThrow(() -> storageService.validateImageExtension("face.png"));
        assertDoesNotThrow(() -> storageService.validateImageExtension("face.jpg"));
        assertDoesNotThrow(() -> storageService.validateImageExtension("face.webp"));
        assertThrows(IllegalArgumentException.class, () -> storageService.validateImageExtension("face.txt"));
    }

    @Test
    void testCreateJobDirectoriesAndSaveFiles() throws IOException {
        UUID jobId = UUID.randomUUID();
        Path root = storageService.createJobDirectories(jobId);
        assertTrue(Files.exists(root.resolve("input")));
        assertTrue(Files.exists(root.resolve("analysis")));
        assertTrue(Files.exists(root.resolve("intermediate")));
        assertTrue(Files.exists(root.resolve("output")));

        MockMultipartFile audio = new MockMultipartFile("audio", "sample.mp3", "audio/mpeg", "fake-audio-bytes".getBytes());
        Path savedAudio = storageService.saveAudio(jobId, audio);
        assertTrue(Files.exists(savedAudio));
        assertTrue(savedAudio.endsWith("audio.mp3"));

        MockMultipartFile image = new MockMultipartFile("image", "face.png", "image/png", "fake-image-bytes".getBytes());
        Path savedImage = storageService.saveCharacterImage(jobId, image);
        assertTrue(Files.exists(savedImage));
        assertTrue(savedImage.endsWith("character.png"));

        storageService.deleteJobFiles(jobId);
        assertFalse(Files.exists(root));
    }
}

