@translation @i18n
Feature: Deck translation pipeline produces localized variants from a source deck

  As a slider-gradle producer
  I want to translate a deck into the supported languages
  So that my presentation reaches a global audience

  Scenario: A valid translation request defaults to all supported languages
    Given a source deck in language "fr"
    When a translation request is created with default targets
    Then the request should target all LanguageCatalog supported codes

  Scenario: A translation request with explicit target languages
    Given a source deck in language "fr"
    When a translation request is created with targets "en,ar,zh"
    Then the request should target exactly 3 languages
    And the request should target "en"
    And the request should target "ar"
    And the request should target "zh"

  Scenario: A translation plan excludes identity translation
    Given a source deck in language "fr"
    When a translation plan is built from a request targeting "fr,en,ar"
    Then the plan should contain 2 tasks
    And the plan should not contain a task from "fr" to "fr"

  Scenario: A translation plan with only the source language produces no tasks
    Given a source deck in language "fr"
    When a translation plan is built from a request targeting "fr"
    Then the plan should contain 0 tasks

  Scenario: Translating a deck into only its own language produces an empty outcome
    Given a source deck in language "fr"
    And a stub LLM that returns content for "fr"
    When the deck is translated into "fr"
    Then the outcome should have 0 translated results
    And the outcome should have 0 failed results
    And the outcome should be all translated

  Scenario: A translation plan covers all non-source languages
    Given a source deck in language "fr"
    When a translation plan is built from a request targeting all supported languages
    Then the plan should contain all non-source language tasks
    And the plan source language should be "fr"

  Scenario: An invalid source language is rejected
    Given a source deck in language "xx"
    When the translation request creation is attempted
    Then the translation creation should fail with a message containing "sourceDeck"

  Scenario: An invalid target language is rejected
    Given a source deck in language "fr"
    When the translation request creation is attempted with targets "en,xx"
    Then the translation creation should fail with a message containing "xx"

  Scenario: An empty target languages list is rejected
    Given a source deck in language "fr"
    When the translation request creation is attempted with empty targets
    Then the translation creation should fail with a message containing "targetLanguages"

  Scenario: Duplicate target languages are rejected
    Given a source deck in language "fr"
    When the translation request creation is attempted with targets "en,en,ar"
    Then the translation creation should fail with a message containing "duplicate"

  Scenario: A successful translation produces Translated results
    Given a source deck in language "fr"
    And a stub LLM that returns content for "en" and "ar"
    When the deck is translated into "en" and "ar"
    Then the outcome should have 2 translated results
    And the outcome should have 0 failed results
    And the outcome should be all translated

  Scenario: A failed LLM call produces a Failed result
    Given a source deck in language "fr"
    And a stub LLM that returns content for "en" but null for "zh"
    When the deck is translated into "en" and "zh"
    Then the outcome should have 1 translated results
    And the outcome should have 1 failed results
    And the outcome should not be all translated

  Scenario: A translated deck has the target language code and updated output file
    Given a source deck in language "fr" with output file "kotlin-deck.adoc"
    And a stub LLM that returns content for "en"
    When the deck is translated into "en"
    Then the translated deck for "en" should have language code "en"
    And the translated deck for "en" should have output file "kotlin_en-deck.adoc"

  Scenario: A translated deck preserves source subject and audience
    Given a source deck in language "fr" with subject "Kotlin Coroutines"
    And a stub LLM that returns content for "en"
    When the deck is translated into "en"
    Then the translated deck for "en" should have subject "Kotlin Coroutines"

  Scenario: Outcome summary reports counts
    Given a source deck in language "fr"
    And a stub LLM that returns content for "en" and "ar" but null for "zh"
    When the deck is translated into "en", "ar", and "zh"
    Then the outcome summary should contain "2 translated"
    And the outcome summary should contain "1 failed"
  Scenario: Deck variant layout builds deterministic names
    Given source deck file "capsule-feed-demo-fr-deck.adoc"
    When the variant file name for "ar" is computed
    Then the variant file name should be "capsule-feed-demo-fr_ar-deck.adoc"

  Scenario: RTL missing direction attribute is detected and repaired idempotently
    Given a variant in language "ar" with content "= Titre\n:revealjs_theme: sky\n\n== Slide\nBonjour\n"
    When variant defects are analyzed
    Then the variant should report defect "RTL_DIRECTION_MISSING"
    When the variant is repaired
    Then the variant repair should report changed
    And the repaired variant should contain ":revealjs_direction: rtl"
    When the repaired variant is analyzed again
    Then the variant should not report defect "RTL_DIRECTION_MISSING"

  Scenario: LTR variant carrying rtl direction attribute is repaired by removal
    Given a variant in language "en" with content "= Title\n:revealjs_direction: rtl\n\n== Slide\nHello\n"
    When variant defects are analyzed
    Then the variant should report defect "RTL_DIRECTION_UNEXPECTED"
    When the variant is repaired
    Then the variant repair should report changed
    And the repaired variant should not contain ":revealjs_direction: rtl"

  Scenario: Refusal marker is detected and prevents repair write
    Given a variant in language "ar" with content "= Title\nI'm sorry, but I can't help with that.\n"
    When variant refusals are scanned
    Then the variant should report 1 refusal
    When the variant is repaired
    Then the variant repair should not report changed

  Scenario: Incomplete variant is detected against the source deck
    Given a source deck content "= Source\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n\n== Two\nbody\n"
    And a variant in language "en" with content "== One\nbody\n"
    When variant completeness is analyzed
    Then the variant should report 3 incomplete findings
