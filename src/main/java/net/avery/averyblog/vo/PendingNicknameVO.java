package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class PendingNicknameVO {
    private Integer reviewId;
    private Integer userId;
    private String username;
    private String currentNickname;
    private String newNickname;
    private LocalDateTime applyTime;
}

