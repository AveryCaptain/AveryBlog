package net.avery.averyblog.dto;

import lombok.Data;

@Data
public class ResetPasswordByKeyDTO {
    private String username;
    private String randomKey;
    private String newPassword;
}
