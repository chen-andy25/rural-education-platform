package com.example.rural_education_platform.service.impl;

import com.example.rural_education_platform.config.RefreshTokenProperties;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.LoginDTO;
import com.example.rural_education_platform.dto.ProfileUpdateDTO;
import com.example.rural_education_platform.dto.RegisterDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.vo.LoginResponseVO;
import com.example.rural_education_platform.entity.AuthRefreshToken;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.exception.ErrorCode;
import com.example.rural_education_platform.mapper.AuthRefreshTokenMapper;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.AuthRefreshTokenService;
import com.example.rural_education_platform.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthRefreshTokenServiceImpl extends ServiceImpl<AuthRefreshTokenMapper, AuthRefreshToken>
        implements AuthRefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserMapper userMapper;
    private final TeacherMapper teacherMapper;
    private final StudentMapper studentMapper;
    private final ParentMapper parentMapper;
    private final AuthRefreshTokenMapper authRefreshTokenMapper;
    private final JwtUtil jwtUtil;
    private final PlatformTransactionManager transactionManager;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenProperties refreshTokenProperties;

    @Override
    @Transactional
    public Result login(LoginDTO loginDTO) {
        if (loginDTO == null || !StringUtils.hasText(loginDTO.getUsername()) || !StringUtils.hasText(loginDTO.getPassword())) {
            throw AppException.badRequest("Username and password are required");
        }

        User user = findUserByUsername(loginDTO.getUsername().trim());
        if (user == null || !passwordEncoder.matches(loginDTO.getPassword(), user.getPasswordHash())) {
            throw AppException.unauthorized("Username or password is incorrect", ErrorCode.AUTH_INVALID_CREDENTIALS);
        }

        if (!Boolean.TRUE.equals(user.getIsEnabled())) {
            throw AppException.unauthorized("Account disabled", ErrorCode.AUTH_ACCOUNT_DISABLED);
        }

        String familyId = generateFamilyId();
        String refreshToken = generateRefreshToken();
        saveRefreshToken(refreshToken, familyId, user.getId(), null);

        LoginResponseVO loginResponseVO = new LoginResponseVO();
        loginResponseVO.setUser(toUserDTO(user));
        loginResponseVO.setAccessToken(jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole()));
        loginResponseVO.setToken(refreshToken);
        return Result.ok(loginResponseVO);
    }

    @Override
    @Transactional
    public Result register(RegisterDTO registerDTO) {
        if (registerDTO == null
                || !StringUtils.hasText(registerDTO.getUsername())
                || !StringUtils.hasText(registerDTO.getPassword())
                || !StringUtils.hasText(registerDTO.getName())
                || !StringUtils.hasText(registerDTO.getRole())) {
            throw AppException.badRequest("Username, password, name and role are required");
        }

        List<String> allowedRoles = List.of("teacher", "student", "parent");
        String role = registerDTO.getRole().trim().toLowerCase();
        if (!allowedRoles.contains(role)) {
            throw AppException.badRequest("Invalid role");
        }

        if (findUserByUsername(registerDTO.getUsername().trim()) != null) {
            throw AppException.conflict("Username already exists");
        }

        User user = new User();
        user.setUsername(registerDTO.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(registerDTO.getPassword()));
        user.setRole(role);
        user.setName(registerDTO.getName().trim());
        user.setPhone(emptyToNull(registerDTO.getPhone()));
        user.setEmail(emptyToNull(registerDTO.getEmail()));
        user.setIsEnabled(true);
        user.setCreatedAt(new Date());
        user.setUpdatedAt(new Date());
        userMapper.insert(user);

        createRoleProfile(user.getId(), role);
        return Result.ok(toUserDTO(findUserById(user.getId())), "User registered");
    }

    @Override
    @Transactional
    public Result updateProfile(ProfileUpdateDTO profileUpdateDTO, UserContextDTO userContextDTO) {
        User currentUser = requireUser(userContextDTO);
        if (profileUpdateDTO.getName() != null) {
            currentUser.setName(profileUpdateDTO.getName());
        }
        if (profileUpdateDTO.getPhone() != null) {
            currentUser.setPhone(profileUpdateDTO.getPhone());
        }
        if (profileUpdateDTO.getEmail() != null) {
            currentUser.setEmail(profileUpdateDTO.getEmail());
        }
        if (profileUpdateDTO.getGender() != null) {
            currentUser.setGender(profileUpdateDTO.getGender());
        }
        if (profileUpdateDTO.getBirthDate() != null) {
            currentUser.setBirthDate(profileUpdateDTO.getBirthDate());
        }
        if (profileUpdateDTO.getQq() != null) {
            currentUser.setQq(profileUpdateDTO.getQq());
        }
        if (profileUpdateDTO.getWechat() != null) {
            currentUser.setWechat(profileUpdateDTO.getWechat());
        }
        if (profileUpdateDTO.getAddress() != null) {
            currentUser.setAddress(profileUpdateDTO.getAddress());
        }
        if (profileUpdateDTO.getAvatar() != null) {
            currentUser.setAvatar(profileUpdateDTO.getAvatar());
        }
        currentUser.setUpdatedAt(new Date());
        userMapper.updateById(currentUser);
        return Result.ok(toUserDTO(currentUser), "Profile updated");
    }

    @Override
    public Result getUserInfo(UserContextDTO userContextDTO) {
        return Result.ok(toUserDTO(requireUser(userContextDTO)));
    }

    @Override
    @Transactional
    public Result refreshToken(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            throw AppException.unauthorized("Missing refresh token", ErrorCode.AUTH_REFRESH_MISSING);
        }

        AuthRefreshToken storedToken = findRefreshTokenByHash(hashToken(refreshToken));
        if (storedToken == null) {
            throw AppException.unauthorized("Invalid refresh token", ErrorCode.AUTH_REFRESH_INVALID);
        }
        if (storedToken.getRevokedAt() != null || storedToken.getReplacedById() != null) {
            revokeTokenFamily(storedToken.getFamilyId());
            throw AppException.unauthorized("Refresh token reuse detected", ErrorCode.AUTH_REFRESH_REUSE_DETECTED);
        }
        if (storedToken.getExpiresAt() == null || storedToken.getExpiresAt().before(new Date())) {
            revokeTokenFamily(storedToken.getFamilyId());
            throw AppException.unauthorized("Refresh token expired", ErrorCode.AUTH_REFRESH_EXPIRED);
        }

        User user = findUserById(storedToken.getUserId());
        if (user == null || !Boolean.TRUE.equals(user.getIsEnabled())) {
            throw AppException.unauthorized("Account disabled", ErrorCode.AUTH_ACCOUNT_DISABLED);
        }

        Date revokedAt = new Date();
        markTokenRevoked(storedToken.getId(), revokedAt);
        storedToken.setRevokedAt(revokedAt);

        String newRefreshToken = generateRefreshToken();
        AuthRefreshToken replacement = saveRefreshToken(newRefreshToken, storedToken.getFamilyId(), user.getId(), storedToken.getId());
        linkReplacementToken(storedToken.getId(), replacement.getId());
        storedToken.setReplacedById(replacement.getId());

        LoginResponseVO loginResponseVO = new LoginResponseVO();
        loginResponseVO.setUser(toUserDTO(user));
        loginResponseVO.setAccessToken(jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole()));
        loginResponseVO.setToken(newRefreshToken);
        return Result.ok(loginResponseVO);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return;
        }

        AuthRefreshToken storedToken = findRefreshTokenByHash(hashToken(refreshToken));
        if (storedToken != null) {
            revokeTokenFamily(storedToken.getFamilyId());
        }
    }

    private void createRoleProfile(Integer userId, String role) {
        switch (role) {
            case "teacher" -> {
                Teacher teacher = new Teacher();
                teacher.setUserId(userId);
                teacher.setSubject("综合");
                teacher.setRating(5.0);
                teacher.setCreatedAt(new Date());
                teacher.setUpdatedAt(new Date());
                teacherMapper.insert(teacher);
            }
            case "student" -> {
                Student student = new Student();
                student.setUserId(userId);
                student.setPsychologicalStatus("良好");
                student.setCreatedAt(new Date());
                student.setUpdatedAt(new Date());
                studentMapper.insert(student);
            }
            case "parent" -> {
                Parent parent = new Parent();
                parent.setUserId(userId);
                parent.setRelationship("家长");
                parent.setCreatedAt(new Date());
                parent.setUpdatedAt(new Date());
                parentMapper.insert(parent);
            }
            default -> {
            }
        }
    }

    private AuthRefreshToken saveRefreshToken(String refreshToken, String familyId, Integer userId, Long parentTokenId) {
        AuthRefreshToken authRefreshToken = new AuthRefreshToken();
        authRefreshToken.setUserId(userId);
        authRefreshToken.setTokenHash(hashToken(refreshToken));
        authRefreshToken.setFamilyId(familyId);
        authRefreshToken.setParentTokenId(parentTokenId);
        authRefreshToken.setExpiresAt(toDate(LocalDateTime.now().plusDays(refreshTokenProperties.getExpiresDays())));
        authRefreshToken.setCreatedAt(new Date());
        authRefreshTokenMapper.insert(authRefreshToken);
        return authRefreshToken;
    }

    private void revokeTokenFamily(String familyId) {
        if (!StringUtils.hasText(familyId)) {
            return;
        }
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transactionTemplate.executeWithoutResult(status -> authRefreshTokenMapper.update(
                null,
                new LambdaUpdateWrapper<AuthRefreshToken>()
                        .eq(AuthRefreshToken::getFamilyId, familyId)
                        .isNull(AuthRefreshToken::getRevokedAt)
                        .set(AuthRefreshToken::getRevokedAt, new Date())));
    }

    private AuthRefreshToken findRefreshTokenByHash(String tokenHash) {
        LambdaQueryWrapper<AuthRefreshToken> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AuthRefreshToken::getTokenHash, tokenHash).last("limit 1");
        return authRefreshTokenMapper.selectOne(queryWrapper);
    }

    private void markTokenRevoked(Long tokenId, Date revokedAt) {
        authRefreshTokenMapper.update(
                null,
                new LambdaUpdateWrapper<AuthRefreshToken>()
                        .eq(AuthRefreshToken::getId, tokenId)
                        .set(AuthRefreshToken::getRevokedAt, revokedAt));
    }

    private void linkReplacementToken(Long tokenId, Long replacementId) {
        authRefreshTokenMapper.update(
                null,
                new LambdaUpdateWrapper<AuthRefreshToken>()
                        .eq(AuthRefreshToken::getId, tokenId)
                        .set(AuthRefreshToken::getReplacedById, replacementId));
    }

    private User findUserByUsername(String username) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username).last("limit 1");
        return userMapper.selectOne(queryWrapper);
    }

    private User findUserById(Integer userId) {
        return userMapper.selectById(userId);
    }

    private User requireUser(UserContextDTO userContextDTO) {
        if (userContextDTO == null || userContextDTO.getUserId() == null) {
            throw AppException.unauthorized("Authentication required", ErrorCode.AUTH_REQUIRED);
        }
        User user = findUserById(userContextDTO.getUserId());
        if (user == null) {
            throw AppException.notFound("User not found");
        }
        return user;
    }

    private UserDTO toUserDTO(User user) {
        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        return userDTO;
    }

    private String generateRefreshToken() {
        byte[] randomBytes = new byte[48];
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private String generateFamilyId() {
        byte[] randomBytes = new byte[16];
        SECURE_RANDOM.nextBytes(randomBytes);
        StringBuilder builder = new StringBuilder(36);
        for (int index = 0; index < randomBytes.length; index++) {
            if (index == 4 || index == 6 || index == 8 || index == 10) {
                builder.append('-');
            }
            builder.append(Character.forDigit((randomBytes[index] >> 4) & 0xF, 16));
            builder.append(Character.forDigit(randomBytes[index] & 0xF, 16));
        }
        return builder.toString();
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw AppException.internal("SHA-256 not available", ex);
        }
    }

    private Date toDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    private String emptyToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
