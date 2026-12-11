package com.campus.takeout.ai.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IntentVocabularyTest {

    @Test
    void flavorsMatchGroupHeads() {
        List<String> expected = Arrays.stream(IntentVocabulary.FLAVOR_GROUPS)
                .map(group -> group[0])
                .toList();
        assertThat(IntentVocabulary.FLAVORS).containsExactlyElementsOf(expected);
    }

    @Test
    void categoriesMatchGroupHeads() {
        List<String> expected = Arrays.stream(IntentVocabulary.CATEGORY_GROUPS)
                .map(group -> group[0])
                .toList();
        assertThat(IntentVocabulary.CATEGORIES).containsExactlyElementsOf(expected);
    }
}
