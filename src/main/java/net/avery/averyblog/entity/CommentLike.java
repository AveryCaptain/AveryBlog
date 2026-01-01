package net.avery.averyblog.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
@Data
@TableName("avery_comment_like")
public class CommentLike {
    @TableId(value = "id",type = IdType.AUTO)
    private Integer id;
    @TableField("comment_id")
    private Integer commentId;
    @TableField("user_id")
    private Integer userId;
    @TableField("created_at")
    private LocalDateTime createAt;
}

