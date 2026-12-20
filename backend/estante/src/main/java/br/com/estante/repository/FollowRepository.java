package br.com.estante.repository;

import br.com.estante.entity.Follow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FollowRepository extends JpaRepository<Follow, Long> {
    Page<Follow> findByFollowerId(Long followerId, Pageable pageable);

    List<Follow> findAllByFollowingId(Long followingId);

    Page<Follow> findByFollowingId(Long followingId, Pageable pageable);

    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);

    Optional<Follow> findByFollowerIdAndFollowingId(Long followerId, Long followingId);

    void deleteByFollowerIdOrFollowingId(Long followerId, Long followingId);
}
