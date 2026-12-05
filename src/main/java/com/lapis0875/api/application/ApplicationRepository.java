package com.lapis0875.api.application;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

	Optional<Application> findByIdAndOwnerEmail(Long id, String ownerEmail);

	List<Application> findAllByOwnerEmail(String ownerEmail);
}
