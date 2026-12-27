package com.graduate.graidaicommunity.util;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;

/**
 * 上传图片内容校验（BUG-001 / BUG-002）：
 * 通过文件头魔数识别真实图片类型，并对可解码格式做二次 ImageIO 解码校验，
 * 防止把脚本/任意文件改个 .jpg 扩展名就上传成功并可回读。
 */
public final class ImageValidator {

    /** 业务允许的图片类型 */
    public static final List<String> ALLOWED_TYPES = Arrays.asList("jpg", "png", "gif", "webp");

    private ImageValidator() {
    }

    /**
     * 按文件头魔数识别真实图片类型，非图片返回 null
     */
    public static String detectType(byte[] data) {
        if (data == null || data.length < 12) {
            return null;
        }
        // JPEG: FF D8 FF
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G'
                && data[4] == 0x0D && data[5] == 0x0A && data[6] == 0x1A && data[7] == 0x0A) {
            return "png";
        }
        // GIF: GIF87a / GIF89a
        if (data[0] == 'G' && data[1] == 'I' && data[2] == 'F' && data[3] == '8'
                && (data[4] == '7' || data[4] == '9') && data[5] == 'a') {
            return "gif";
        }
        // WEBP: RIFF....WEBP
        if (data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return "webp";
        }
        return null;
    }

    /**
     * 校验字节内容是否为合法图片：魔数识别 + 可解码格式二次解码（webp 仅魔数校验）。
     *
     * @return 识别出的真实类型（jpg/png/gif/webp）；非法文件返回 null
     */
    public static String validate(byte[] data) {
        String type = detectType(data);
        if (type == null) {
            return null;
        }
        if ("webp".equals(type)) {
            return type;
        }
        try {
            return ImageIO.read(new ByteArrayInputStream(data)) == null ? null : type;
        } catch (Exception e) {
            return null;
        }
    }
}
