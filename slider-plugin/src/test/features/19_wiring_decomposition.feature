@wiring @decomposition
Feature: Wiring domain decomposition (SLD-6.5)

  As a slider-gradle maintainer
  I want the repository and plugin wiring extracted into the slider.wiring domain
  So that SliderPlugin delegates pure logic to thin Gradle adapters

  # RepositorySpec ---------------------------------------------------------------------------

  Scenario: A Maven repository spec keeps its url
    When a Maven repository spec is built with url "https://plugins.gradle.org/m2/"
    Then the repository url should be "https://plugins.gradle.org/m2/"
    And the repository kind should be "MAVEN"

  Scenario: A MavenCentral repository spec has no url
    When a MavenCentral repository spec is built with a null url
    Then the repository url should be null
    And the repository kind should be "MAVEN_CENTRAL"

  Scenario: A Maven repository rejects a blank url
    When a Maven repository spec is built with a blank url
    Then the repository construction should fail with a validation error

  Scenario: A MavenCentral repository rejects a non-null url
    When a MavenCentral repository spec is built with url "https://example.com"
    Then the repository construction should fail with a validation error

  # PluginSpec -------------------------------------------------------------------------------

  Scenario: A plugin spec keeps its id
    When a plugin spec is built with id "com.github.node-gradle.node"
    Then the plugin id should be "com.github.node-gradle.node"

  Scenario: A blank plugin id is rejected
    When a plugin spec is built with a blank id
    Then the plugin construction should fail with a validation error

  # WiringSpec DEFAULT -----------------------------------------------------------------------

  Scenario: The default wiring spec declares two repositories
    When the default wiring spec is built
    Then the spec should declare 2 repositories

  Scenario: The default wiring spec targets the plugins portal first
    When the default wiring spec is built
    Then the first repository url should be "https://plugins.gradle.org/m2/"
    And the first repository kind should be "MAVEN"

  Scenario: The default wiring spec targets mavenCentral
    When the default wiring spec is built
    Then the spec should contain a "MAVEN_CENTRAL" repository

  Scenario: The default wiring spec declares one plugin
    When the default wiring spec is built
    Then the spec should declare 1 plugin
    And the first plugin id should be "com.github.node-gradle.node"

  Scenario: The default wiring spec declares no Ruby gem repository
    When the default wiring spec is built
    Then the spec should declare no "rubygems" repository
