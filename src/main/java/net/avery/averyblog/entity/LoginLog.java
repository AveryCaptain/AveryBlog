package net.avery.averyblog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("login_log")
public class LoginLog {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("user_id")
    private Integer user_id;

    @TableField("username")
    private String username;

    @TableField("login_ip")
    private String login_ip;

    @TableField(value = "login_time", fill = FieldFill.INSERT)
    private LocalDateTime login_time;

    @TableField("login_success")
    private Integer login_success;

    @TableField("error_msg")
    private String error_msg;

    @TableField("user_agent")
    private String user_agent;
}
