package com.guilin.tourism.controller;

import com.guilin.tourism.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.util.UUID;

@Api(tags = "文件上传")
@RestController
@RequestMapping("/api/file")
public class FileController {

    @Value("${file.upload-path}")
    private String uploadPath;

    @ApiOperation("上传图片")
    @PostMapping("/upload")
    public Result<?> upload(@RequestParam("file") MultipartFile file) {
        try {
            String suffix = file.getOriginalFilename().substring(
                    file.getOriginalFilename().lastIndexOf("."));
            String fileName = UUID.randomUUID().toString().replace("-", "") + suffix;
            File dest = new File(uploadPath + fileName);
            dest.getParentFile().mkdirs();
            file.transferTo(dest);
            return Result.success("/files/" + fileName);
        } catch (Exception e) {
            return Result.error("上传失败: " + e.getMessage());
        }
    }
}
