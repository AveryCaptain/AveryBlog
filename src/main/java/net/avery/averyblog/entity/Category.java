package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_category")
public class Category {
    @TableId(value = "id",type = IdType.AUTO)
    private Integer id;
    @TableField("name")
    private String name;
    @TableField("slug")
    private String slug;
    @TableField("parent_id")
    private Integer parentId;
    @TableField("sort_order")
    private Integer sortOrder;
    @TableField("article_count")
    private Integer articleCount;
    @TableField("status")
    private Integer status;
    @TableField(value = "created_at",fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(value = "updated_at",fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

