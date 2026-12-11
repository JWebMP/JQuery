package com.jwebmp.plugins.jquery;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.html.DivSimple;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Writes the page the headless-browser spec in {@code src/test/browser} drives in Chrome (run it with
 * {@code node ../../testlib/browser/run.mjs .} after this test). The plugin renders nothing but the scripts it registers,
 * so the page is an ordinary JWebMP page with a little content; the head carries exactly the scripts the asset manager
 * would emit for the jquery plugin.
 */
class JQueryBrowserFixtureTest {

    @Test
    @DisplayName("A page with only the jquery plugin registered")
    void core() {
        Page<?> page = new Page<>();
        page.getBody().add(new DivSimple<>().setID("target").setText("hello")).add(new DivSimple<>().setID("other"));
        BrowserPages.write("jquery-core", page);
        assertEquals(List.of(
                "node_modules/jquery/dist/jquery.js",
                "node_modules/jquery-migrate/dist/jquery-migrate.js",
                "node_modules/jquery.easing/jquery.easing.min.js"),
                BrowserPages.globalScripts());
    }
}
