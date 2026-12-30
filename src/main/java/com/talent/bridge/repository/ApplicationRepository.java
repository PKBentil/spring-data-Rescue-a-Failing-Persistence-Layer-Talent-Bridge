package com.talent.bridge.repository;
import com.talent.bridge.model.Application;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    boolean existsByJobRef(String jobRef);
}
