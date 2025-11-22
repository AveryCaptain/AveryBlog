package net.avery.averyblog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("captcha")
public class Captcha {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("captcha_key")
    private String captchaKey;

    @TableField("captcha_code")
    private String captchaCode;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField("expire_time")
    private LocalDateTime expireTime;

    @TableField("used")
    private Integer used;
}
