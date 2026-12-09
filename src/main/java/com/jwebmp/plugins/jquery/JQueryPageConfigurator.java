/*
 * Copyright (C) 2017 GedMarc
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.jwebmp.plugins.jquery;

import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgScript;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDevDependency;
import com.jwebmp.core.plugins.PluginInformation;
import com.jwebmp.core.services.IPage;
import com.jwebmp.core.services.IPageConfigurator;

/**
 * Adds jQuery 4 and jQuery Migrate to the Angular build: both npm packages are declared as dependencies and their
 * distribution scripts are loaded, jQuery first, so that jQuery based plugins find the {@code $} global.
 */
@PluginInformation(
        pluginName = "JQuery Plugin",
        pluginDescription = "Adds JQuery 4 to the Angular TS Build",
        pluginUniqueName = "jwebmp-jquery",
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
@TsDevDependency(value = "@types/jquery", version = "*")
@NgScript(value = "node_modules/jquery/dist/jquery.js", sortOrder = 1)
@NgScript(value = "node_modules/jquery-migrate/dist/jquery-migrate.js", sortOrder = 2)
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
