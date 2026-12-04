package it.itsincom.web;

import it.itsincom.persistence.entity.User;
import it.itsincom.service.UserService;
import it.itsincom.web.mapper.UserMapper;
import it.itsincom.web.model.AuthResponse;
import it.itsincom.web.model.ErrorResponse;
import it.itsincom.web.model.LoginRequest;
import it.itsincom.web.model.RegisterRequest;
import it.itsincom.web.model.UserDTO;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.Duration;
import java.util.Optional;

@Path("/api/auth")
@ApplicationScoped
@DenyAll
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {
    private static final long TOKEN_LIFETIME_SECONDS = Duration.ofHours(1).toSeconds();

    private final UserService userService;
    private final UserMapper userMapper;
    private final JsonWebToken jsonWebToken;

    public UserResource(UserService userService, UserMapper userMapper, JsonWebToken jsonWebToken) {
        this.userService = userService;
        this.userMapper = userMapper;
        this.jsonWebToken = jsonWebToken;
    }

    @POST
    @Path("/register")
    @PermitAll
    public Response register(RegisterRequest request) {
        if (request == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("request_body_required"))
                    .build();
        }

        Optional<String> error = userService.registration(
                request.getUsername(),
                request.getEmail(),
                request.getPassword()
        );

        if (error.isPresent()) {
            Response.Status status = error.get().endsWith("_already_exists")
                    ? Response.Status.CONFLICT
                    : Response.Status.BAD_REQUEST;
            return Response.status(status).entity(new ErrorResponse(error.get())).build();
        }

        User user = userService.findByEmail(request.getEmail().trim());
        if (user == null) {
            throw new IllegalStateException("Utente registrato ma non recuperabile dal database.");
        }

        return Response.status(Response.Status.CREATED)
                .entity(createAuthResponse(user))
                .build();
    }

    @POST
    @Path("/login")
    @PermitAll
    public Response login(LoginRequest request) {
        if (request == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("request_body_required"))
                    .build();
        }

        Optional<User> user = userService.authenticate(request.getIdentifier(), request.getPassword());
        if (user.isEmpty()) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponse("invalid_credentials"))
                    .build();
        }

        return Response.ok(createAuthResponse(user.get())).build();
    }

    @GET
    @Path("/me")
    @Authenticated
    public Response currentUser() {
        int userId;
        try {
            userId = Integer.parseInt(jsonWebToken.getSubject());
        } catch (NumberFormatException | NullPointerException exception) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponse("invalid_token"))
                    .build();
        }

        User user = userService.findById(userId);
        if (user == null || !user.isActive()) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponse("user_not_active"))
                    .build();
        }

        UserDTO userDTO = userMapper.toDTO(user);
        return Response.ok(userDTO).build();
    }

    private AuthResponse createAuthResponse(User user) {
        AuthResponse response = new AuthResponse();
        response.setAccessToken(userService.createToken(user));
        response.setTokenType("Bearer");
        response.setExpiresIn(TOKEN_LIFETIME_SECONDS);
        response.setUser(userMapper.toDTO(user));
        return response;
    }
}
