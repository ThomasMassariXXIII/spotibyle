package it.itsincom.service.model;

import it.itsincom.persistence.entity.Track;

public record TrackUploadResult(Track track, String error) {
    public static TrackUploadResult success(Track track) {
        return new TrackUploadResult(track, null);
    }

    public static TrackUploadResult failure(String error) {
        return new TrackUploadResult(null, error);
    }

    public boolean isSuccess() {
        return track != null;
    }
}
