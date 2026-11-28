package com.example.service;

import com.example.domain.CarBrand;
import com.example.repo.CarBrandRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CarBrandServiceHierarchyTest {

    private static final Locale ET = Locale.forLanguageTag("et");

    @Test
    void nestedHierarchySetsDepthInFlatList() {
        CarBrandService service = serviceWith(
                new CarBrand(1, null, "bmw", "BMW", 0),
                new CarBrand(2, 1L, "bmw.3", "3 seeria", 0),
                new CarBrand(3, 2L, "bmw.315", "315", 0)
        );

        List<CarBrand> ordered = service.listNestedBrands(ET);

        assertEquals(List.of(0, 1, 2), ordered.stream().map(CarBrand::depth).toList());
        assertEquals(List.of("BMW", "3 seeria", "315"), ordered.stream().map(CarBrand::name).toList());
    }

    @Test
    void sortsRootsByNameThenCode() {
        CarBrandService service = serviceWith(
                new CarBrand(1, null, "z-z", "Z", 0),
                new CarBrand(2, null, "z-a", "Z", 0),
                new CarBrand(3, null, "a", "A", 0)
        );

        List<Long> rootIds = service.listNestedBrands(ET).stream()
                .filter(CarBrand::isRoot)
                .map(CarBrand::id)
                .toList();

        assertEquals(List.of(3L, 2L, 1L), rootIds);
    }

    @Test
    void sortsSiblingsByNameThenCode() {
        CarBrandService service = serviceWith(
                new CarBrand(1, null, "root", "Root", 0),
                new CarBrand(2, 1L, "child-z", "Müü", 0),
                new CarBrand(3, 1L, "child-a", "Müü", 0)
        );

        List<CarBrand> children = service.listNestedBrands(ET).stream()
                .filter(brand -> !brand.isRoot())
                .toList();

        assertEquals(List.of("child-a", "child-z"), children.stream().map(CarBrand::code).toList());
    }

    @Test
    void rejectsOrphanMissingParent() {
        CarBrandService service = serviceWith(
                new CarBrand(1, null, "root", "Root", 0),
                new CarBrand(2, 99L, "lost", "Lost", 0)
        );

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> service.listNestedBrands(ET)
        );
        assertEquals("Orphan car brand id=2 (missing parent 99)", error.getMessage());
    }

    @Test
    void rejectsDisconnectedCycleAsIncompleteHierarchy() {
        CarBrandService service = serviceWith(
                new CarBrand(1, 2L, "a", "A", 0),
                new CarBrand(2, 1L, "b", "B", 0)
        );

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> service.listNestedBrands(ET)
        );
        assertEquals("Car brand hierarchy incomplete: included 0 of 2 brands (possible cycle)", error.getMessage());
    }

    @Test
    void rejectsDuplicateBrandIdInInput() {
        CarBrandService service = serviceWith(
                new CarBrand(10, null, "a", "A", 0),
                new CarBrand(20, 10L, "b", "B", 0),
                new CarBrand(20, 30L, "b-dup", "B", 0)
        );

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> service.listNestedBrands(ET)
        );
        assertEquals("Duplicate car brand ID: 20", error.getMessage());
    }

    private static CarBrandService serviceWith(CarBrand... brands) {
        return new CarBrandService(new StubCarBrandRepository(List.of(brands)));
    }

    private static final class StubCarBrandRepository extends CarBrandRepository {

        private final List<CarBrand> brands;

        StubCarBrandRepository(List<CarBrand> brands) {
            super(null, "en");
            this.brands = brands;
        }

        @Override
        public List<CarBrand> findAllForLocale(String catalogLocale) {
            return brands;
        }
    }
}