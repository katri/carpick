package com.example.service;

import com.example.domain.CarBrand;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest
class CarBrandServiceTest {

    @Inject
    CarBrandService carBrandService;

    @Test
    void listsAllSeededBrands() {
        assertEquals(36, carBrandService.knownIds().size());
    }

    @Test
    void loadsEnglishCatalogLabels() {
        List<String> roots = carBrandService.listNestedBrands(Locale.forLanguageTag("en")).stream()
                .filter(CarBrand::isRoot)
                .map(CarBrand::name)
                .toList();
        assertEquals(List.of("Audi", "BMW", "Citroën", "Mercedes-Benz", "Other"), roots);
    }

    @Test
    void ordersRootsAlphabetically() {
        List<String> roots = carBrandService.listNestedBrands(Locale.forLanguageTag("et")).stream()
                .filter(CarBrand::isRoot)
                .map(CarBrand::name)
                .collect(Collectors.toList());
        assertEquals(List.of("Audi", "BMW", "Citroën", "Mercedes-Benz", "Muu"), roots);
    }

    @Test
    void childrenAppearDirectlyUnderParent() {
        List<CarBrand> ordered = carBrandService.listNestedBrands(Locale.forLanguageTag("et"));
        int bmwIndex = indexOfName(ordered, "BMW");
        int threeSeriesIndex = indexOfName(ordered, "3 seeria");
        int model315Index = indexOfName(ordered, "315");
        assertTrue(bmwIndex >= 0);
        assertTrue(bmwIndex < threeSeriesIndex);
        assertTrue(threeSeriesIndex < model315Index);
    }

    private static int indexOfName(List<CarBrand> list, String name) {
        for (int i = 0; i < list.size(); i++) {
            if (name.equals(list.get(i).name())) {
                return i;
            }
        }
        return -1;
    }
}