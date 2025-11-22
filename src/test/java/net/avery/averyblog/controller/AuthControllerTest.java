package net.avery.averyblog.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.avery.averyblog.dto.LoginDTO;
import net.avery.averyblog.dto.RegisterDTO;
import net.avery.averyblog.dto.ResetPasswordByQuestionDTO;
import net.avery.averyblog.dto.ResetPasswordByKeyDTO;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.service.AuthService;
import net.avery.averyblog.vo.CaptchaVO;
import net.avery.averyblog.vo.LoginVO;
import net.avery.averyblog.vo.RegisterVO;
import net.avery.averyblog.vo.TokenVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AuthController 单元测试类
 * 测试登录、注册、验证码、令牌刷新等功能
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("认证控制器测试")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    private CaptchaVO mockCaptchaVO;
    private LoginDTO loginDTO;
    private LoginVO loginVO;
    private RegisterDTO registerDTO;
    private RegisterVO registerVO;
    private TokenVO tokenVO;
    private ResetPasswordByQuestionDTO resetPasswordByQuestionDTO;
    private ResetPasswordByKeyDTO resetPasswordByKeyDTO;

    /**
     * 在每个测试方法执行前初始化测试数据
     */
    @BeforeEach
    void setUp() {
        // 初始化验证码响应数据
        mockCaptchaVO = new CaptchaVO();
        mockCaptchaVO.setCaptchaKey("test-captcha-key-12345");
        mockCaptchaVO.setCaptchaImage("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA...");

        // 初始化登录请求数据
        loginDTO = new LoginDTO();
        loginDTO.setUsername("testuser");
        loginDTO.setPassword("TestPass123!");
        loginDTO.setCaptchaKey("test-captcha-key-12345");
        loginDTO.setCaptchaCode("1234");

        // 初始化登录响应数据
        loginVO = new LoginVO();
        loginVO.setAccessToken("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...");
        loginVO.setRefreshToken("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...");
        loginVO.setTokenType("JWT");
        loginVO.setAccessTokenExpire(3600000L); // 1小时
        loginVO.setRefreshTokenExpire(604800000L); // 7天
        loginVO.setUserId(1);
        loginVO.setUsername("testuser");
        loginVO.setNickname("测试用户");
        loginVO.setAvatar("http://example.com/avatar.jpg");

        // 初始化注册请求数据
        registerDTO = new RegisterDTO();
        registerDTO.setUsername("newuser123");
        registerDTO.setPassword("NewPass123!");
        registerDTO.setCaptchaKey("test-captcha-key-67890");
        registerDTO.setCaptchaCode("5678");
        registerDTO.setQuestion("What is your pet's name?");
        registerDTO.setAnswer("Fluffy");

        // 初始化注册响应数据
        registerVO = new RegisterVO();
        registerVO.setUserId(2);
        registerVO.setUserName("newuser123");
        registerVO.setRandomKey("A1b2C3d4E5f6G7h8");

        // 初始化令牌刷新响应数据
        tokenVO = new TokenVO(
                "new-access-token-eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
                "new-refresh-token-eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
                3600000L,
                604800000L
        );

        // 初始化通过密保问题重置密码的请求数据
        resetPasswordByQuestionDTO = new ResetPasswordByQuestionDTO();
        resetPasswordByQuestionDTO.setUsername("testuser");
        resetPasswordByQuestionDTO.setQuestion("What is your pet's name?");
        resetPasswordByQuestionDTO.setAnswer("Fluffy");
        resetPasswordByQuestionDTO.setNewPassword("NewSecurePass123!");

        // 初始化通过密钥重置密码的请求数据
        resetPasswordByKeyDTO = new ResetPasswordByKeyDTO();
        resetPasswordByKeyDTO.setUsername("testuser");
        resetPasswordByKeyDTO.setRandomKey("A1b2C3d4E5f6G7h8");
        resetPasswordByKeyDTO.setNewPassword("NewSecurePass456!");
    }

    private static final String VALID_ACCESS_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjk5OTk5OTk5OTl9.valid-signature";
    private static final String VALID_REFRESH_TOKEN = "refresh-eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.xxxxxx";

    /**
     * 测试获取验证码接口 - 成功场景
     * 验证是否能正确返回验证码信息
     */
    @Test
    @DisplayName("获取验证码 - 成功")
    void testGetCaptcha_Success() throws Exception {
        // 模拟服务层返回验证码数据
        when(authService.getCaptcha()).thenReturn(mockCaptchaVO);

        // 执行 GET 请求并验证响应
        mockMvc.perform(get("/api/v1/auth/captcha")
                        .with(csrf())) // 添加 CSRF token（Spring Security 需要）
                .andDo(print()) // 打印请求和响应详情
                .andExpect(status().isOk()) // 验证 HTTP 状态码为 200
                .andExpect(jsonPath("$.code").value(200)) // 验证响应码
                .andExpect(jsonPath("$.msg").value("success"))
                .andExpect(jsonPath("$.data.captchaKey").value("test-captcha-key-12345"))
                .andExpect(jsonPath("$.data.captchaImage").exists()); // 验证图片数据存在
    }

    /**
     * 测试获取验证码接口 - 失败场景
     * 当服务层返回 null 时应返回失败响应
     */
    @Test
    @DisplayName("获取验证码 - 失败（服务返回null）")
    void testGetCaptcha_Failure() throws Exception {
        // 模拟服务层返回 null（验证码生成失败）
        when(authService.getCaptcha()).thenReturn(null);

        // 执行请求并验证失败响应
        mockMvc.perform(get("/api/v1/auth/captcha")
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("验证码获取失败"))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    /**
     * 测试用户注册接口 - 成功场景
     * 验证注册流程是否正常，返回用户ID和随机密钥
     */
    @Test
    @DisplayName("用户注册 - 成功")
    void testRegister_Success() throws Exception {
        // 模拟服务层注册成功
        when(authService.register(any(RegisterDTO.class))).thenReturn(registerVO);

        // 执行 POST 请求（发送 JSON 格式的注册数据）
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.userId").value(2))
                .andExpect(jsonPath("$.data.userName").value("newuser123"))
                .andExpect(jsonPath("$.data.randomKey").value("A1b2C3d4E5f6G7h8"));
    }

    /**
     * 测试用户注册接口 - 用户名已存在
     * 模拟业务异常场景（由 GlobalExceptionHandler 捕获）
     */
    @Test
    @DisplayName("用户注册 - 用户名已存在")
    void testRegister_UsernameExists() throws Exception {
        // 模拟服务层抛出用户名已存在异常
        when(authService.register(any(RegisterDTO.class)))
                .thenThrow(new BusinessException("用户名已存在"));

        // 验证异常被正确处理（根据项目实际异常处理机制调整）
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("用户名已存在"))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    /**
     * 测试用户登录接口 - 成功场景
     * 验证登录成功后返回访问令牌、刷新令牌及用户信息
     */
    @Test
    @DisplayName("用户登录 - 成功")
    void testLogin_Success() throws Exception {
        // 模拟服务层登录成功
        when(authService.login(any(LoginDTO.class), anyString(), anyString()))
                .thenReturn(loginVO);

        // 执行登录请求
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO))
                        .header("User-Agent", "Mozilla/5.0"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.accessToken").exists())
                .andExpect(jsonPath("$.data.refreshToken").exists())
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.nickname").value("测试用户"));
    }

    /**
     * 测试用户登录接口 - 验证码错误
     */
    @Test
    @DisplayName("用户登录 - 验证码错误")
    void testLogin_InvalidCaptcha() throws Exception {
        // 模拟服务层抛出验证码错误异常
        when(authService.login(any(LoginDTO.class), anyString(), anyString()))
                .thenThrow(new BusinessException("验证码错误"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO))
                        .header("User-Agent", "Mozilla/5.0"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("验证码错误"))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    /**
     * 测试用户登录接口 - 用户名或密码错误
     */
    @Test
    @DisplayName("用户登录 - 用户名或密码错误")
    void testLogin_InvalidCredentials() throws Exception {
        // 模拟服务层抛出认证失败异常
        when(authService.login(any(LoginDTO.class), anyString(), anyString()))
                .thenThrow(new BusinessException("用户名或密码错误"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO))
                        .header("User-Agent", "Mozilla/5.0"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("用户名或密码错误"))
                .andExpect(jsonPath("$.data").isEmpty());

    }

    /**
     * 测试刷新令牌接口 - 成功场景
     * 验证使用 refreshToken 换取新的令牌对
     */
    @Test
    @DisplayName("刷新令牌 - 成功")
    void testRefresh_Success() throws Exception {
        // 模拟服务层刷新令牌成功
        when(authService.refresh(anyString())).thenReturn(tokenVO);

        // 执行刷新令牌请求
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(csrf())
                        .param("refreshToken", "old-refresh-token-eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.accessToken").value("new-access-token-eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."))
                .andExpect(jsonPath("$.data.refreshToken").value("new-refresh-token-eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."))
                .andExpect(jsonPath("$.data.expiresIn").value(3600000L))
                .andExpect(jsonPath("$.data.refreshExpiresIn").value(604800000L));
    }

    /**
     * 测试刷新令牌接口 - refreshToken 已过期
     */
    @Test
    @DisplayName("刷新令牌 - refreshToken 已过期")
    void testRefresh_ExpiredToken() throws Exception {
        // 模拟服务层抛出令牌过期异常
        when(authService.refresh(anyString()))
                .thenThrow(new BusinessException("refresh token 已过期"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(csrf())
                        .param("refreshToken", "expired-refresh-token"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("refresh token 已过期"))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    /**
     * 测试刷新令牌接口 - refreshToken 不匹配
     */
    @Test
    @DisplayName("刷新令牌 - refreshToken 不匹配")
    void testRefresh_TokenMismatch() throws Exception {
        when(authService.refresh(anyString()))
                .thenThrow(new BusinessException(500, "refresh token 不匹配")); // 推荐抛业务异常

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(csrf())
                        .param("refreshToken", "invalid-refresh-token"))
                .andDo(print())
                .andExpect(status().isOk())                    // 必须是 200！
                .andExpect(jsonPath("$.code").value(500))     // 你的业务错误码
                .andExpect(jsonPath("$.msg").value("refresh token 不匹配"))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    /**
     * 测试刷新令牌接口 - 缺少必填参数
     */
    @Test
    @DisplayName("刷新令牌 - 缺少 refreshToken 参数")
    void testRefresh_MissingParameter() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(csrf()))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.msg").value("缺少 refreshToken 参数"));
    }

    /**
     * 集成测试：完整的注册-登录-刷新流程
     * 模拟真实用户从注册到使用刷新令牌的完整流程
     */
    @Test
    @DisplayName("集成测试 - 注册-登录-刷新完整流程")
    void testCompleteAuthFlow() throws Exception {
        // 1. 获取验证码
        when(authService.getCaptcha()).thenReturn(mockCaptchaVO);
        mockMvc.perform(get("/api/v1/auth/captcha").with(csrf()))
                .andExpect(status().isOk());

        // 2. 注册新用户
        when(authService.register(any(RegisterDTO.class))).thenReturn(registerVO);
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").exists());

        // 3. 用户登录
        when(authService.login(any(LoginDTO.class), anyString(), anyString())).thenReturn(loginVO);
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDTO))
                        .header("User-Agent", "Mozilla/5.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").exists())
                .andExpect(jsonPath("$.data.refreshToken").exists());

        // 4. 刷新令牌
        when(authService.refresh(anyString())).thenReturn(tokenVO);
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(csrf())
                        .param("refreshToken", loginVO.getRefreshToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").exists())
                .andExpect(jsonPath("$.data.refreshToken").exists());
    }

    @Test
    @DisplayName("退出登录 - 成功退出（携带 accessToken + refreshToken）")
    void logout_Success_WithBothTokens() throws Exception {
        // Mock Service 不抛异常 = 成功
        willDoNothing().given(authService).logout(anyString(), anyString());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(csrf())
                        .header("Authorization", "Bearer " + VALID_ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + VALID_REFRESH_TOKEN + "\"}"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("退出成功"))
                .andExpect(jsonPath("$.data").isEmpty());

        // 验证 Service 方法被正确调用
        verify(authService, times(1)).logout(VALID_ACCESS_TOKEN, VALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("退出登录 - 成功退出（只传 accessToken，不传 refreshToken）")
    void logout_Success_OnlyAccessToken() throws Exception {
        willDoNothing().given(authService).logout(anyString(), isNull());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(csrf())
                        .header("Authorization", "Bearer " + VALID_ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))  // refreshToken 为空
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(authService, times(1)).logout(VALID_ACCESS_TOKEN, null);
    }

    @Test
    @DisplayName("退出登录 - 未登录（无 accessToken）")
    void logout_Unauthenticated_NoAccessToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + VALID_REFRESH_TOKEN + "\"}"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("请先登录")); // 或你定义的提示

        // 确保 service 根本没被调用
        verify(authService, never()).logout(any(), any());
    }

    @Test
    @DisplayName("退出登录 - accessToken 为空字符串")
    void logout_AccessToken_Empty() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(csrf())
                        .header("Authorization", "Bearer   ")  // 故意传一堆空格
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + VALID_REFRESH_TOKEN + "\"}"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));

        verify(authService, never()).logout(any(), any());
    }


    @Test
    @DisplayName("退出登录 - accessToken 格式错误（不带 Bearer）")
    void logout_InvalidAuthorizationHeader() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(csrf())
                        .header("Authorization", VALID_ACCESS_TOKEN) // 没带 Bearer
                        .contentType(MediaType.APPLICATION_JSON) // <-- 添加此行
                        .content("{\"refreshToken\": \"" + VALID_REFRESH_TOKEN + "\"}"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));

        verify(authService, never()).logout(any(), any());
    }

    // ==================== 重置密码（通过密保问题）相关测试 ====================

    /**
     * 测试通过密保问题重置密码 - 成功场景
     */
    @Test
    @DisplayName("通过密保问题重置密码 - 成功")
    void resetPasswordByQuestion_Success() throws Exception {
        // Mock Service 不抛异常 = 成功
        willDoNothing().given(authService).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));

        mockMvc.perform(post("/api/v1/auth/reset-password/question")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByQuestionDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("密码重置成功"))
                .andExpect(jsonPath("$.data").isEmpty());

        // 验证 Service 方法被正确调用
        verify(authService, times(1)).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));
    }

    /**
     * 测试通过密保问题重置密码 - 用户不存在
     */
    @Test
    @DisplayName("通过密保问题重置密码 - 用户不存在")
    void resetPasswordByQuestion_UserNotFound() throws Exception {
        // Mock Service 抛出用户不存在异常
        doThrow(new BusinessException(401, "用户不存在"))
                .when(authService).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));

        mockMvc.perform(post("/api/v1/auth/reset-password/question")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByQuestionDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("用户不存在"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(authService, times(1)).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));
    }

    /**
     * 测试通过密保问题重置密码 - 密保答案错误
     */
    @Test
    @DisplayName("通过密保问题重置密码 - 密保答案错误")
    void resetPasswordByQuestion_WrongAnswer() throws Exception {
        // Mock Service 抛出密保答案错误异常
        doThrow(new BusinessException(401, "密保答案错误"))
                .when(authService).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));

        mockMvc.perform(post("/api/v1/auth/reset-password/question")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByQuestionDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("密保答案错误"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(authService, times(1)).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));
    }

    /**
     * 测试通过密保问题重置密码 - 新密码格式不符合要求
     */
    @Test
    @DisplayName("通过密保问题重置密码 - 新密码格式不符合要求")
    void resetPasswordByQuestion_InvalidPasswordFormat() throws Exception {
        // Mock Service 抛出密码格式错误异常
        doThrow(new BusinessException(401, "新密码必须包含至少一个大写字母、一个小写字母、一个数字和一个特殊字符，且长度不少于8个字符"))
                .when(authService).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));

        // 构造一个不符合要求的密码
        ResetPasswordByQuestionDTO invalidDTO = new ResetPasswordByQuestionDTO();
        invalidDTO.setUsername("testuser");
        invalidDTO.setQuestion("What is your pet's name?");
        invalidDTO.setAnswer("Fluffy");
        invalidDTO.setNewPassword("weak"); // 弱密码

        mockMvc.perform(post("/api/v1/auth/reset-password/question")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("新密码必须包含至少一个大写字母、一个小写字母、一个数字和一个特殊字符，且长度不少于8个字符"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(authService, times(1)).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));
    }

    /**
     * 测试通过密保问题重置密码 - 缺少必填字段
     */
    @Test
    @DisplayName("通过密保问题重置密码 - 缺少必填字段")
    void resetPasswordByQuestion_MissingFields() throws Exception {
        // 构造缺少字段的请求
        ResetPasswordByQuestionDTO incompleteDTO = new ResetPasswordByQuestionDTO();
        incompleteDTO.setUsername("testuser");
        // 缺少 answer 和 newPassword

        // 这个测试主要验证请求能否正常到达 Controller
        // 实际的字段校验应该由服务层或验证注解处理
        mockMvc.perform(post("/api/v1/auth/reset-password/question")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(incompleteDTO)))
                .andDo(print());
    }

    // ==================== 重置密码（通过密钥）相关测试 ====================

    /**
     * 测试通过密钥重置密码 - 成功场景
     */
    @Test
    @DisplayName("通过密钥重置密码 - 成功")
    void resetPasswordByKey_Success() throws Exception {
        // Mock Service 不抛异常 = 成功
        willDoNothing().given(authService).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));

        mockMvc.perform(post("/api/v1/auth/reset-password/key")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByKeyDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("密码重置成功"))
                .andExpect(jsonPath("$.data").isEmpty());

        // 验证 Service 方法被正确调用
        verify(authService, times(1)).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));
    }

    /**
     * 测试通过密钥重置密码 - 用户不存在
     */
    @Test
    @DisplayName("通过密钥重置密码 - 用户不存在")
    void resetPasswordByKey_UserNotFound() throws Exception {
        // Mock Service 抛出用户不存在异常
        doThrow(new BusinessException(401, "用户不存在"))
                .when(authService).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));

        mockMvc.perform(post("/api/v1/auth/reset-password/key")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByKeyDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("用户不存在"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(authService, times(1)).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));
    }

    /**
     * 测试通过密钥重置密码 - 密钥错误
     */
    @Test
    @DisplayName("通过密钥重置密码 - 密钥错误")
    void resetPasswordByKey_WrongKey() throws Exception {
        // Mock Service 抛出密钥错误异常
        doThrow(new BusinessException(401, "密钥错误"))
                .when(authService).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));

        mockMvc.perform(post("/api/v1/auth/reset-password/key")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByKeyDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("密钥错误"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(authService, times(1)).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));
    }

    /**
     * 测试通过密钥重置密码 - 新密码格式不符合要求
     */
    @Test
    @DisplayName("通过密钥重置密码 - 新密码格式不符合要求")
    void resetPasswordByKey_InvalidPasswordFormat() throws Exception {
        // Mock Service 抛出密码格式错误异常
        doThrow(new BusinessException(401, "新密码必须包含至少一个大写字母、一个小写字母、一个数字和一个特殊字符，且长度不少于8个字符"))
                .when(authService).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));

        // 构造一个不符合要求的密码
        ResetPasswordByKeyDTO invalidDTO = new ResetPasswordByKeyDTO();
        invalidDTO.setUsername("testuser");
        invalidDTO.setRandomKey("A1b2C3d4E5f6G7h8");
        invalidDTO.setNewPassword("123456"); // 弱密码

        mockMvc.perform(post("/api/v1/auth/reset-password/key")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDTO)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.msg").value("新密码必须包含至少一个大写字母、一个小写字母、一个数字和一个特殊字符，且长度不少于8个字符"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(authService, times(1)).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));
    }

    /**
     * 测试通过密钥重置密码 - 缺少必填字段
     */
    @Test
    @DisplayName("通过密钥重置密码 - 缺少必填字段")
    void resetPasswordByKey_MissingFields() throws Exception {
        // 构造缺少字段的请求
        ResetPasswordByKeyDTO incompleteDTO = new ResetPasswordByKeyDTO();
        incompleteDTO.setUsername("testuser");
        // 缺少 randomKey 和 newPassword

        // 这个测试主要验证请求能否正常到达 Controller
        mockMvc.perform(post("/api/v1/auth/reset-password/key")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(incompleteDTO)))
                .andDo(print());
    }

    /**
     * 集成测试：通过密保问题重置密码后能够使用新密码登录
     */
    @Test
    @DisplayName("集成测试 - 密保问题重置密码后登录")
    void testResetPasswordByQuestion_ThenLogin() throws Exception {
        // 1. 重置密码
        willDoNothing().given(authService).resetPasswordByQuestion(any(ResetPasswordByQuestionDTO.class));
        mockMvc.perform(post("/api/v1/auth/reset-password/question")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByQuestionDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 2. 使用新密码登录
        LoginDTO newLoginDTO = new LoginDTO();
        newLoginDTO.setUsername("testuser");
        newLoginDTO.setPassword("NewSecurePass123!"); // 使用重置后的新密码
        newLoginDTO.setCaptchaKey("test-captcha-key");
        newLoginDTO.setCaptchaCode("1234");

        when(authService.login(any(LoginDTO.class), anyString(), anyString())).thenReturn(loginVO);
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLoginDTO))
                        .header("User-Agent", "Mozilla/5.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.accessToken").exists());
    }

    /**
     * 集成测试：通过密钥重置密码后能够使用新密码登录
     */
    @Test
    @DisplayName("集成测试 - 密钥重置密码后登录")
    void testResetPasswordByKey_ThenLogin() throws Exception {
        // 1. 重置密码
        willDoNothing().given(authService).resetPasswordByKey(any(ResetPasswordByKeyDTO.class));
        mockMvc.perform(post("/api/v1/auth/reset-password/key")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordByKeyDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 2. 使用新密码登录
        LoginDTO newLoginDTO = new LoginDTO();
        newLoginDTO.setUsername("testuser");
        newLoginDTO.setPassword("NewSecurePass456!"); // 使用重置后的新密码
        newLoginDTO.setCaptchaKey("test-captcha-key");
        newLoginDTO.setCaptchaCode("1234");

        when(authService.login(any(LoginDTO.class), anyString(), anyString())).thenReturn(loginVO);
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLoginDTO))
                        .header("User-Agent", "Mozilla/5.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.accessToken").exists());
    }
}


