package net.avery.averyblog.vo;
import lombok.Data;
@Data
public class AdminRefreshTokenVO {
    private String accessToken;
    private String refreshToken;
    private Long accessTokenExpire;
}

