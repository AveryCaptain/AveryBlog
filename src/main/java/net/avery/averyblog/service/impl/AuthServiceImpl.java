package net.avery.averyblog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import net.avery.averyblog.dto.LoginDTO;
import net.avery.averyblog.dto.RegisterDTO;
import net.avery.averyblog.dto.ResetPasswordByKeyDTO;
import net.avery.averyblog.dto.ResetPasswordByQuestionDTO;
import net.avery.averyblog.entity.Captcha;
import net.avery.averyblog.entity.LoginLog;
import net.avery.averyblog.entity.User;
import net.avery.averyblog.entity.UserSetting;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.mapper.CaptchaMapper;
import net.avery.averyblog.mapper.LoginLogMapper;
import net.avery.averyblog.mapper.UserMapper;
import net.avery.averyblog.mapper.UserSettingMapper;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.service.AuthService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.util.CaptchaUtil;
import net.avery.averyblog.util.JwtUtil;
import net.avery.averyblog.vo.CaptchaVO;
import net.avery.averyblog.vo.LoginVO;
import net.avery.averyblog.vo.RegisterVO;
import net.avery.averyblog.vo.TokenVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String ACCESS_TOKEN_BLACKLIST = "auth:token:blacklist:";
    private static final String REFRESH_TOKEN_BLACKLIST = "auth:refresh:blacklist:";

    @Autowired
    CaptchaMapper captchaMapper;
    @Autowired
    CaptchaUtil captchaUtil;
    @Autowired
    private RedisService redisService;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private UserSettingMapper userSettingMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private LoginLogMapper loginLogMapper;

    //获取验证码
    @Override
    public CaptchaVO getCaptcha() {
        CaptchaVO captchaVO = null;
        captchaVO = captchaUtil.getCaptcha();
        Assert.notNull(captchaVO, "验证码生成失败：CaptchaVO为null");
        String captchaKey = captchaVO.getCaptchaKey();
        Assert.hasText(captchaKey, "验证码Key为空");
        String redisKey = "captchaKey_" + captchaKey;
        String captchaHashed = redisService.get(redisKey);
        Assert.hasText(captchaHashed, "验证码无效：Redis中未查询到对应Code（可能已过期）");
        Captcha captcha = new Captcha();
        captcha.setCaptchaKey(captchaKey);
        captcha.setCaptchaCode(captchaHashed); // 保留加密形式
        captcha.setExpireTime(LocalDateTime.now().plusMinutes(5));
        captcha.setUsed(0); // 0-未使用，1-已使用
        return captchaVO;
    }

    //登录
    @Override
    public LoginVO login(LoginDTO dto, String ip, String userAgent) {
        LoginLog loginLog = new LoginLog();
        // 验证码验证（从 Redis 取加密值，使用 CaptchaUtil.matches）
        boolean pass = captchaUtil.matchCaptcha(dto.getCaptchaKey(), dto.getCaptchaCode());
        if (!pass) {
            throw new BusinessException("验证码错误");
        }
        // 用户与密码校验
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null || user.getStatus() == 0) {
            throw new BusinessException("账号不存在或已禁用");
        }
        loginLog.setUser_id(user.getId());
        loginLog.setUsername(user.getUsername());
        loginLog.setLogin_ip(ip);
        loginLog.setLogin_time(LocalDateTime.now());
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            loginLog.setLogin_success(0);
            loginLog.setError_msg("用户名或密码错误");
            loginLog.setUser_agent(userAgent);
            loginLogMapper.insert(loginLog);
            throw new BusinessException("用户名或密码错误");
        }
        // 生成双 token（包含 username claim）
        CustomUserDetails cud = new CustomUserDetails(user);
        String access = jwtUtil.generateAccessToken(cud);
        String refresh = jwtUtil.generateRefreshToken(cud);
        // 保存 refresh token（以 userId 为 key）
        redisService.setRefreshToken(String.valueOf(user.getId()), refresh, jwtUtil.getRefreshTokenExpire());
        user.setLastLoginTime(LocalDateTime.now());
        user.setLastLoginIp(ip);
        user.setLoginCount(user.getLoginCount() + 1);
        userMapper.updateById(user);
        // 返回登录信息
        LoginVO loginVO = new LoginVO();
        loginVO.setAccessToken(access);
        loginVO.setRefreshToken(refresh);
        loginVO.setTokenType("JWT");
        loginVO.setAccessTokenExpire(jwtUtil.getAccessTokenExpire());
        loginVO.setRefreshTokenExpire(jwtUtil.getRefreshTokenExpire());
        loginVO.setUserId(user.getId());
        loginVO.setUsername(user.getUsername());
        loginVO.setNickname(user.getNickname());
        loginVO.setAvatar(user.getAvatar());
        loginLog.setLogin_success(1);
        loginLog.setUser_agent(userAgent);
        loginLog.setError_msg("");
        loginLogMapper.insert(loginLog);
        return loginVO;
    }

    //刷新token
    @Override
    public TokenVO refresh(String refreshToken) {
        // 校验有效性
        if (jwtUtil.isExpired(refreshToken)) {
            throw new BusinessException("refresh token 已过期");
        }
        Integer userId = jwtUtil.getUserId(refreshToken);
        if (userId == null) {
            throw new BusinessException(400,"非法 token");
        }
        String cached = redisService.getRefreshToken(String.valueOf(userId));
        if (!refreshToken.equals(cached)) {
            throw new BusinessException("refresh token 不匹配");
        }
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == 0) {
            throw new BusinessException("用户无效");
        }
        CustomUserDetails cud = new CustomUserDetails(user);
        String newAccess = jwtUtil.generateAccessToken(cud);
        String newRefresh = jwtUtil.generateRefreshToken(cud);
        redisService.setRefreshToken(String.valueOf(userId), newRefresh, jwtUtil.getRefreshTokenExpire());
        return new TokenVO(newAccess, newRefresh, jwtUtil.getAccessTokenExpire(), jwtUtil.getRefreshTokenExpire());
    }

    //注册
    @Override
    public RegisterVO register(RegisterDTO dto) {
        User user = new User();
        String Username = dto.getUsername();
        String Password = dto.getPassword();
        String passwordREGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[\\p{Punct}])[A-Za-z\\d\\p{Punct}]{8,}$";
        Pattern passwordPATTERN = Pattern.compile(passwordREGEX);
        String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new SecureRandom();
        RegisterVO registerVO = new RegisterVO();
        UserSetting userSetting = new UserSetting();
        // 基本校验
        if(Username.isEmpty() ){
            throw new BusinessException("用户名不能为空");
        }
        if(Username.length() < 6 || Username.length() > 20){
            throw new BusinessException("用户名长度应在6到20个字符之间");
        }
        if(Password.isEmpty()){
            throw new BusinessException("密码不能为空");
        }
        if(Password.length() < 8){
            throw new BusinessException("密码长度不能少于8个字符");
        }
        if(!passwordPATTERN.matcher(Password).matches()){
            throw new BusinessException("密码必须包含至少一个大写字母、一个小写字母、一个数字和一个特殊字符");
        }
        // 唯一性校验
        User existingUser = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, Username));
        if (existingUser != null) {
            throw new BusinessException("用户名已存在");
        }
        // 生成密钥
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        String randomKey = sb.toString();
        //User
        user.setUsername(Username);
        user.setPassword(passwordEncoder.encode(Password));
        user.setNickname(Username);
        user.setAvatar("");//暂时为空
        user.setAvatarStatus(0);//0-未修改 1-待审核 2-已修改 3-审核未通过
        user.setNicknameStatus(0);//0-未修改 1-待审核 2-已修改 3-审核未通过
        user.setRandomKey(passwordEncoder.encode(randomKey));
        user.setQuestion(dto.getQuestion());
        user.setAnswer(passwordEncoder.encode(dto.getAnswer()));
        user.setStatus(1);//默认启用状态
        user.setLoginCount(0);
        user.setLastLoginIp("");
        user.setLastLoginTime(null);
        user.setCreateAt(LocalDateTime.now());
        user.setUpdateAt(LocalDateTime.now());
        user.setDeleteAt(null);
        user.setDeleted(0);
        userMapper.insert(user);
        registerVO.setUserId(user.getId());
        registerVO.setUserName(Username);
        registerVO.setRandomKey(randomKey);
        //UserSetting
        userSetting.setUser_id(user.getId());
        userSetting.setTheme("light");
        userSetting.setLanguage("zh-CN");
        userSetting.setReceive_comment_notifications(1);//是否接收评论通知，默认接收
        userSetting.setAvatar_change_reason("");
        userSetting.setNickname_change_reason("");
        userSetting.setUpdate_at(LocalDateTime.now());
        userSettingMapper.insert(userSetting);
        return registerVO;
    }

    //退出登录
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logout(String accessToken, String refreshToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new BusinessException(401, "无效的登录状态");
        }
        String userId = String.valueOf(jwtUtil.getUserId(accessToken));
        Long expSeconds = jwtUtil.getAccessTokenExpire();
        if (userId == null || expSeconds == null) {
            throw new BusinessException(401, "Token 已损坏");
        }
        long remainSeconds = expSeconds - System.currentTimeMillis() / 1000;
        if (remainSeconds > 0) {
            redisTemplate.opsForValue()
                    .set(ACCESS_TOKEN_BLACKLIST + accessToken, "1", remainSeconds, TimeUnit.SECONDS);
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            Long refreshExp = jwtUtil.getRefreshTokenExpire();
            if (refreshExp != null) {
                long remain = refreshExp - System.currentTimeMillis() / 1000;
                if (remain > 0) {
                    redisTemplate.opsForValue()
                            .set(REFRESH_TOKEN_BLACKLIST + refreshToken, "1", remain, TimeUnit.SECONDS);
                }
            }
        }
        SecurityContextHolder.clearContext();
    }

    @Override
    public void resetPasswordByQuestion(ResetPasswordByQuestionDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BusinessException(401,"用户不存在");
        }
        if (!passwordEncoder.matches(dto.getAnswer(), user.getAnswer())) {
            throw new BusinessException(401,"密保答案错误");
        }
        String passwordREGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[\\p{Punct}])[A-Za-z\\d\\p{Punct}]{8,}$";
        if(!Pattern.compile(passwordREGEX).matcher(dto.getNewPassword()).matches()){
            throw new BusinessException(401,"新密码必须包含至少一个大写字母、一个小写字母、一个数字和一个特殊字符，且长度不少于8个字符");
        }

        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        user.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(user);

        redisService.delete("auth:refresh:" + user.getId().toString());
    }

    @Override
    public void resetPasswordByKey(ResetPasswordByKeyDTO dto){
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BusinessException(401,"用户不存在");
        }
        if (!passwordEncoder.matches(dto.getRandomKey(), user.getRandomKey())) {
            throw new BusinessException(401,"密钥错误");
        }
        String passwordREGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[\\p{Punct}])[A-Za-z\\d\\p{Punct}]{8,}$";
        if(!Pattern.compile(passwordREGEX).matcher(dto.getNewPassword()).matches()){
            throw new BusinessException(401,"新密码必须包含至少一个大写字母、一个小写字母、一个数字和一个特殊字符，且长度不少于8个字符");
        }

        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        user.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(user);

        redisService.delete("auth:refresh:" + user.getId().toString());
    }
}
