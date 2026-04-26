package com.streaming.platform.mapper;

import com.streaming.platform.dto.VideoResponse;
import com.streaming.platform.entity.Video;

public final class VideoMapper {

    private VideoMapper() {
    }

    public static VideoResponse toResponse(Video video) {
        return VideoResponse.builder()
                .id(video.getId())
                .title(video.getTitle())
                .description(video.getDescription())
                .filePath(video.getFilePath())
                .size(video.getSize())
                .createdAt(video.getCreatedAt())
                .build();
    }
}

