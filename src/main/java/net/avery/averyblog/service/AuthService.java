package net.avery.averyblog.service;

import net.avery.averyblog.dto.RegisterDTO;
import net.avery.averyblog.dto.ResetPasswordByKeyDTO;
import net.avery.averyblog.dto.ResetPasswordByQuestionDTO;
import net.avery.averyblog.vo.CaptchaVO;
import net.avery.averyblog.dto.LoginDTO;
import net.avery.averyblog.vo.LoginVO;
import net.avery.averyblog.vo.RegisterVO;
import net.avery.averyblog.vo.TokenVO;

public interface AuthService {
    CaptchaVO getCaptcha();
    LoginVO login(LoginDTO dto, String ip, String userAgent);
    TokenVO refresh(String refreshToken);
    RegisterVO register(RegisterDTO dto);

    void logout(String accessToken, String refreshToken);

    void resetPasswordByQuestion(ResetPasswordByQuestionDTO dto);

    void resetPasswordByKey(ResetPasswordByKeyDTO dto);
}
