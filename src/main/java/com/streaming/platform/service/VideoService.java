package com.streaming.platform.service;

import com.streaming.platform.dto.VideoResponse;
import org.springframework.web.multipart.MultipartFile;

public interface VideoService {
    VideoResponse uploadVideo(MultipartFile file, String title, String description);
}

