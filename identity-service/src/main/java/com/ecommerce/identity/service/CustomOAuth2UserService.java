package com.ecommerce.identity.service;

import com.ecommerce.identity.entity.AuthProvider;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.repository.UserRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads Google/GitHub OAuth2 user profiles and provisions or updates the corresponding {@link User}.
 */
@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;

    public CustomOAuth2UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId().toLowerCase();
        return processOAuth2User(registrationId, oAuth2User.getAttributes());
    }

    /**
     * Upserts the OAuth2 user into the database and returns an enriched {@link OAuth2User}.
     */
    @Transactional
    public OAuth2User processOAuth2User(String registrationId, Map<String, Object> attributes) {
        AuthProvider provider = switch (registrationId.toLowerCase()) {
            case "google" -> AuthProvider.GOOGLE;
            case "github" -> AuthProvider.GITHUB;
            default -> throw new OAuth2AuthenticationException(
                    new OAuth2Error("unsupported_provider"),
                    "Unsupported OAuth2 provider: " + registrationId
            );
        };

        String providerId = extractProviderId(provider, attributes);
        String email = extractEmail(provider, attributes);
        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("email_not_found"),
                    "Email address not provided by " + provider.name()
            );
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .map(existing -> updateExistingUser(existing, provider, providerId))
                .orElseGet(() -> createNewOAuthUser(normalizedEmail, provider, providerId));

        Map<String, Object> enrichedAttributes = new HashMap<>(attributes);
        enrichedAttributes.put("email", user.getEmail());
        enrichedAttributes.put("role", user.getRole().name());

        return new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())),
                enrichedAttributes,
                "email"
        );
    }

    private User createNewOAuthUser(String email, AuthProvider provider, String providerId) {
        User user = new User();
        user.setEmail(email);
        user.setPassword(null);
        user.setRole(Role.B2C);
        user.setProvider(provider);
        user.setProviderId(providerId);
        return userRepository.save(user);
    }

    private User updateExistingUser(User user, AuthProvider provider, String providerId) {
        if (user.getProvider() == AuthProvider.LOCAL) {
            user.setProvider(provider);
        }
        if (providerId != null && !providerId.isBlank()) {
            user.setProviderId(providerId);
        }
        return userRepository.save(user);
    }

    private String extractProviderId(AuthProvider provider, Map<String, Object> attributes) {
        Object id = provider == AuthProvider.GOOGLE ? attributes.get("sub") : attributes.get("id");
        return id != null ? String.valueOf(id) : null;
    }

    private String extractEmail(AuthProvider provider, Map<String, Object> attributes) {
        Object email = attributes.get("email");
        if (email != null && !String.valueOf(email).isBlank()) {
            return String.valueOf(email);
        }
        if (provider == AuthProvider.GITHUB && attributes.get("login") != null) {
            return attributes.get("login") + "@users.noreply.github.com";
        }
        return null;
    }
}
