package com.graduate.graidaicommunity.vo;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;

@Data
public class PostPublishDTO {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题最多 200 个字符")
    private String title;

    @NotBlank(message = "内容不能为空")
    private String content;

    /** 栏目分类，可不填；填了话题时会自动按话题所属栏目回填 */
    private Integer categoryId;

    /** 预设话题标签 id，最多 3 个，可不选 */
    @Size(max = 3, message = "最多选择 3 个话题")
    private List<Long> tagIds;

    /** 封面图 URL，可为空；编辑时不传表示保持原封面 */
    @Size(max = 255, message = "封面地址过长")
    private String coverImage;

    /** 图集，最多 5 张，第一张作为封面；编辑时不传表示保持原图集 */
    @Size(max = 5, message = "最多上传 5 张图片")
    private List<String> images;
}