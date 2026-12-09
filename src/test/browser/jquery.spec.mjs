import test from 'node:test';
import assert from 'node:assert/strict';

const { openFixture, assertCleanLoad, closeBrowser } = await import(process.env.JWEBMP_BROWSER_HARNESS);
const dir = process.env.PLUGIN_DIR;

test.after(closeBrowser);

test('jQuery 4 and the matching Migrate shim load cleanly, in that order, and the page framework script finds jQuery', async () => {
  const f = await openFixture(dir, 'jquery-core');
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(() => ({
      version: jQuery.fn.jquery,
      sameDollar: window.$ === window.jQuery,
      migrate: jQuery.migrateVersion,
      order: [...document.scripts].map((s) => s.getAttribute('src')).filter(Boolean),
      jw: typeof window.jw,
    }));
    assert.match(r.version, /^4\.\d+\.\d+/, 'the plugin declares jquery ^4.0.0');
    assert.ok(r.sameDollar, '$ must be jQuery');
    assert.match(r.migrate, /^4\.\d+\.\d+/, 'jquery-migrate ^4.0.2 must have installed itself');
    assert.deepEqual(r.order.slice(0, 2), ['/node_modules/jquery/dist/jquery.js', '/node_modules/jquery-migrate/dist/jquery-migrate.js']);
    assert.notEqual(r.jw, 'undefined', 'the JWebMP page framework script needs jQuery and must have defined jw');
  } finally { await f.close(); }
});

test('selectors, events and ready handlers work and handlers can be removed again', async () => {
  const f = await openFixture(dir, 'jquery-core');
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(async () => {
      const out = {};
      out.ready = await new Promise((resolve) => jQuery(() => resolve(true)));
      out.text = jQuery('#target').text();
      out.none = jQuery('#missing').length;
      let clicks = 0;
      const handler = () => { clicks++; };
      jQuery('#target').on('click', handler).trigger('click').trigger('click');
      out.clicks = clicks;
      out.bound = (jQuery._data(document.getElementById('target'), 'events') || {}).click?.length ?? 0;
      jQuery('#target').off('click', handler).trigger('click');
      out.clicksAfterOff = clicks;
      out.boundAfter = (jQuery._data(document.getElementById('target'), 'events') || {}).click?.length ?? 0;
      return out;
    });
    assert.deepEqual(r, { ready: true, text: 'hello', none: 0, clicks: 2, bound: 1, clicksAfterOff: 2, boundAfter: 0 });
    assert.deepEqual(f.pageErrors, []);
  } finally { await f.close(); }
});

test('Migrate restores the APIs jQuery 4 removed that dependants such as waypoints and plus-as-tab still call, and reports them as warnings only', async () => {
  const f = await openFixture(dir, 'jquery-core');
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(() => ({
      isFunction: typeof jQuery.isFunction === 'function' && jQuery.isFunction(() => 1),
      isArray: typeof jQuery.isArray === 'function' && jQuery.isArray([]),
      trim: typeof jQuery.trim === 'function' && jQuery.trim('  x '),
      warned: jQuery.migrateMessages.length,
    }));
    assert.deepEqual({ isFunction: r.isFunction, isArray: r.isArray, trim: r.trim }, { isFunction: true, isArray: true, trim: 'x' });
    assert.ok(r.warned >= 3, 'each removed API reports a Migrate warning: ' + r.warned);
    // the shim can be switched off again per API: the teardown path for pages that no longer need it
    const off = await f.page.evaluate(() => {
      jQuery.migrateDisablePatches('isFunction');
      const gone = typeof jQuery.isFunction;
      jQuery.migrateEnablePatches('isFunction');
      return { gone, back: typeof jQuery.isFunction };
    });
    assert.deepEqual(off, { gone: 'undefined', back: 'function' });
    assert.ok(f.consoleMessages.some((m) => m.startsWith('warning:') && /JQMIGRATE/.test(m)), 'the warnings must be console warnings: ' + JSON.stringify(f.consoleMessages));
    assert.deepEqual(f.consoleErrors.filter((m) => /JQMIGRATE/.test(m)), [], 'Migrate must never log an error');
  } finally { await f.close(); }
});

test('without the Migrate script jQuery still works but the removed APIs are gone (what dependants rely on Migrate for)', async () => {
  const f = await openFixture(dir, 'jquery-core', {
    extraRoutes: { '/node_modules/jquery-migrate/dist/jquery-migrate.js': (req, res) => { res.writeHead(200, { 'content-type': 'text/javascript' }); res.end('/* withheld */'); return true; } },
  });
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(() => ({ version: jQuery.fn.jquery, migrate: typeof jQuery.migrateVersion, isFunction: typeof jQuery.isFunction, isArray: typeof jQuery.isArray, text: jQuery('#target').text() }));
    assert.match(r.version, /^4\./);
    assert.deepEqual({ migrate: r.migrate, isFunction: r.isFunction, isArray: r.isArray, text: r.text }, { migrate: 'undefined', isFunction: 'undefined', isArray: 'undefined', text: 'hello' });
  } finally { await f.close(); }
});

test('without jquery.js the Migrate shim and the page framework script fail loudly (regression guard)', async () => {
  const f = await openFixture(dir, 'jquery-core', {
    extraRoutes: { '/node_modules/jquery/dist/jquery.js': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.ok(f.pageErrors.length > 0, 'a missing jQuery must surface as a page error: ' + JSON.stringify(f.pageErrors));
    assert.equal(await f.page.evaluate(() => typeof window.jQuery), 'undefined');
  } finally { await f.close(); }
});

test('jQuery.noConflict(true) gives $ and jQuery back to whatever owned them (embedding in a host page)', async () => {
  const f = await openFixture(dir, 'jquery-core');
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(() => {
      const mine = jQuery.noConflict(true);
      return { dollar: typeof window.$, jq: typeof window.jQuery, usable: mine('#target').text() };
    });
    assert.deepEqual(r, { dollar: 'undefined', jq: 'undefined', usable: 'hello' });
  } finally { await f.close(); }
});
