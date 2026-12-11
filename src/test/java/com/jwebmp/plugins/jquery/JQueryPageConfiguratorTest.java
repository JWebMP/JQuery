package com.jwebmp.plugins.jquery;

import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgScript;
import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgStyleSheet;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDevDependency;
import com.jwebmp.core.plugins.PluginInformation;
import com.jwebmp.core.services.IPageConfigurator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.module.ModuleDescriptor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JQueryPageConfiguratorTest {
    private static final Class<JQueryPageConfigurator> TYPE = JQueryPageConfigurator.class;

    private static TsDependency dependency(String name) {
        return Arrays.stream(TYPE.getAnnotationsByType(TsDependency.class))
                .filter(d -> d.value().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no @TsDependency for " + name));
    }

    @Test
    void contributesJQuery4MigrateAndEasingToThePackageJson() {
        TsDependency[] all = TYPE.getAnnotationsByType(TsDependency.class);
        assertEquals(3, all.length);
        // the caret ranges stay on the major line the scripts and the plugin metadata were written for
        assertEquals("^4.0.0", dependency("jquery").version());
        assertEquals("^4.0.2", dependency("jquery-migrate").version());
        assertEquals("1.4.1", dependency("jquery.easing").version());
    }

    @Test
    void typingsAreADevelopmentOnlyDependency() {
        TsDevDependency[] dev = TYPE.getAnnotationsByType(TsDevDependency.class);
        assertEquals(1, dev.length);
        assertEquals("@types/jquery", dev[0].value());
        assertFalse(
                Arrays.stream(TYPE.getAnnotationsByType(TsDependency.class)).anyMatch(d -> d.value().startsWith("@types/")),
                "typings must not leak into the production dependencies");
    }

    @Test
    void loadsJQueryBeforeMigrateAndEasing() {
        List<NgScript> scripts = Arrays.stream(TYPE.getAnnotationsByType(NgScript.class))
                .sorted(Comparator.comparingInt(NgScript::sortOrder))
                .toList();

        assertEquals(3, scripts.size());
        assertEquals("node_modules/jquery/dist/jquery.js", scripts.get(0).value());
        assertEquals("node_modules/jquery-migrate/dist/jquery-migrate.js", scripts.get(1).value());
        assertEquals("node_modules/jquery.easing/jquery.easing.min.js", scripts.get(2).value());
        assertEquals(1, scripts.get(0).sortOrder());
        assertEquals(2, scripts.get(1).sortOrder(), "migrate patches the jQuery global, so it has to come second");
        assertEquals(4, scripts.get(2).sortOrder());
        for (NgScript script : scripts) {
            assertFalse(script.value().contains("bower_components"), script.value());
        }
    }

    @Test
    void everyScriptBelongsToADeclaredDependency() {
        for (NgScript script : TYPE.getAnnotationsByType(NgScript.class)) {
            String packageName = script.value().split("/")[1];
            assertDoesNotThrow(() -> dependency(packageName), script.value() + " must come from a declared package");
        }
    }

    @Test
    void addsNoStylesheets() {
        assertEquals(0, TYPE.getAnnotationsByType(NgStyleSheet.class).length);
    }

    @Test
    void pluginMetadataNamesTheSameMajorVersionAsTheDependency() {
        PluginInformation info = TYPE.getAnnotation(PluginInformation.class);
        assertEquals("jquery", info.pluginUniqueName());
        String major = dependency("jquery").version().replace("^", "").split("[.]")[0];
        assertTrue(info.pluginVersion().startsWith(major + "."), info.pluginVersion());
        assertTrue(info.pluginDescription().contains("JQuery " + major), info.pluginDescription());
    }

    @Test
    void theUniqueNameIsTheIdentifierDependentPluginsListAsTheirJQueryDependency() {
        // plugins write pluginDependancyUniqueIDs = "jquery"; the id is a plain token, not a comma separated list
        String id = TYPE.getAnnotation(PluginInformation.class).pluginUniqueName();
        assertEquals("jquery", id);
        assertTrue(id.matches("[a-z0-9-]+"), id);
        assertFalse(id.startsWith("jwebmp-"), "dependants do not use a jwebmp- prefix for jquery");
    }

    @Test
    void typingsArePinnedToTheMajorLineOfJQuery() {
        String major = dependency("jquery").version().replace("^", "").split("[.]")[0];
        TsDevDependency types = TYPE.getAnnotationsByType(TsDevDependency.class)[0];
        assertEquals("^" + major + ".0.0", types.version());
        assertNotEquals("*", types.version(), "an unpinned range would pick up any future major");
    }

    @Test
    void isAlwaysEnabledAndNeverTouchesThePage() {
        JQueryPageConfigurator configurator = new JQueryPageConfigurator();

        assertTrue(configurator.enabled());
        // jQuery is delivered by the Angular build, so configure() must hand back exactly what it was given
        // (a null page proves it does not dereference or decorate the page)
        assertNull(configurator.configure(null));
    }

    @Test
    void isRegisteredForModuleAndClasspathDiscovery() throws IOException {
        Module module = TYPE.getModule();
        assertTrue(module.isNamed());
        assertEquals("com.jwebmp.plugins.jquery", module.getName());
        assertTrue(module.getDescriptor().requires().stream()
                .anyMatch(requirement -> requirement.name().equals("com.jwebmp.plugins.easingeffects")));
        ModuleDescriptor.Provides provides = module.getDescriptor().provides().stream()
                .filter(p -> p.service().equals(IPageConfigurator.class.getName()))
                .findFirst()
                .orElseThrow();
        assertEquals(List.of(TYPE.getName()), provides.providers());

        try (var in = TYPE.getResourceAsStream("/META-INF/services/" + IPageConfigurator.class.getName())) {
            assertNotNull(in);
            assertEquals(TYPE.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8).trim());
        }
    }

    @Test
    void everyDeclaredNpmPackageIsAttributedInTheNoticeFile() throws IOException {
        String notice = Files.readString(Path.of("NOTICE"));
        for (TsDependency declared : TYPE.getAnnotationsByType(TsDependency.class)) {
            String license = declared.value().equals("jquery.easing") ? "BSD-3-Clause" : "MIT";
            assertTrue(notice.contains("  " + declared.value() + " - " + license + " - "),
                    declared.value() + " missing from NOTICE");
        }
    }
}
