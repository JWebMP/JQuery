package com.jwebmp.plugins.jquery;

import com.jwebmp.core.Feature;
import com.jwebmp.core.Page;
import com.jwebmp.core.base.html.DivSimple;
import com.jwebmp.core.base.html.interfaces.GlobalFeatures;
import com.jwebmp.core.generics.Direction;
import com.jwebmp.core.htmlbuilder.javascript.JavaScriptPart;
import com.jwebmp.plugins.easingeffects.JQEasingAnimationEffectsPart;
import com.jwebmp.plugins.easingeffects.JQEasingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes the pages the headless-browser specs in {@code src/test/browser} drive in Chrome (run them with
 * {@code node ../../testlib/browser/run.mjs .} after this test).
 * <p>
 * The jQuery plugin registers the browser script. A test-only {@link Feature} passes the {@link JQEasingEffects}
 * names and rendered {@link JQEasingAnimationEffectsPart} options to the browser for the animation tests.
 */
class EasingBrowserFixtureTest {

    /** Test-only feature that renders the given statements as the page script. */
    static final class Script extends Feature<GlobalFeatures, JavaScriptPart<?>, Script> {
        private final String statements;

        Script(String statements) {
            super("EasingTestScript");
            this.statements = statements;
        }

        @Override
        protected void assignFunctionsToComponent() {
            addQuery(statements);
        }
    }

    private static String names() {
        return Arrays.stream(JQEasingEffects.values()).map(e -> "\"" + e.name() + "\"").collect(Collectors.joining(",", "[", "]"));
    }

    private static Page<?> page(String script) {
        Page<?> page = new Page<>();
        DivSimple<?> box = new DivSimple<>();
        box.setID("box");
        box.addAttribute("style", "position:absolute;left:0px;top:0px;width:20px;height:20px");
        DivSimple<?> holder = new DivSimple<>();
        holder.setID("holder");
        holder.addFeature(new Script(script));
        page.getBody().add(box).add(holder);
        return page;
    }

    @Test
    @DisplayName("Every JQEasingEffects name and the options part exactly as the Java API renders them")
    void namesAndParts() {
        JQEasingAnimationEffectsPart<?> back = new JQEasingAnimationEffectsPart<>(JQEasingEffects.easeInBack, 600, Direction.Vertical);
        JQEasingAnimationEffectsPart<?> linear = new JQEasingAnimationEffectsPart<>(JQEasingEffects.linear, 600);
        JQEasingAnimationEffectsPart<?> bounce = new JQEasingAnimationEffectsPart<>(JQEasingEffects.easeOutBounce, 600);
        JQEasingAnimationEffectsPart<?> unset = new JQEasingAnimationEffectsPart<>(JQEasingEffects.Unset, 100);
        JQEasingAnimationEffectsPart<?> empty = new JQEasingAnimationEffectsPart<>();
        String script = "window.__names = " + names() + ";\n"
                + "window.__parts = {back: " + back + ", linear: " + linear + ", bounce: " + bounce + ", unset: " + unset + ", empty: " + (empty.toString().isEmpty() ? "null" : empty) + "};\n";
        assertEquals("", empty.toString());
        BrowserPages.write("easing-names", page(script));
        List<String> scripts = BrowserPages.globalScripts();
        int jquery = scripts.indexOf("node_modules/jquery/dist/jquery.js");
        int easing = scripts.indexOf("node_modules/jquery.easing/jquery.easing.min.js");
        assertTrue(jquery >= 0 && easing > jquery, "jQuery must be registered before jquery.easing: " + scripts);
    }
}
