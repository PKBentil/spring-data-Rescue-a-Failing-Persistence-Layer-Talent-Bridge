package com.talent.bridge.repository;
import com.talent.bridge.dto.CandidateView;
import com.talent.bridge.dto.DashboardRow;
import com.talent.bridge.model.Candidate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    // Counts applications only for the candidates on the page. The fixed order keeps pages from overlapping.
    @Query(value = """
            select new com.talent.bridge.dto.CandidateView(c.id, c.name, size(c.applications))
            from Candidate c
            order by c.id""",
            countQuery = "select count(c) from Candidate c")
    Page<CandidateView> findPage(Pageable pageable);

    // Spring Data sends the text as a parameter and escapes % and _, so it is only ever treated as text.
    List<Candidate> findByNameContainingOrderById(String text);
}
