package com.wagyu.core.comparer;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class ComparerTest {

    @Test
    void shouldDetectEqualContent() {
        Comparer.DiffResult result = Comparer.diff("line1\nline2", "line1\nline2");
        assertThat(result.hasDifferences()).isFalse();
        assertThat(result.equalCount()).isEqualTo(2);
        assertThat(result.addedCount()).isEqualTo(0);
        assertThat(result.removedCount()).isEqualTo(0);
    }

    @Test
    void shouldDetectDifferences() {
        Comparer.DiffResult result = Comparer.diff("line1\nline2", "line1\nline3");
        assertThat(result.hasDifferences()).isTrue();
        assertThat(result.removedCount()).isEqualTo(1);
        assertThat(result.addedCount()).isEqualTo(1);
    }

    @Test
    void shouldDetectAddedLines() {
        Comparer.DiffResult result = Comparer.diff("line1", "line1\nline2");
        assertThat(result.addedCount()).isEqualTo(1);
    }

    @Test
    void shouldDetectRemovedLines() {
        Comparer.DiffResult result = Comparer.diff("line1\nline2", "line1");
        assertThat(result.removedCount()).isEqualTo(1);
    }

    @Test
    void shouldCalculateLevenshteinDistance() {
        assertThat(Comparer.levenshteinDistance("kitten", "sitting")).isEqualTo(3);
        assertThat(Comparer.levenshteinDistance("same", "same")).isEqualTo(0);
    }

    @Test
    void shouldCalculateSimilarity() {
        double sim = Comparer.similarity("hello", "helo");
        assertThat(sim).isGreaterThan(0.5);
        assertThat(Comparer.similarity("abc", "abc")).isEqualTo(1.0);
    }

    @Test
    void shouldGenerateUnifiedDiff() {
        Comparer.DiffResult result = Comparer.diff("a\nb", "a\nc");
        String diff = result.toUnifiedDiff();
        assertThat(diff).contains("--- left");
        assertThat(diff).contains("+++ right");
        assertThat(diff).contains("- b");
        assertThat(diff).contains("+ c");
    }
}
