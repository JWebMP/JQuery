/*
 * Copyright (C) 2017 GedMarc
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.jwebmp.plugins.jquery;

import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgScript;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDevDependency;
import com.jwebmp.core.plugins.PluginInformation;
import com.jwebmp.core.services.IPage;
import com.jwebmp.core.services.IPageConfigurator;

/**
 * Registers jQuery 4, jQuery Migrate and jQuery Easing with the Angular build. jQuery loads first so that the
 * extension scripts and jQuery-based plugins can use the {@code $} global.
 * <p>
 * The plugin unique name is {@code jquery}: it is the identifier the dependent plugins list in their
 * {@code pluginDependancyUniqueIDs}. The typings follow the same major line as the library ({@code @types/jquery}
 * 4.x describes jQuery 4).
 */
@PluginInformation(
        pluginName = "JQuery Plugin",
        pluginDescription = "Adds JQuery 4 to the Angular TS Build",
        pluginUniqueName = "jquery",
        pluginVersion = "4.0.0",
        pluginCategories = "jquery",
        pluginSubtitle = "JQuery is a widely used library for web components.",
        pluginSourceUrl = "https://github.com/JWebMP/JWebMP",
        pluginWikiUrl = "https://github.com/JWebMP/JWebMP/wiki",
        pluginGitUrl = "https://github.com/JWebMP/JWebMP",
        pluginIconUrl = "",
        pluginIconImageUrl = "",
        pluginOriginalHomepage = "https://jquery.com",
        pluginDownloadUrl = "https://jwebmp.com/")
@TsDependency(value = "jquery", version = "^4.0.0")
@TsDependency(value = "jquery-migrate", version = "^4.0.2")
@TsDependency(value = "jquery.easing", version = "1.4.1")
@TsDevDependency(value = "@types/jquery", version = "^4.0.0")
@NgScript(value = "node_modules/jquery/dist/jquery.js", sortOrder = 1)
@NgScript(value = "node_modules/jquery-migrate/dist/jquery-migrate.js", sortOrder = 2)
@NgScript(value = "node_modules/jquery.easing/jquery.easing.min.js", sortOrder = 4)
public class JQueryPageConfigurator implements IPageConfigurator<JQueryPageConfigurator> {
    public JQueryPageConfigurator() {
        // Nothing Needed
    }

    @Override
    public IPage<?> configure(IPage<?> page) {
        return page;
    }

    @Override
    public boolean enabled() {
        return true;
    }
}
