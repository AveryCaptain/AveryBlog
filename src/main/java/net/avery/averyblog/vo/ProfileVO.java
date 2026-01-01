package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class ProfileVO {
    private Integer userId;
    private String username;
    private String nickname;
    private String avatar;
    private LocalDateTime birthday;
    private String bio;
    private LocalDateTime createTime;
    private SettingVO setting;
}

