package it.itsincom.persistence.repository;

import it.itsincom.persistence.entity.User;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Locale;
import java.util.Map;

@ApplicationScoped
public class UserRepository implements PanacheRepositoryBase<User, Integer> {
    public boolean existsByEmail(String email) {
        return count("lower(email) = ?1", email.toLowerCase(Locale.ROOT)) > 0;
    }

    public boolean existsByUsername(String username) {
        return count("lower(username) = ?1", username.toLowerCase(Locale.ROOT)) > 0;
    }

    public User findByIdentifier(String identifier) {
        String query = "lower(email) = :identifier or lower(username) = :identifier";
        return find(query, Map.of("identifier", identifier.toLowerCase(Locale.ROOT))).firstResult();
    }

    public User findByEmail(String email) {
        return find("lower(email) = ?1", email.toLowerCase(Locale.ROOT)).firstResult();
    }
}
