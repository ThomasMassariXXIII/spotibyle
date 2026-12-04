package it.itsincom.web;

import it.itsincom.persistence.entity.Track;
import it.itsincom.service.TrackService;
import it.itsincom.web.mapper.TrackMapper;
import it.itsincom.web.model.ErrorResponse;
import it.itsincom.web.model.TrackDTO;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.DenyAll;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.ArrayList;
import java.util.List;

@Path("/api/tracks")
@ApplicationScoped
@DenyAll
public class TrackResource {
    private static final int MAX_SEARCH_LENGTH = 100;

    private final TrackService trackService;
    private final TrackMapper trackMapper;

    public TrackResource(TrackService trackService, TrackMapper trackMapper) {
        this.trackService = trackService;
        this.trackMapper = trackMapper;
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
}
