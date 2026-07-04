package com.dropshipping.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CleanArchitectureRulesTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.dropshipping");
    }

    @Test
    void domainMustNotImportFromApplicationAdaptersOrInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.dropshipping.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.dropshipping.application..",
                        "com.dropshipping.adapters..",
                        "com.dropshipping.infrastructure.."
                );
        rule.check(classes);
    }

    @Test
    void applicationMustNotImportFromAdaptersOrInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.dropshipping.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.dropshipping.adapters..",
                        "com.dropshipping.infrastructure.."
                );
        rule.check(classes);
    }

    @Test
    void adaptersMustNotImportFromInfrastructureExceptViaConfig() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.dropshipping.adapters..")
                .and().resideOutsideOfPackage("com.dropshipping.adapters.in.rest..")
                .should().dependOnClassesThat().resideInAPackage(
                        "com.dropshipping.infrastructure.."
                );
        rule.check(classes);
    }

    @Test
    void applicationMustNotImportSpringOrJakartaPersistenceFrameworks() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.dropshipping.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence.."
                )
                .because("Use cases MUST NOT depend on frameworks (Constitution Principle I, C1 fix)");
        rule.check(classes);
    }
}
