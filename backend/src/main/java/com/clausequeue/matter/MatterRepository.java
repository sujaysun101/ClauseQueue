package com.clausequeue.matter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatterRepository extends JpaRepository<Matter, Long> {

    List<Matter> findByStateOrderByCreatedAtAsc(MatterState state);
}
