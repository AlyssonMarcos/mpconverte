package com.mpconverte.api.dto;

import com.mpconverte.lookup.LookupStatus;
import com.mpconverte.lookup.VideoLookup;
import com.mpconverte.ytdlp.VideoInfo;

/** @param info preenchido quando {@code status} é DONE */
public record LookupResponse(String id, LookupStatus status, int progress, VideoInfo info, String error) {

    public static LookupResponse from(VideoLookup lookup) {
        return new LookupResponse(
                lookup.getId(), lookup.getStatus(), lookup.getProgress(), lookup.getInfo(), lookup.getError());
    }
}
