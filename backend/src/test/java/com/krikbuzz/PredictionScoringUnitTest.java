package com.krikbuzz;

import com.krikbuzz.service.PredictionService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PredictionScoringUnitTest {

    @Test
    void bucketMappingMatchesContract() {
        assertEquals("0-5", PredictionService.toBucket(0));
        assertEquals("0-5", PredictionService.toBucket(5));
        assertEquals("6-10", PredictionService.toBucket(6));
        assertEquals("6-10", PredictionService.toBucket(10));
        assertEquals("11+", PredictionService.toBucket(11));
        assertEquals("11+", PredictionService.toBucket(24));
    }

    @Test
    void pointsAwardedExactAdjacentAndMiss() {
        assertEquals(10, PredictionService.calculatePoints("0-5", "0-5"));
        assertEquals(10, PredictionService.calculatePoints("6-10", "6-10"));
        assertEquals(10, PredictionService.calculatePoints("11+", "11+"));

        assertEquals(3, PredictionService.calculatePoints("0-5", "6-10"));
        assertEquals(3, PredictionService.calculatePoints("6-10", "0-5"));
        assertEquals(3, PredictionService.calculatePoints("6-10", "11+"));
        assertEquals(3, PredictionService.calculatePoints("11+", "6-10"));

        assertEquals(0, PredictionService.calculatePoints("0-5", "11+"));
        assertEquals(0, PredictionService.calculatePoints("11+", "0-5"));
    }
}
