package net.avery.averyblog.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import net.avery.averyblog.entity.User;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.mapper.UserMapper;
import net.avery.averyblog.service.RedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserMapper userMapper;
    private final RedisService redisService;

    @Autowired
    public CustomUserDetailsService(UserMapper userMapper, RedisService redisService) {
        this.userMapper = userMapper;
        this.redisService = redisService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 登录时使用 username 查询
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }
        if (user.getStatus() == 0) {
            throw new BusinessException("用户已被禁用，请联系管理员");
        }
        return new CustomUserDetails(user);
    }
}
