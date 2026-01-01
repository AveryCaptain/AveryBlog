package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class PendingAvatarVO {
    private Integer reviewId;
    private Integer userId;
    private String username;
    private String currentAvatar;
    private String newAvatar;
    private LocalDateTime applyTime;
}

