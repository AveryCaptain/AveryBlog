package net.avery.averyblog.vo;
import lombok.Data;
@Data
public class AdminLoginVO {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long accessTokenExpire;
    private Long refreshTokenExpire;
    private AdminInfoVO adminInfo;
}

