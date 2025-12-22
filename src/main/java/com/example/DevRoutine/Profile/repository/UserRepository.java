package com.example.DevRoutine.Profile.repository;


import com.example.DevRoutine.Profile.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByKakaoid(Long kakaoid);

}
