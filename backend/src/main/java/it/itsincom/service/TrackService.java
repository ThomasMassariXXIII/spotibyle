package it.itsincom.service;

import it.itsincom.persistence.entity.Track;
import it.itsincom.persistence.repository.TrackRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class TrackService {
    private final TrackRepository trackRepository;

    public TrackService(TrackRepository trackRepository) {
        this.trackRepository = trackRepository;
    }

    public List<Track> getTracks(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return trackRepository.findAllOrderByCreatedAtDesc();
        }

        return trackRepository.searchByTitleOrArtist(searchTerm.trim());
    }
}
