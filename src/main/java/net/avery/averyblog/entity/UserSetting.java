package net.avery.averyblog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_setting")
public class UserSetting {

    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("user_id")
    private Integer user_id;

    @TableField("theme")
    private String theme;

    @TableField("language")
    private String language;

    @TableField("receive_comment_notifications")
    private Integer receive_comment_notifications;

    @TableField("avatar_change_reason")
    private String avatar_change_reason;

    @TableField("nickname_change_reason")
    private String nickname_change_reason;

    @TableField(value = "update_at",fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime update_at;

}
