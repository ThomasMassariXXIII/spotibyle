package it.itsincom.web;

import it.itsincom.persistence.entity.Track;
import it.itsincom.persistence.entity.User;
import it.itsincom.service.TrackService;
import it.itsincom.service.UserService;
import it.itsincom.service.model.TrackUploadResult;
import it.itsincom.web.mapper.TrackMapper;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.resteasy.reactive.multipart.FileUpload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TrackResourceTest {
    private static final int USER_ID = 42;
    private static final int TRACK_ID = 7;

    private TrackService trackService;
    private UserService userService;
    private JsonWebToken jsonWebToken;
    private TrackResource trackResource;

    @BeforeEach
    void setUp() {
        trackService = mock(TrackService.class);
        userService = mock(UserService.class);
        jsonWebToken = mock(JsonWebToken.class);
        trackResource = new TrackResource(trackService, userService, new TrackMapper(), jsonWebToken);
    }

    @Test
    void listsTracksAsMetadata() {
        Track track = createTrack(3, 12, "audio/mpeg");
        track.setTitle("Example");
        track.setArtist("Artist");
        when(trackService.getTracks(null)).thenReturn(List.of(track));

        Response response = trackResource.getTracks(null);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        List<?> tracks = (List<?>) response.getEntity();
        assertEquals(1, tracks.size());
        assertEquals("Example", ((it.itsincom.web.model.TrackDTO) tracks.get(0)).getTitle());
        verify(trackService).getTracks(null);
    }

    @Test
    void rejectsTooLongSearchTerm() {
        Response response = trackResource.getTracks("x".repeat(101));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), response.getStatus());
        verify(trackService, never()).getTracks(any());
    }

    @Test
    void streamsWholeAudioWithOkAndRangeHeaders() throws IOException {
        byte[] audio = "mp3data".getBytes(StandardCharsets.UTF_8);
        when(trackService.getTrack(TRACK_ID)).thenReturn(createTrack(TRACK_ID, audio.length, "audio/mpeg"));
        when(trackService.hasAudio(TRACK_ID)).thenReturn(true);
        when(trackService.getAudioChunk(TRACK_ID, 0, audio.length)).thenReturn(audio);

        Response response = trackResource.streamTrack(TRACK_ID, null);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        assertEquals("bytes", response.getHeaderString("Accept-Ranges"));
        assertEquals(Integer.toString(audio.length), response.getHeaderString("Content-Length"));
        assertEquals("audio/mpeg", response.getHeaderString("Content-Type"));
        assertArrayEquals(audio, writeStream(response));
    }

    @Test
    void streamsRequestedRangeWithPartialContent() throws IOException {
        byte[] audio = "mp3data".getBytes(StandardCharsets.UTF_8);
        when(trackService.getTrack(TRACK_ID)).thenReturn(createTrack(TRACK_ID, audio.length, "audio/mpeg"));
        when(trackService.hasAudio(TRACK_ID)).thenReturn(true);
        when(trackService.getAudioChunk(TRACK_ID, 2, 3)).thenReturn(new byte[]{'3', 'd', 'a'});

        Response response = trackResource.streamTrack(TRACK_ID, "bytes=2-4");

        assertEquals(Response.Status.PARTIAL_CONTENT.getStatusCode(), response.getStatus());
        assertEquals("bytes 2-4/7", response.getHeaderString("Content-Range"));
        assertEquals("3", response.getHeaderString("Content-Length"));
        assertArrayEquals(new byte[]{'3', 'd', 'a'}, writeStream(response));
    }

    @Test
    void rejectsUnsatisfiableRangeWithoutReadingAudio() {
        when(trackService.getTrack(TRACK_ID)).thenReturn(createTrack(TRACK_ID, 7, "audio/mpeg"));
        when(trackService.hasAudio(TRACK_ID)).thenReturn(true);

        Response response = trackResource.streamTrack(TRACK_ID, "bytes=7-");

        assertEquals(Response.Status.REQUESTED_RANGE_NOT_SATISFIABLE.getStatusCode(), response.getStatus());
        assertEquals("bytes */7", response.getHeaderString("Content-Range"));
        verify(trackService, never()).getAudioChunk(anyInt(), anyLong(), anyInt());
    }

    @Test
    void returnsNotFoundWhenTrackDoesNotExist() {
        when(trackService.getTrack(TRACK_ID)).thenReturn(null);

        Response response = trackResource.streamTrack(TRACK_ID, null);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
    }

    @Test
    void returnsNotFoundWhenAudioDataIsMissing() {
        when(trackService.getTrack(TRACK_ID)).thenReturn(createTrack(TRACK_ID, 7, "audio/mpeg"));
        when(trackService.hasAudio(TRACK_ID)).thenReturn(false);

        Response response = trackResource.streamTrack(TRACK_ID, null);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
    }

    @Test
    void deletesTrackForAnyActiveAuthenticatedUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setActive(true);
        when(jsonWebToken.getSubject()).thenReturn(Integer.toString(USER_ID));
        when(userService.findById(USER_ID)).thenReturn(user);
        when(trackService.deleteTrack(TRACK_ID)).thenReturn(true);

        Response response = trackResource.deleteTrack(TRACK_ID);

        assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        verify(trackService).deleteTrack(TRACK_ID);
    }

    @Test
    void refusesDeleteWhenUserIsInactive() {
        User user = new User();
        user.setId(USER_ID);
        user.setActive(false);
        when(jsonWebToken.getSubject()).thenReturn(Integer.toString(USER_ID));
        when(userService.findById(USER_ID)).thenReturn(user);

        Response response = trackResource.deleteTrack(TRACK_ID);

        assertEquals(Response.Status.UNAUTHORIZED.getStatusCode(), response.getStatus());
        verify(trackService, never()).deleteTrack(anyInt());
    }

    @Test
    void returnsNotFoundWhenDeletingUnknownTrack() {
        User user = new User();
        user.setId(USER_ID);
        user.setActive(true);
        when(jsonWebToken.getSubject()).thenReturn(Integer.toString(USER_ID));
        when(userService.findById(USER_ID)).thenReturn(user);
        when(trackService.deleteTrack(TRACK_ID)).thenReturn(false);

        Response response = trackResource.deleteTrack(TRACK_ID);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
    }

    @Test
    void rejectsNonPositiveTrackIdBeforeCheckingUser() {
        Response response = trackResource.deleteTrack(0);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
        verify(userService, never()).findById(anyInt());
        verify(trackService, never()).deleteTrack(anyInt());
    }

    @Test
    void returnsCreatedWhenUploadSucceeds() throws IOException {
        User user = new User();
        user.setId(USER_ID);
        user.setActive(true);
        Track track = createTrack(TRACK_ID, 7, "audio/mpeg");
        when(jsonWebToken.getSubject()).thenReturn(Integer.toString(USER_ID));
        when(userService.findById(USER_ID)).thenReturn(user);
        when(trackService.uploadTrack(any(FileUpload.class), any(User.class)))
                .thenReturn(TrackUploadResult.success(track));

        Response response = trackResource.uploadTrack(mock(FileUpload.class));

        assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
        assertEquals("/api/tracks/" + TRACK_ID, response.getLocation().getPath());
    }

    private Track createTrack(int id, long size, String mimeType) {
        Track track = new Track();
        track.setId(id);
        track.setSizeBytes(size);
        track.setMimeType(mimeType);
        return track;
    }

    private byte[] writeStream(Response response) throws IOException {
        StreamingOutput stream = assertInstanceOf(StreamingOutput.class, response.getEntity());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        stream.write(output);
        return output.toByteArray();
    }
}
