package com.cat.wom.iam.domain;

import java.util.Optional;

public interface UserAccountRepository {

    Optional<UserAccount> findByUsername(String username);

    Optional<UserAccount> findById(long id);

    UserAccount save(UserAccount user);
}
