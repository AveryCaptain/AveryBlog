package net.avery.averyblog.dto;
import lombok.Data;
@Data
public class AdminLoginDTO {
    private String username;
    private String password;
    private String captchaKey;
    private String captchaCode;
}

