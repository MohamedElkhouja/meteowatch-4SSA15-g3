package com.example.alertesvigilanceservice.repository;

import com.example.alertesvigilanceservice.entity.Alerte;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlerteRepository extends JpaRepository<Alerte, Long> {
}
