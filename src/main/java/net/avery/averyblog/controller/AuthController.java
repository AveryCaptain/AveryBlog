package net.avery.averyblog.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import net.avery.averyblog.common.Result;
import net.avery.averyblog.dto.*;
import net.avery.averyblog.service.AuthService;
import net.avery.averyblog.util.IpUtils;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @Autowired
    private AuthService authService;


    @GetMapping("/captcha")
    public Result<CaptchaVO> getCaptcha() {
        CaptchaVO captchaVO = authService.getCaptcha();
        if(captchaVO != null) {
            return Result.success(captchaVO);
        } else {
            return Result.fail(500, "验证码获取失败");
        }
    }

    @PostMapping("/register")
    public Result<RegisterVO> register(@RequestBody RegisterDTO dto) {
        return Result.success(authService.register(dto));
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginDTO dto, HttpServletRequest request) {
        String ip = IpUtils.getIpAddr(request);
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null) {
            userAgent = request.getHeader("user-agent");
        }
        return Result.success(authService.login(dto,ip,userAgent));
    }

    @PostMapping("/refresh")
    public Result<TokenVO> refresh(@RequestBody RefreshTokenDTO dto) {
        if (dto.getRefreshToken() == null || dto.getRefreshToken().isBlank()) {
            return Result.fail(400, "缺少 refreshToken 参数");
        }
        return Result.success(authService.refresh(dto.getRefreshToken()));
    }

    @PostMapping("/logout")
    public Result<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) LogoutDTO logoutDTO) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.fail(401, "请先登录");
        }
        String accessToken = authHeader.substring(7).trim();
        if (accessToken.isEmpty()) {
            return Result.fail(401, "请先登录");
        }
        String refreshToken = (logoutDTO != null) ? logoutDTO.getRefreshToken() : null;
        authService.logout(accessToken, refreshToken);
        return Result.success("退出成功");
    }

    @PostMapping("/reset-password/question")
    public Result<Void> resetPasswordByQuestion(@RequestBody ResetPasswordByQuestionDTO dto) {
        authService.resetPasswordByQuestion(dto);
        return Result.success("密码重置成功");
    }

    @PostMapping("/reset-password/key")
    public Result<Void> resetPasswordByKey(@RequestBody ResetPasswordByKeyDTO dto) {
        authService.resetPasswordByKey(dto);
        return Result.success("密码重置成功");
    }

    @GetMapping("/security-question")
    public Result<SecurityQuestionVO> getSecurityQuestion(@Valid GetSecurityQuestionDTO dto) {
        SecurityQuestionVO vo = authService.getSecurityQuestion(dto.getUsername());
        return Result.success(vo);
    }

}

