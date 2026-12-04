package it.itsincom.web;

import it.itsincom.persistence.entity.Track;
import it.itsincom.persistence.entity.User;
import it.itsincom.service.TrackService;
import it.itsincom.service.UserService;
import it.itsincom.service.model.ByteRange;
import it.itsincom.service.model.TrackUploadResult;
import it.itsincom.web.mapper.TrackMapper;
import it.itsincom.web.model.ErrorResponse;
import it.itsincom.web.model.TrackDTO;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.security.DenyAll;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Path("/api/tracks")
@ApplicationScoped
@DenyAll
public class TrackResource {
    private static final int MAX_SEARCH_LENGTH = 100;

    private final TrackService trackService;
    private final UserService userService;
    private final TrackMapper trackMapper;
    private final JsonWebToken jsonWebToken;

    public TrackResource(
            TrackService trackService,
            UserService userService,
            TrackMapper trackMapper,
            JsonWebToken jsonWebToken
    ) {
        this.trackService = trackService;
        this.userService = userService;
        this.trackMapper = trackMapper;
        this.jsonWebToken = jsonWebToken;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Authenticated
    public Response getTracks(@QueryParam("q") String searchTerm) {
        if (searchTerm != null && searchTerm.length() > MAX_SEARCH_LENGTH) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("search_term_too_long"))
                    .build();
        }

        List<TrackDTO> tracks = new ArrayList<>();
        for (Track track : trackService.getTracks(searchTerm)) {
            tracks.add(trackMapper.toDTO(track));
        }

        return Response.ok(tracks).build();
    }

    @GET
    @Path("/{id}/stream")
    @Produces("audio/mpeg")
    @Authenticated
    @Blocking
    public Response streamTrack(@PathParam("id") int trackId, @HeaderParam("Range") String rangeHeader) {
        if (trackId <= 0) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        Track track = trackService.getTrack(trackId);
        if (track == null || !trackService.hasAudio(trackId)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse("track_not_found"))
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }

        long totalSize = track.getSizeBytes();
        Optional<ByteRange> requestedRange = rangeHeader == null
                ? Optional.empty()
                : ByteRange.parse(rangeHeader, totalSize);
        if (rangeHeader != null && requestedRange.isEmpty()) {
            return Response.status(Response.Status.REQUESTED_RANGE_NOT_SATISFIABLE)
                    .header("Accept-Ranges", "bytes")
                    .header("Content-Range", "bytes */" + totalSize)
                    .build();
        }

        ByteRange byteRange = requestedRange.orElse(new ByteRange(0, totalSize - 1));
        StreamingOutput stream = output -> {
            long offset = byteRange.start();
            while (offset <= byteRange.end()) {
                int chunkLength = (int) Math.min(256 * 1024L, byteRange.end() - offset + 1);
                byte[] chunk = trackService.getAudioChunk(trackId, offset, chunkLength);
                if (chunk == null || chunk.length != chunkLength) {
                    throw new IOException("Impossibile leggere l'audio richiesto dal database.");
                }

                output.write(chunk);
                output.flush();
                offset += chunk.length;
            }
        };

        Response.ResponseBuilder response = Response.status(
                        requestedRange.isPresent()
                                ? Response.Status.PARTIAL_CONTENT
                                : Response.Status.OK)
                .type(track.getMimeType())
                .header("Accept-Ranges", "bytes")
                .header("Content-Length", byteRange.length())
                .entity(stream);

        if (requestedRange.isPresent()) {
            response.header("Content-Range",
                    "bytes " + byteRange.start() + "-" + byteRange.end() + "/" + totalSize);
        }

        return response.build();
    }

    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_JSON)
    @Authenticated
    public Response uploadTrack(@RestForm("file") FileUpload file) throws IOException {
        User uploadedBy = getActiveUser();
        if (uploadedBy == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponse("user_not_active"))
                    .build();
        }

        TrackUploadResult result = trackService.uploadTrack(file, uploadedBy);
        if (!result.isSuccess()) {
            return createUploadErrorResponse(result.error());
        }

        TrackDTO trackDTO = trackMapper.toDTO(result.track());
        return Response.created(URI.create("/api/tracks/" + trackDTO.getId()))
                .entity(trackDTO)
                .build();
    }

    @DELETE
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Authenticated
    public Response deleteTrack(@PathParam("id") int trackId) {
        if (trackId <= 0) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse("track_not_found"))
                    .build();
        }

        if (getActiveUser() == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponse("user_not_active"))
                    .build();
        }

        if (!trackService.deleteTrack(trackId)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse("track_not_found"))
                    .build();
        }

        return Response.noContent().build();
    }

    private User getActiveUser() {
        int userId;
        try {
            userId = Integer.parseInt(jsonWebToken.getSubject());
        } catch (NumberFormatException | NullPointerException exception) {
            return null;
        }

        User user = userService.findById(userId);
        return user != null && user.isActive() ? user : null;
    }

    private Response createUploadErrorResponse(String error) {
        return switch (error) {
            case "file_too_large" -> Response.status(413)
                    .entity(new ErrorResponse(error))
                    .build();
            case "invalid_file_extension", "invalid_mime_type" -> Response.status(Response.Status.UNSUPPORTED_MEDIA_TYPE)
                    .entity(new ErrorResponse(error))
                    .build();
            default -> Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse(error))
                    .build();
        };
    }
}
