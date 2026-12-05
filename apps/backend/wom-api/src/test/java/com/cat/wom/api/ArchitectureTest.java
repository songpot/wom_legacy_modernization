package com.cat.wom.api;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Enforces the module boundaries of the modular monolith (ADR-001 / ADR-011). */
class ArchitectureTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.cat.wom");
    }

    @Test
    void domainKnowsNoFrameworkOrSql() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.cat.wom.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta.persistence..", "jakarta.servlet..", "java.sql..",
                        "com.cat.wom.application..", "com.cat.wom.infrastructure..", "com.cat.wom.api..");
        rule.check(classes);
    }

    @Test
    void applicationDoesNotReachIntoInfrastructureOrApi() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.cat.wom.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.cat.wom.infrastructure..", "com.cat.wom.api..", "jakarta.persistence..",
                        "jakarta.servlet..", "org.springframework.data..", "org.springframework.web..");
        rule.check(classes);
    }

    @Test
    void apiDoesNotExposePersistenceEntities() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.cat.wom.api..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.cat.wom.infrastructure.persistence.entity..",
                        "com.cat.wom.infrastructure.persistence.repo..");
        rule.check(classes);
    }

    @Test
    void soapIsolationIsEnforced() {
        ArchRule domainHasNoSoapOrXml = noClasses()
                .that().resideInAPackage("com.cat.wom.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.cat.wom.infrastructure.integration.soap..", "org.w3c.dom..",
                        "javax.xml.parsers..", "java.net.http..");
        domainHasNoSoapOrXml.check(classes);

        ArchRule apiHasNoSoapTransport = noClasses()
                .that().resideInAPackage("com.cat.wom.api..")
                .should().dependOnClassesThat().resideInAPackage("com.cat.wom.infrastructure.integration.soap..");
        apiHasNoSoapTransport.check(classes);
    }

    @Test
    void infrastructureDoesNotDependOnTheApiModule() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.cat.wom.infrastructure..")
                .should().dependOnClassesThat().resideInAPackage("com.cat.wom.api..");
        rule.check(classes);
    }
}
