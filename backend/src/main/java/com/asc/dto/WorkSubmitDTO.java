package com.asc.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class WorkSubmitDTO {

    @NotNull(message = "请选择学生")
    private Long studentId;

    @NotNull(message = "请选择课程")
    private Long courseId;

    private Long lessonId;

    private String title;

    /** 1 图片 2 视频 */
    private Integer workType = 1;

    private String cover;

    private String description;

    private List<MediaItem> mediaList = new ArrayList<>();

    @Data
    public static class MediaItem {
        private Integer mediaType = 1;
        private String mediaUrl;
        private String thumbUrl;
        private Long fileSize;
        private Integer duration;
    }
}
