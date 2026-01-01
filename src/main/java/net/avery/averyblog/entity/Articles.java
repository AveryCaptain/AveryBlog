package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_article")
public class Articles {
    @TableId(type = IdType.AUTO)
    private Integer id;
    @TableField("title")
    private String title;
    @TableField("content")
    private String content;
    @TableField("content_html")
    private String contentHtml;
    @TableField("summary")
    private String summary;
    @TableField("cover_image")
    private String coverImage;
    @TableField("author_id")
    private Integer authorId;
    @TableField("category_id")
    private Integer categoryId;
    @TableField("view_count")
    private Integer viewCount;
    @TableField("like_count")
    private Integer likeCount;
    @TableField("collect_count")
    private Integer collectCount;
    @TableField("comment_count")
    private Integer commentCount;
    @TableField("status")
    private Integer status;
    @TableField("is_top")
    private Integer isTop;
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    @TableField("published_at")
    private LocalDateTime publishedAt;
    @TableField("deleted_at")
    private LocalDateTime deletedAt;
    @TableField("deleted")
    private Integer deleted;
    @TableField("articles_status")
    private Integer articlesStatus;
    @TableField(exist = false)
    private Integer relevance;//表中不存在，用来统计相关�?
}

