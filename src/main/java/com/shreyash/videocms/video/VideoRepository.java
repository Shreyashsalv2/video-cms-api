package com.shreyash.videocms.video;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VideoRepository extends JpaRepository<Video, Long> {

    /** Search by status, optional category and optional text in the title (case-insensitive). */
    @Query("""
            select v from Video v
            where (:status is null or v.status = :status)
              and (:categoryId is null or v.category.id = :categoryId)
              and (:q is null or lower(v.title) like lower(concat('%', :q, '%')))
            """)
    Page<Video> search(@Param("status") VideoStatus status,
                       @Param("categoryId") Long categoryId,
                       @Param("q") String q,
                       Pageable pageable);

    Optional<Video> findByIdAndStatus(Long id, VideoStatus status);
}
