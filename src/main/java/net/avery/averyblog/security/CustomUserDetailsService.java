package net.avery.averyblog.security;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import net.avery.averyblog.entity.Admin;
import net.avery.averyblog.entity.User;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.mapper.AdminMapper;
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
    private final AdminMapper adminMapper;
    private final RedisService redisService;
    @Autowired
    public CustomUserDetailsService(UserMapper userMapper, AdminMapper adminMapper, RedisService redisService) {
        this.userMapper = userMapper;
        this.adminMapper = adminMapper;
        this.redisService = redisService;
    }
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user != null) {
            if (user.getStatus() == 0) {
                throw new BusinessException("用户已被禁用，请联系管理员");
            }
            return new CustomUserDetails(user);
        }
        Admin admin = adminMapper.selectOne(new LambdaQueryWrapper<Admin>().eq(Admin::getUsername, username));
        if (admin != null) {
            return new CustomUserDetails(admin);
        }
        throw new UsernameNotFoundException("用户不存在：" + username);
    }
    public UserDetails loadUserById(Integer userId) {
        if (userId == null) {
            throw new UsernameNotFoundException("userId 为空");
        }
        User user = userMapper.selectById(userId);
        if (user != null) {
            if (user.getStatus() == 0) {
                throw new BusinessException("用户已被禁用，请联系管理员");
            }
            return new CustomUserDetails(user);
        }
        Admin admin = adminMapper.selectById(userId);
        if (admin != null) {
            return new CustomUserDetails(admin);
        }
        throw new UsernameNotFoundException("用户不存�?id=" + userId);
    }
}

