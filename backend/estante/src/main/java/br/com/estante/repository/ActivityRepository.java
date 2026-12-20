package br.com.estante.repository;

import br.com.estante.entity.Activity;
import br.com.estante.entity.enums.ActivityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityRepository extends JpaRepository<Activity, Long> {
    List<Activity> findAllByTypeAndTargetId(ActivityType type, Long targetId);
    List<Activity> findAllByActorId(Long actorId);
}