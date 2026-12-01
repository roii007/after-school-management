package com.asc.service;

import com.asc.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class UploadService {

    private static final List<String> IMAGE_EXT = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");
    private static final List<String> VIDEO_EXT = Arrays.asList("mp4", "mov", "avi", "webm");

    @Value("${asc.upload.dir:./uploads}")
    private String uploadDir;

    @Value("${asc.upload.public-prefix:/uploads}")
    private String publicPrefix;

    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的文件");
        }
        String original = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename() : "file";
        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        int mediaType;
        if (IMAGE_EXT.contains(ext)) {
            mediaType = 1;
        } else if (VIDEO_EXT.contains(ext)) {
            mediaType = 2;
        } else {
            throw new BizException("仅支持图片（jpg/png/gif/webp）或视频（mp4/mov/avi/webm）");
        }
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path dir = Paths.get(uploadDir, date).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(fileName);
            file.transferTo(target.toFile());

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("fileName", original);
            result.put("url", publicPrefix + "/" + date + "/" + fileName);
            result.put("mediaType", mediaType);
            result.put("size", file.getSize());
            return result;
        } catch (IOException e) {
            throw new BizException("文件保存失败：" + e.getMessage());
        }
    }
}
