package com.cat.wom.iam.infrastructure;

import com.cat.wom.iam.domain.UserAccount;
import com.cat.wom.iam.domain.UserAccountRepository;
import com.cat.wom.shared.auth.Role;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaUserAccountRepository implements UserAccountRepository {

    private final JpaUserAccountJpaRepository jpa;
    private final Clock clock;

    public JpaUserAccountRepository(JpaUserAccountJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        return jpa.findByUsername(username).map(JpaUserAccountRepository::toDomain);
    }

    @Override
    public Optional<UserAccount> findById(long id) {
        return jpa.findById(id).map(JpaUserAccountRepository::toDomain);
    }

    @Override
    public UserAccount save(UserAccount user) {
        UserAccountEntity entity = new UserAccountEntity(user.username(), user.displayName(), user.role().name(),
                user.passwordHash(), user.enabled(), LocalDateTime.now(clock));
        return toDomain(jpa.saveAndFlush(entity));
    }

    private static UserAccount toDomain(UserAccountEntity entity) {
        return new UserAccount(entity.getId(), entity.getUsername(), entity.getDisplayName(),
                Role.valueOf(entity.getRole()), entity.getPasswordHash(), entity.isEnabled());
    }
}
