package com.example.service;

import com.example.domain.CarBrand;
import com.example.repo.CarBrandRepository;
import jakarta.inject.Singleton;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Singleton
public class CarBrandService {

    private final CarBrandRepository carBrandRepository;

    public CarBrandService(CarBrandRepository carBrandRepository) {
        this.carBrandRepository = carBrandRepository;
    }

    public List<CarBrand> listNestedBrands(Locale displayLocale) {
        String catalogLocale = catalogLocaleTag(displayLocale);
        List<CarBrand> all = carBrandRepository.findAllForLocale(catalogLocale);
        Set<Long> knownIds = new HashSet<>();
        for (CarBrand node : all) {
            if (!knownIds.add(node.id())) {
                throw new IllegalStateException("Duplicate car brand ID: " + node.id());
            }
        }

        for (CarBrand node : all) {
            if (!node.isRoot() && !knownIds.contains(node.parentId())) {
                throw new IllegalStateException(
                        "Orphan car brand id=" + node.id() + " (missing parent " + node.parentId() + ")"
                );
            }
        }

        Map<Long, List<CarBrand>> childrenByParent = new HashMap<>();
        List<CarBrand> roots = new ArrayList<>();

        for (CarBrand node : all) {
            if (node.isRoot()) {
                roots.add(node);
            } else {
                childrenByParent
                        .computeIfAbsent(node.parentId(), ignored -> new ArrayList<>())
                        .add(node);
            }
        }

        Collator collator = Collator.getInstance(displayLocale);
        Comparator<CarBrand> byNameThenCode = Comparator
                .comparing(CarBrand::name, collator)
                .thenComparing(CarBrand::code);
        roots.sort(byNameThenCode);
        for (List<CarBrand> children : childrenByParent.values()) {
            children.sort(byNameThenCode);
        }

        List<CarBrand> ordered = new ArrayList<>();
        Set<Long> visitedIds = new HashSet<>();
        for (CarBrand root : roots) {
            appendDepthFirst(root, childrenByParent, ordered, 0, visitedIds);
        }

        if (ordered.size() != all.size()) {
            throw new IllegalStateException(
                    "Car brand hierarchy incomplete: included " + ordered.size() + " of " + all.size()
                            + " brands (possible cycle)"
            );
        }
        return ordered;
    }

    public Set<Long> knownIds() {
        return carBrandRepository.findAllIds();
    }

    private static String catalogLocaleTag(Locale displayLocale) {
        String lang = displayLocale.getLanguage();
        if ("en".equalsIgnoreCase(lang)) {
            return "en";
        }
        return "et";
    }

    private void appendDepthFirst(
            CarBrand node,
            Map<Long, List<CarBrand>> childrenByParent,
            List<CarBrand> out,
            int depth,
            Set<Long> visitedIds
    ) {
        if (!visitedIds.add(node.id())) {
            throw new IllegalStateException(
                    "Duplicate or circular car brand reference: " + node.id()
            );
        }
        out.add(new CarBrand(node.id(), node.parentId(), node.code(), node.name(), depth));
        List<CarBrand> children = childrenByParent.getOrDefault(node.id(), List.of());
        for (CarBrand child : children) {
            appendDepthFirst(child, childrenByParent, out, depth + 1, visitedIds);
        }
    }
}