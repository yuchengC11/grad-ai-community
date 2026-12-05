package com.graduate.graidaicommunity.controller;

import com.graduate.graidaicommunity.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 通用图片上传：帖子封面、帖子插图、后续轮播图都走这里。
 * 需要登录，不做匿名放行。
 */
@RestController
@RequestMapping("/upload")
public class UploadController {

    @Value("${upload.local-path}")
    private String uploadLocalPath;

    @PostMapping("/image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.getSize() > 5 * 1024 * 1024) {
            return Result.fail(400, "图片大小不能超过5MB");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isEmpty()) {
            return Result.fail(400, "文件名不能为空");
        }
        int dot = originalName.lastIndexOf(".");
        if (dot == -1 || dot == originalName.length() - 1) {
            return Result.fail(400, "文件缺少扩展名");
        }
        String ext = originalName.substring(dot + 1).toLowerCase();
        List<String> allowed = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");
        if (!allowed.contains(ext)) {
            return Result.fail(400, "仅支持jpg/png/gif/webp格式");
        }

        String fileName = UUID.randomUUID().toString() + "." + ext;
        try {
            String uploadPath = uploadLocalPath + File.separator + "images" + File.separator;
            File dir = new File(uploadPath);
            if (!dir.exists() && !dir.mkdirs()) {
                return Result.fail(500, "创建上传目录失败");
            }
            // 必须用绝对路径：相对路径会被容器按临时目录解析，导致目录不存在而抛 IOException
            File dest = new File(dir, fileName).getAbsoluteFile();
            file.transferTo(dest);
            return Result.success("/uploads/images/" + fileName);
        } catch (IOException e) {
            return Result.fail(500, "图片上传失败");
        }
    }
}
