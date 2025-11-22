package net.avery.averyblog.dto;

import lombok.Data;

@Data
public class ResetPasswordByQuestionDTO {
    private String username;
    private String Question;
    private String Answer;
    private String newPassword;
}
