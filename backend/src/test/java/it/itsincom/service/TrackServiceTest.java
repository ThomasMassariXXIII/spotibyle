package it.itsincom.service;

import it.itsincom.persistence.entity.Track;
import it.itsincom.persistence.entity.User;
import it.itsincom.persistence.repository.TrackRepository;
import it.itsincom.service.model.TrackUploadResult;
import jakarta.persistence.EntityManager;
import jakarta.persistence.StatementOrTypedQuery;
import org.jboss.resteasy.reactive.multipart.FileUpload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TrackServiceTest {
    // Frame MPEG-1 Layer III, 128 kbps, 44.1 kHz: 417 byte ciascuno
    private static final int FRAME_SIZE = 417;
    private static final int FRAME_COUNT = 100;

    @TempDir
    Path tempDir;

    private TrackRepository trackRepository;
    private TrackService trackService;

    @BeforeEach
    void setUp() {
        trackRepository = mock(TrackRepository.class);
        EntityManager entityManager = mock(EntityManager.class);
        StatementOrTypedQuery query = mock(StatementOrTypedQuery.class);
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        trackService = new TrackService(trackRepository, entityManager);
    }

    @Test
    void acceptsMp3StoredInTemporaryFileWithoutExtension() throws IOException {
        byte[] audio = createSilentMp3();

        TrackUploadResult result = trackService.uploadTrack(createUpload(audio), new User());

        Track track = result.track();
        assertNotNull(track);
        assertEquals("brano", track.getTitle());
        assertEquals(audio.length, track.getSizeBytes());
        verify(trackRepository).persist(track);
    }

    @Test
    void rejectsFileWithoutMp3Content() throws IOException {
        TrackUploadResult result = trackService.uploadTrack(createUpload("testo".getBytes()), new User());

        assertEquals("invalid_mp3", result.error());
        verify(trackRepository, never()).persist(any(Track.class));
    }

    private FileUpload createUpload(byte[] content) throws IOException {
        Path file = Files.write(tempDir.resolve("resteasy-reactive123upload"), content);
        FileUpload upload = mock(FileUpload.class);
        when(upload.fileName()).thenReturn("brano.mp3");
        when(upload.contentType()).thenReturn("audio/mpeg");
        when(upload.filePath()).thenReturn(file);
        return upload;
    }

    private byte[] createSilentMp3() {
        byte[] audio = new byte[FRAME_SIZE * FRAME_COUNT];
        for (int frame = 0; frame < FRAME_COUNT; frame++) {
            int offset = frame * FRAME_SIZE;
            audio[offset] = (byte) 0xFF;
            audio[offset + 1] = (byte) 0xFB;
            audio[offset + 2] = (byte) 0x90;
        }
        return audio;
    }
}
