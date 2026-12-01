package com.asc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CommentDTO {

    @NotNull(message = "缺少作品")
    private Long workId;

    @NotBlank(message = "请填写点评内容")
    private String content;

    /** A 优秀 / B 良好 / C 合格 */
    private String level = "B";

    /** 本次发放积分，为空时按等级规则计算 */
    private Integer score;

    private Long templateId;
}
