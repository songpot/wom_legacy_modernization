package com.cat.wom.application.port;

import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.util.List;
import java.util.Optional;

public interface ProfileRepository {

    PageResult<Profile> search(String profileName, PageRequest page);

    Optional<Profile> findById(long profileId);

    List<Profile> findAll();

    boolean existsByName(String profileName);

    Profile save(Profile profile);

    void replacePermissions(long profileId, List<com.cat.wom.domain.security.MenuPermission> permissions);
}
