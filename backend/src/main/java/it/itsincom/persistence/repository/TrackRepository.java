package it.itsincom.persistence.repository;

import it.itsincom.persistence.entity.Track;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@ApplicationScoped
public class TrackRepository implements PanacheRepositoryBase<Track, Integer> {
    private final EntityManager entityManager;

    public TrackRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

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

    public boolean hasAudio(int trackId) {
        Number count = (Number) entityManager.createNativeQuery(
                        "SELECT COUNT(*) FROM track_audio WHERE track_id = :trackId")
                .setParameter("trackId", trackId)
                .getSingleResult();
        return count.longValue() > 0;
    }

    public byte[] findAudioChunk(int trackId, long offset, int length) {
        return (byte[]) entityManager.createNativeQuery("""
                        SELECT substring(audio_data FROM :start FOR :length)
                        FROM track_audio
                        WHERE track_id = :trackId
                        """)
                .setParameter("start", Math.toIntExact(offset + 1))
                .setParameter("length", length)
                .setParameter("trackId", trackId)
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null);
    }
}
