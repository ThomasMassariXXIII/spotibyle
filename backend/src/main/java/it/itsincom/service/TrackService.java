package it.itsincom.service;

import it.itsincom.persistence.entity.Track;
import it.itsincom.persistence.entity.User;
import it.itsincom.persistence.repository.TrackRepository;
import it.itsincom.service.model.TrackUploadResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.jboss.resteasy.reactive.multipart.FileUpload;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.audio.exceptions.CannotReadException;
import org.jaudiotagger.audio.exceptions.InvalidAudioFrameException;
import org.jaudiotagger.audio.exceptions.ReadOnlyFileException;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.TagException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@ApplicationScoped
public class TrackService {
    private static final long MAX_UPLOAD_BYTES = 25L * 1024 * 1024;
    private static final String AUDIO_MIME_TYPE = "audio/mpeg";

    private final TrackRepository trackRepository;
    private final EntityManager entityManager;

    public TrackService(TrackRepository trackRepository, EntityManager entityManager) {
        this.trackRepository = trackRepository;
        this.entityManager = entityManager;
    }

    public List<Track> getTracks(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return trackRepository.findAllOrderByCreatedAtDesc();
        }

        return trackRepository.searchByTitleOrArtist(searchTerm.trim());
    }

    @Transactional
    public Track getTrack(int trackId) {
        return trackRepository.findById(trackId);
    }

    @Transactional
    public boolean hasAudio(int trackId) {
        return trackRepository.hasAudio(trackId);
    }

    @Transactional
    public byte[] getAudioChunk(int trackId, long offset, int length) {
        return trackRepository.findAudioChunk(trackId, offset, length);
    }

    @Transactional
    public boolean deleteTrack(int trackId) {
        return trackRepository.deleteById(trackId);
    }

    @Transactional
    public TrackUploadResult uploadTrack(FileUpload file, User uploadedBy) throws IOException {
        if (file == null || file.fileName() == null || file.fileName().isBlank()) {
            return TrackUploadResult.failure("file_required");
        }

        if (!file.fileName().toLowerCase(Locale.ROOT).endsWith(".mp3")) {
            return TrackUploadResult.failure("invalid_file_extension");
        }

        if (!AUDIO_MIME_TYPE.equalsIgnoreCase(file.contentType())) {
            return TrackUploadResult.failure("invalid_mime_type");
        }

        Path filePath = file.filePath();
        long fileSize = Files.size(filePath);
        if (fileSize == 0) {
            return TrackUploadResult.failure("empty_file");
        }
        if (fileSize > MAX_UPLOAD_BYTES) {
            return TrackUploadResult.failure("file_too_large");
        }

        byte[] audioData = Files.readAllBytes(filePath);
        if (audioData.length > MAX_UPLOAD_BYTES) {
            return TrackUploadResult.failure("file_too_large");
        }
        if (!hasMp3Signature(audioData)) {
            return TrackUploadResult.failure("invalid_mp3");
        }

        AudioFile audioFile;
        try {
            // Il file temporaneo di Quarkus non ha estensione: il formato va indicato esplicitamente
            audioFile = AudioFileIO.readAs(filePath.toFile(), "mp3");
        } catch (CannotReadException
                 | IOException
                 | InvalidAudioFrameException
                 | ReadOnlyFileException
                 | TagException exception) {
            return TrackUploadResult.failure("invalid_mp3");
        }

        Track track = new Track();
        track.setUploadedBy(uploadedBy);
        track.setTitle(limitLength(
                getTagValue(audioFile.getTag(), FieldKey.TITLE, filenameWithoutExtension(file.fileName()))));
        track.setArtist(limitLength(getTagValue(audioFile.getTag(), FieldKey.ARTIST, "Unknown Artist")));
        track.setAlbum(limitLength(getTagValue(audioFile.getTag(), FieldKey.ALBUM, null)));
        track.setDurationSeconds(audioFile.getAudioHeader().getTrackLength() > 0
                ? audioFile.getAudioHeader().getTrackLength()
                : null);
        track.setMimeType(AUDIO_MIME_TYPE);
        track.setSizeBytes(audioData.length);

        trackRepository.persist(track);
        trackRepository.flush();

        entityManager.createNativeQuery(
                        "INSERT INTO track_audio (track_id, audio_data) VALUES (:trackId, :audioData)")
                .setParameter("trackId", track.getId())
                .setParameter("audioData", audioData)
                .executeUpdate();

        return TrackUploadResult.success(track);
    }

    private boolean hasMp3Signature(byte[] audioData) {
        if (audioData.length >= 3
                && audioData[0] == 'I'
                && audioData[1] == 'D'
                && audioData[2] == '3') {
            return true;
        }

        return audioData.length >= 2
                && (audioData[0] & 0xFF) == 0xFF
                && (audioData[1] & 0xE0) == 0xE0;
    }

    private String getTagValue(Tag tag, FieldKey fieldKey, String fallback) {
        if (tag == null) {
            return fallback;
        }

        String value = tag.getFirst(fieldKey);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String filenameWithoutExtension(String filename) {
        String safeFilename = filename.replace('\\', '/');
        int lastSeparator = safeFilename.lastIndexOf('/');
        String name = safeFilename.substring(lastSeparator + 1);
        int extensionIndex = name.lastIndexOf('.');
        if (extensionIndex > 0) {
            name = name.substring(0, extensionIndex);
        }

        return name.isBlank() ? "Unknown Title" : name;
    }

    private String limitLength(String value) {
        if (value == null || value.length() <= 255) {
            return value;
        }

        return value.substring(0, 255);
    }
}
