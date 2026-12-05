package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.AppUserRepository;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.UserStatus;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import com.cat.wom.infrastructure.persistence.entity.AppUserEntity;
import com.cat.wom.infrastructure.persistence.repo.AppUserJpaRepository;
import com.cat.wom.infrastructure.persistence.repo.ProfileJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class UserAdapter implements AppUserRepository {

    private final AppUserJpaRepository users;
    private final ProfileJpaRepository profiles;

    public UserAdapter(AppUserJpaRepository users, ProfileJpaRepository profiles) {
        this.users = users;
        this.profiles = profiles;
    }

    @Override
    public PageResult<AppUser> search(String userName, Long profileId, PageRequest page) {
        Pageable pageable = Pageable.ofSize(page.size()).withPage(page.page());
        Page<AppUserEntity> result = users.search(userName == null ? "" : userName,
                profileId == null ? -1L : profileId, pageable);
        return new PageResult<>(result.getContent().stream().map(this::toDomain).toList(),
                result.getTotalElements(), page.page(), page.size());
    }

    @Override
    public Optional<AppUser> findById(long userId) {
        return users.findById(userId).map(this::toDomain);
    }

    @Override
    public Optional<AppUser> findByLogin(String loginName) {
        return users.findByLoginName(loginName).map(this::toDomain);
    }

    @Override
    public boolean existsByLogin(String loginName) {
        return users.existsByLoginNameIgnoreCase(loginName);
    }

    @Override
    public boolean existsByOperatorId(Long operatorId) {
        return users.existsByOperatorId(operatorId);
    }

    @Override
    @Transactional
    public AppUser save(AppUser user) {
        AppUserEntity entity = user.userId() == 0
                ? AppUserEntity.of(user.operatorId(), user.userName(), user.loginName(), user.profileId(),
                        user.phoneWork(), user.phoneMobile(), user.email(), user.status().name(),
                        user.lastModified())
                : users.findById(user.userId())
                        .orElseThrow(() -> new IllegalStateException("user disappeared: " + user.userId()));
        if (user.userId() != 0) {
            entity.apply(user.userName(), user.loginName(), user.profileId(), user.phoneWork(), user.phoneMobile(),
                    user.email(), user.status().name(), user.lastModified());
        }
        return toDomain(users.save(entity));
    }

    @Override
    @Transactional
    public void updatePasswordHash(long userId, String bcryptHash) {
        AppUserEntity entity = users.findById(userId)
                .orElseThrow(() -> new IllegalStateException("user disappeared: " + userId));
        entity.changePasswordHash(bcryptHash);
        users.save(entity);
    }

    private AppUser toDomain(AppUserEntity entity) {
        String profileName = entity.getProfileId() == null
                ? null
                : profiles.findById(entity.getProfileId()).map(p -> p.getProfileName()).orElse(null);
        return new AppUser(entity.getUserId(), entity.getOperatorId(), entity.getUserName(), entity.getLoginName(),
                entity.getProfileId(), profileName, entity.getPhoneWork(), entity.getPhoneMobile(), entity.getEmail(),
                UserStatus.valueOf(entity.getStatus()), entity.getLastModified(), entity.getVersion());
    }
}
