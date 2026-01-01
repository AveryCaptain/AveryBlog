package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_feedback")
public class Feedback {
    @TableId(value = "id",type = IdType.AUTO)
    private Integer id;
    @TableField("user_id")
    private Integer userId;
    @TableField("type")
    private String type;
    @TableField("title")
    private String title;
    @TableField("content")
    private String content;
    @TableField("contact_info")
    private String contactInfo;//联系方式
    @TableField("status")
    private Integer status;//0-待处�?1-处理�?2-已处�?
    @TableField("admin_reply")
    private String adminReply;
    @TableField(value = "created_at",fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(value = "updated_at",fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

