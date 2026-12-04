package it.itsincom.web.mapper;

import it.itsincom.persistence.entity.Track;
import it.itsincom.web.model.TrackDTO;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class TrackMapper {
    public TrackDTO toDTO(Track track) {
        TrackDTO trackDTO = new TrackDTO();
        trackDTO.setId(track.getId());
        trackDTO.setTitle(track.getTitle());
        trackDTO.setArtist(track.getArtist());
        trackDTO.setAlbum(track.getAlbum());
        trackDTO.setDurationSeconds(track.getDurationSeconds());
        trackDTO.setMimeType(track.getMimeType());
        trackDTO.setSizeBytes(track.getSizeBytes());
        trackDTO.setCreatedAt(track.getCreatedAt());
        return trackDTO;
    }
}
