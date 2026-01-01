package net.avery.averyblog.service;
import jakarta.validation.constraints.NotBlank;
import net.avery.averyblog.dto.RegisterDTO;
import net.avery.averyblog.dto.ResetPasswordByKeyDTO;
import net.avery.averyblog.dto.ResetPasswordByQuestionDTO;
import net.avery.averyblog.vo.*;
import net.avery.averyblog.dto.LoginDTO;
public interface AuthService {
    CaptchaVO getCaptcha();
    LoginVO login(LoginDTO dto, String ip, String userAgent);
    TokenVO refresh(String refreshToken);
    RegisterVO register(RegisterDTO dto);
    void logout(String accessToken, String refreshToken);
    void resetPasswordByQuestion(ResetPasswordByQuestionDTO dto);
    void resetPasswordByKey(ResetPasswordByKeyDTO dto);
    SecurityQuestionVO getSecurityQuestion(@NotBlank String username);
}
