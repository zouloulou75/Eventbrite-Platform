package com.eventbrite.repository;

import com.eventbrite.entity.Role;
import com.eventbrite.entity.Role.RoleName;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(RoleName name);
}
