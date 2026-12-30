package com.talent.bridge.service;
import com.talent.bridge.model.Candidate;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SearchService {

    @PersistenceContext
    private EntityManager em;

    // Find candidates whose name contains the given text.
    @SuppressWarnings("unchecked")
    public List<Candidate> searchByName(String q) {
        String sql = "SELECT * FROM candidate WHERE name LIKE '%" + q + "%'";
        return em.createNativeQuery(sql, Candidate.class).getResultList();
    }
}
