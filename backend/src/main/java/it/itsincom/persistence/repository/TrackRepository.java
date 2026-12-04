package it.itsincom.persistence.repository;

import it.itsincom.persistence.entity.Track;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@ApplicationScoped
public class TrackRepository implements PanacheRepositoryBase<Track, Integer> {
    public List<Track> findAllOrderByCreatedAtDesc() {
        return find("order by createdAt desc").list();
    }

    public List<Track> searchByTitleOrArtist(String searchTerm) {
        String searchPattern = "%" + searchTerm.toLowerCase(Locale.ROOT) + "%";
        String query = """
                lower(title) like :searchPattern
                or lower(artist) like :searchPattern
                order by createdAt desc
                """;
        return find(query, Map.of("searchPattern", searchPattern)).list();
    }
}
