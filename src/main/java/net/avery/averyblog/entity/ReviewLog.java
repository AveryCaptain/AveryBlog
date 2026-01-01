package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_review_log")
public class ReviewLog {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    @TableField("review_type")
    private String reviewType;//comment/avatar/nickname/article
    @TableField("user_id")
    private Integer userId;
    @TableField("old_value")
    private String oldValue;
    @TableField("new_value")
    private String newValue;
    @TableField("admin_id")
    private Integer adminId;
    @TableField("status")
    private Integer status;//0-待审�?1-已通过 2-未通过
    @TableField("remark")
    private String remark;
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField("reviewed_at")
    private LocalDateTime reviewedAt;
}

