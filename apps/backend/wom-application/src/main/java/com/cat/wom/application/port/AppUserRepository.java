package com.cat.wom.application.port;

import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.util.Optional;

public interface AppUserRepository {

    PageResult<AppUser> search(String userName, Long profileId, PageRequest page);

    Optional<AppUser> findById(long userId);

    Optional<AppUser> findByLogin(String loginName);

    boolean existsByLogin(String loginName);

    boolean existsByOperatorId(Long operatorId);

    AppUser save(AppUser user);

    /** Stores only a BCrypt hash; the hash itself is never returned by the API. */
    void updatePasswordHash(long userId, String bcryptHash);
}
