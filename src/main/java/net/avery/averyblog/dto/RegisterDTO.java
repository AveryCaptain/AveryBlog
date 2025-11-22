package net.avery.averyblog.dto;

import lombok.Data;

@Data
public class RegisterDTO {
    private String username;
    private String password;
    private String captchaKey;
    private String captchaCode;
    private String question;
    private String answer;
}
