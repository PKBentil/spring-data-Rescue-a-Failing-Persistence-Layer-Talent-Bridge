package com.talent.bridge.repository;
import com.talent.bridge.dto.DashboardRow;
import com.talent.bridge.model.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {

    // The left join keeps candidates who have no applications yet; they count as 0.
    @Query("""
            select new com.talent.bridge.dto.DashboardRow(c.name, count(a), coalesce(sum(a.score), 0.0))
            from Candidate c left join c.applications a
            group by c.id, c.name
            order by c.id""")
    List<DashboardRow> findDashboardRows();
}
