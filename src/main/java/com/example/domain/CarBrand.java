package com.example.domain;

public record CarBrand(long id, Long parentId, String code, String name, int depth) {

    public String displayLabel() {
        String indent = "\u00a0".repeat(Math.max(0, depth));
        return indent + name;
    }

    public boolean isRoot() {
        return parentId == null;
    }
}