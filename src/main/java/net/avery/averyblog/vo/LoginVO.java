package net.avery.averyblog.vo;

import lombok.Data;

@Data
public class LoginVO {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long accessTokenExpire;
    private Long refreshTokenExpire;
    private Integer userId;
    private String username;
    private String avatar;
    private String nickname;
}
