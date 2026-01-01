package net.avery.averyblog.dto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
@Data
public class SecurityQuestionDTO {
    @NotBlank(message = "问题不能设置为空")
    @Max(value = 20,message = "问题长度不能超过20个字符")
    private String question;
    @NotBlank(message = "答案不能设置为空")
    @Max(value = 20,message = "答案长度不能超过20个字符")
    private String answer;
    @NotBlank(message = "密码不能为空")
    private String password;
}

