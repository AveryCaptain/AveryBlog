package net.avery.averyblog.service;
import jakarta.validation.Valid;
import net.avery.averyblog.dto.*;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.vo.*;
import org.springframework.web.multipart.MultipartFile;
public interface UserService {
    ProfileVO getProfile(Integer userId);
    UpdateProfileVO updateProfile(Integer userId, UpdateProfileDTO dto);
    AvatarVO updateAvatar(Integer userId, MultipartFile file);
    void passwordUpdate(CustomUserDetails user, PasswordDTO dto);
    void updateSecurityQuestion(CustomUserDetails user, SecurityQuestionDTO dto);
    SettingVO getSettingVO(Integer userId);
    void updateSettings(Integer userId, @Valid SettingDTO dto);
    FeedbackVO submitFeedback(Integer userId, @Valid FeedbackDTO dto);
    UserCommentsVO getUserComments(Integer userId, @Valid UserCommentsDTO dto);
    UserFavouritesVO getUserFavorites(Integer userId, @Valid UserFavoritesDTO dto);
    void destroyAccount(Integer userId);
}
