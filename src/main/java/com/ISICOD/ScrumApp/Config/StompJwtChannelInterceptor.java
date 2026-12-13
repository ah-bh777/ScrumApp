
package com.ISICOD.ScrumApp.Config;

import com.ISICOD.ScrumApp.Entities.Session;
import com.ISICOD.ScrumApp.Entities.Utilisateur;
import com.ISICOD.ScrumApp.Repositories.AppartenanceRepository;
import com.ISICOD.ScrumApp.Repositories.SessionRepository;
import com.ISICOD.ScrumApp.Repositories.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class StompJwtChannelInterceptor implements ChannelInterceptor {

    private final JwtDecoder jwtDecoder;
    private final UtilisateurRepository utilisateurRepository;
    private final AppartenanceRepository appartenanceRepository;
    private final SessionRepository sessionRepository;

    private final JwtAuthenticationConverter jwtAuthenticationConverter =
            new JwtAuthenticationConverter();

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null) {
            throw new AccessDeniedException("Invalid STOMP message");
        }

        StompCommand command = accessor.getCommand();

        if (StompCommand.CONNECT.equals(command)) {
            authenticate(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            authorizeSubscription(accessor);
        } else if (StompCommand.SEND.equals(command)) {
            throw new AccessDeniedException(
                    "Client STOMP SEND is not allowed"
            );
        }

        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {

        String authorization =
                accessor.getFirstNativeHeader("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {
            throw new BadCredentialsException("JWT required");
        }

        String token = authorization.substring(7).trim();

        if (token.isEmpty()) {
            throw new BadCredentialsException("JWT required");
        }

        Jwt jwt = jwtDecoder.decode(token);

        utilisateurRepository.findByKeycloakId(jwt.getSubject())
                .orElseThrow(() ->
                        new AccessDeniedException("User not registered")
                );

        AbstractAuthenticationToken authentication =
                jwtAuthenticationConverter.convert(jwt);

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new BadCredentialsException(
                    "JWT authentication failed"
            );
        }

        accessor.setUser(authentication);
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {

        Utilisateur utilisateur = getAuthenticatedUser(accessor);

        String destination = accessor.getDestination();

        if (destination == null) {
            throw new AccessDeniedException("Destination required");
        }

        if (destination.matches("^/topic/notifications/[0-9]+$")) {

            Integer requestedUserId = extractId(destination);

            if (!Objects.equals(
                    utilisateur.getId(),
                    requestedUserId
            )) {
                throw new AccessDeniedException(
                        "Cannot subscribe to another user's notifications"
                );
            }

            return;
        }

        if (destination.matches("^/topic/workspace/[0-9]+$")) {

            Integer espaceId = extractId(destination);

            requireWorkspaceMembership(
                    utilisateur.getId(),
                    espaceId
            );

            return;
        }

        if (destination.matches("^/topic/daily/[0-9]+$")) {

            Integer sessionId = extractId(destination);

            Session session = sessionRepository.findById(sessionId)
                    .orElseThrow(() ->
                            new AccessDeniedException("Session not found")
                    );

            if (session.getEspace() == null) {
                throw new AccessDeniedException(
                        "Session has no workspace"
                );
            }

            requireWorkspaceMembership(
                    utilisateur.getId(),
                    session.getEspace().getId()
            );

            return;
        }

        throw new AccessDeniedException(
                "Subscription destination not allowed"
        );
    }

    private Utilisateur getAuthenticatedUser(
            StompHeaderAccessor accessor
    ) {

        Principal principal = accessor.getUser();

        if (!(principal instanceof JwtAuthenticationToken authentication)
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        String keycloakId = authentication.getToken().getSubject();

        return utilisateurRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() ->
                        new AccessDeniedException("User not registered")
                );
    }

    private void requireWorkspaceMembership(
            Integer utilisateurId,
            Integer espaceId
    ) {

        appartenanceRepository
                .findByUtilisateurIdAndEspaceId(
                        utilisateurId,
                        espaceId
                )
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "User does not belong to this workspace"
                        )
                );
    }

    private Integer extractId(String destination) {

        try {
            return Integer.valueOf(
                    destination.substring(
                            destination.lastIndexOf('/') + 1
                    )
            );
        } catch (NumberFormatException exception) {
            throw new AccessDeniedException(
                    "Invalid destination ID"
            );
        }
    }
}
