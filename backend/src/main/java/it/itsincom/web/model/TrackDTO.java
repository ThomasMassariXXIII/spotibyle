package it.itsincom.web.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class TrackDTO {
    private int id;
    private String title;
    private String artist;
    private String album;
    private Integer durationSeconds;
    private String mimeType;
    private long sizeBytes;
    private LocalDateTime createdAt;
}
