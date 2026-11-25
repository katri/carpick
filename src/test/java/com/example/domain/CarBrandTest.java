package com.example.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarBrandTest {

    @Test
    void displayLabelIndentsByDepth() {
        CarBrand brand = new CarBrand(1, null, "bmw", "BMW", 0);
        CarBrand series = new CarBrand(2, 1L, "bmw.3-series", "3 seeria", 1);
        CarBrand model = new CarBrand(3, 2L, "bmw.318", "318", 2);

        assertEquals("BMW", brand.displayLabel());
        assertEquals("\u00a03 seeria", series.displayLabel());
        assertEquals("\u00a0\u00a0318", model.displayLabel());
    }

    @Test
    void rootDetection() {
        assertTrue(new CarBrand(1, null, "audi", "Audi", 0).isRoot());
        assertFalse(new CarBrand(2, 1L, "audi.tt", "TT", 1).isRoot());
    }
}