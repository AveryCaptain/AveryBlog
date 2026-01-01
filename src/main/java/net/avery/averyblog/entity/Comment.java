package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_comment")
public class Comment {
    @TableId(value = "id",type = IdType.AUTO)
    private Integer id;
    @TableField("article_id")
    private Integer articleId;
    @TableField("user_id")
    private Integer userId;
    @TableField("parent_id")
    private Integer parentId;
    @TableField("content")
    private String content;
    @TableField("like_count")
    private Integer likeCount;
    @TableField("status")
    private Integer status;
    @TableField(value = "created_at",fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(value = "updated_at",fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    @TableField("deleted_at")
    private LocalDateTime deletedAt;
    @TableField("deleted")
    private Integer deleted;
}

