package com.asc.common;

import lombok.Data;

@Data
public class PageQuery {

    private long page = 1;
    private long size = 10;
    private String keyword;
    private Long classId;
    private Long courseId;
    private Long schoolId;
    private Integer status;
    private String level;
    private String bizType;
    private String subject;

    public long getPage() {
        return page < 1 ? 1 : page;
    }

    public long getSize() {
        if (size < 1) {
            return 10;
        }
        return Math.min(size, 200);
    }
}
