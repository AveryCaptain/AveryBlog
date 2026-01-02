package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Integer id;
    @TableField("username")
    private String username;
    @TableField("password")
    private String password;
    @TableField("nickname")
    private String nickname;
    @TableField("avatar")
    private String avatar;
    @TableField("avatar_status")
    private Integer avatarStatus;
    @TableField("nickname_status")
    private Integer nicknameStatus;
    @TableField("random_key")
    private String randomKey;
    @TableField("question")
    private String question;
    @TableField("answer")
    private String answer;
    @TableField("status")
    private Integer status;
    @TableField("login_count")
    private Integer loginCount;
    @TableField("last_login_ip")
    private String lastLoginIp;
    @TableField("last_login_time")
    private LocalDateTime lastLoginTime;
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createAt;
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateAt;
    @TableField("deleted_at")
    private LocalDateTime deleteAt;
    @TableLogic
    @TableField("deleted")
    private Integer deleted;
    @TableField("delete_reason")
    private String deleteReason;
    @TableField("delete_status")
    private Integer deleteStatus;
    @TableField("delete_time")
    private LocalDateTime deleteTime;
}

