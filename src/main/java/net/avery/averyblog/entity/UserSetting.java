package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_user_setting")
public class UserSetting {
    @TableId(type = IdType.AUTO)
    private Integer id;
    @TableField("user_id")
    private Integer user_id;
    @TableField("theme")
    private String theme;
    @TableField("language")
    private String language;
    @TableField(exist = false)
    private Integer receive_comment_notifications;
    @TableField(exist = false)
    private String avatar_change_reason;
    @TableField(exist = false)
    private String nickname_change_reason;
    @TableField(value = "updated_at",fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateAt;
}

