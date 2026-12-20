package br.com.estante.repository;

import br.com.estante.entity.FeedItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FeedItemRepository extends JpaRepository<FeedItem, Long> {
    Page<FeedItem> findByUserId(Long userId, Pageable pageable);
    void deleteByActivityIdIn(List<Long> activityIds);
    void deleteByUserId(Long userId);
}