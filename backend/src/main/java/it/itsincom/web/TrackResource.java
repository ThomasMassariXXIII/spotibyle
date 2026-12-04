package it.itsincom.web;

import it.itsincom.persistence.entity.Track;
import it.itsincom.persistence.entity.User;
import it.itsincom.service.TrackService;
import it.itsincom.service.UserService;
import it.itsincom.service.model.TrackUploadResult;
import it.itsincom.web.mapper.TrackMapper;
import it.itsincom.web.model.ErrorResponse;
import it.itsincom.web.model.TrackDTO;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.DenyAll;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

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
