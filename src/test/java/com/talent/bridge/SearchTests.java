package com.talent.bridge;
import com.talent.bridge.model.Candidate;
import com.talent.bridge.repository.CandidateRepository;
import com.talent.bridge.service.SearchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SearchTests {

    @Autowired SearchService search;
    @Autowired CandidateRepository candidates;

    @Test
    void findsCandidatesByPartOfTheirName() {
        assertThat(search.searchByName("Akosua")).hasSize(20)
                .extracting(Candidate::getName).allMatch(name -> name.contains("Akosua"));
    }

    // The first is the attack from DIAGNOSIS.md, which used to return every candidate.
    // % and _ are LIKE wildcards, which also used to match everyone.
    @ParameterizedTest
    @ValueSource(strings = {"zzz' OR '1'='1' -- ", "%", "_"})
    void searchTextIsNeverTreatedAsSql(String text) {
        assertThat(search.searchByName(text)).isEmpty();
    }

    @Test
    void namesContainingAnApostropheCanBeFound() {
        candidates.save(new Candidate("Search O'Brien", "obrien@example.com", ""));

        assertThat(search.searchByName("O'Brien")).extracting(Candidate::getName).containsExactly("Search O'Brien");
    }
}
