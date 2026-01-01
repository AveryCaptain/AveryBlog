package net.avery.averyblog.security;
import lombok.Data;
import net.avery.averyblog.entity.Admin;
import net.avery.averyblog.entity.User;
import net.avery.averyblog.exception.BusinessException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.List;
@Data
public class CustomUserDetails implements UserDetails {
    private Integer userId;
    private String username;
    private String password;
    private boolean enabled;
    private List<GrantedAuthority> authorities;
    public CustomUserDetails(User user) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.password = user.getPassword();
        this.enabled = user.getStatus() == 1;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }
    public CustomUserDetails(Admin admin) {
        this.userId = admin.getId();
        this.username = admin.getUsername();
        this.password = admin.getPassword();
        this.enabled = true;
        String roleStr = admin.getRole();
        if(roleStr == null) {
            throw new BusinessException("错误：管理员角色为空");
        }
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_"+roleStr));
    }
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }
    @Override
    public String getPassword() {
        return password;
    }
    @Override
    public String getUsername() {
        return username;
    }
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
    @Override
    public boolean isEnabled() {
        return enabled;
    }
    public Integer getUserId() {
        return userId;
    }
}
