package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_admin")
public class Admin {
    @TableId(value = "id",type = IdType.AUTO)
    private Integer id;
    @TableField("username")
    private String username;
    @TableField("password")
    private String password;
    @TableField("avatar")
    private String avatar;
    @TableField("role")
    private String role;
    @TableField("login_count")
    private Integer loginCount;
    @TableField("last_login_ip")
    private String lastLoginIp;
    @TableField("last_login_time")
    private LocalDateTime lastLoginTime;
    @TableField("created_at")
    private LocalDateTime createdAt;
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}

