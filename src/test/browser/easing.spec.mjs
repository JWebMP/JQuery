import test from 'node:test';
import assert from 'node:assert/strict';

const { openFixture, assertCleanLoad, closeBrowser } = await import(process.env.JWEBMP_BROWSER_HARNESS);
const dir = process.env.PLUGIN_DIR;

test.after(closeBrowser);

/** Names the enum offers that are not jquery.easing functions: they are used in the same option slot by toastr and layout plugins. */
const NOT_EASING = ['slide', 'fadeIn', 'fadeOut', 'Unset'];

test('the registry jquery.easing installs has exactly the functions the Java enum names, and each is a proper easing curve', async () => {
  const f = await openFixture(dir, 'easing-names');
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate((notEasing) => {
      const enumNames = window.__names.filter((n) => !notEasing.includes(n));
      const registry = Object.keys(jQuery.easing).filter((k) => k !== 'def' && k !== '_default');
      const bad = [];
      for (const name of enumNames) {
        const fn = jQuery.easing[name];
        if (typeof fn !== 'function') { bad.push(name + ': not a function'); continue; }
        const d = 1000;
        // jQuery calls an easing as fn(percent, elapsed, 0, 1, duration)
        const at = (p) => fn(p, d * p, 0, 1, d);
        if (Math.abs(at(0)) > 1e-9) bad.push(name + ': f(0)=' + at(0));
        if (Math.abs(at(1) - 1) > 1e-9) bad.push(name + ': f(1)=' + at(1));
        for (let p = 0; p <= 1; p += 0.05) if (!Number.isFinite(at(p))) bad.push(name + ': not finite at ' + p);
      }
      return { enumNames, registry, bad, def: jQuery.easing.def, theDefault: jQuery.easing._default };
    }, NOT_EASING);
    assert.deepEqual(r.bad, [], 'easing curves must start at 0 and end at 1');
    assert.deepEqual([...r.enumNames].sort(), [...r.registry].sort(), 'enum names and jQuery.easing registry must be the same set (a name that does not exist, or a missing constant)');
    assert.equal(r.enumNames.length, 33);
    // jquery.easing 1.4.1 keeps its own default pointer and leaves jQuery's default easing alone
    assert.equal(r.theDefault, 'swing');
  } finally { await f.close(); }
});

test('the options part the Java API renders drives a real animation with the named easing and duration', async () => {
  const f = await openFixture(dir, 'easing-names');
  try {
    assertCleanLoad(f);
    const sample = (partName) => f.page.evaluate((name) => new Promise((resolve) => {
      const part = window.__parts[name];
      const lefts = [];
      const box = jQuery('#box').css('left', '0px');
      const started = performance.now();
      box.animate({ left: 200 }, { ...part, step: (now) => lefts.push(now), complete: () => resolve({ lefts, ms: performance.now() - started, final: box.css('left'), part }) });
    }), partName);
    const linear = await sample('linear');
    const back = await sample('back');
    const bounce = await sample('bounce');
    for (const r of [linear, back, bounce]) {
      assert.equal(r.final, '200px', 'the animation must land exactly on its target');
      assert.ok(r.ms >= 550 && r.ms < 1500, 'the 600ms duration of the options part must be honoured, took ' + r.ms);
    }
    // linear never leaves the 0..200 range and is monotonic
    assert.ok(linear.lefts.every((v, i) => v >= 0 && v <= 200 && (i === 0 || v >= linear.lefts[i - 1] - 1e-6)), 'linear must be monotonic');
    // easeInBack pulls back below the start before it moves on: only the named curve does that
    assert.ok(Math.min(...back.lefts) < -1, 'easeInBack must undershoot below the start, min was ' + Math.min(...back.lefts));
    // easeOutBounce bounces: it reaches the target and comes back before finishing
    const reachedTarget = bounce.lefts.findIndex((v) => v >= 199);
    assert.ok(bounce.lefts.slice(reachedTarget).some((v) => v < 190) || bounce.lefts.some((v, i) => i > 0 && v < bounce.lefts[i - 1] - 1), 'easeOutBounce must bounce');
    assert.deepEqual(f.pageErrors, []);
  } finally { await f.close(); }
});

test('an options part with nothing set renders nothing and jQuery falls back to swing', async () => {
  const f = await openFixture(dir, 'easing-names');
  try {
    assertCleanLoad(f);
    assert.equal(await f.page.evaluate(() => window.__parts.empty), null, 'an unconfigured part renders no options');
    const final = await f.page.evaluate(() => new Promise((resolve) => jQuery('#box').css('left', '0px').animate({ left: 50 }, { duration: 50, complete: function () { resolve(jQuery(this).css('left')); } })));
    assert.equal(final, '50px');
  } finally { await f.close(); }
});

test('JQEasingEffects.Unset is left out of the options so jQuery animates with its default instead of throwing', async () => {
  const f = await openFixture(dir, 'easing-names');
  try {
    assertCleanLoad(f);
    assert.equal(await f.page.evaluate(() => typeof jQuery.easing.Unset), 'undefined', 'Unset is no easing function');
    assert.deepEqual(await f.page.evaluate(() => window.__parts.unset), { duration: 100 }, 'the marker must not be rendered as an easing name');
    const final = await f.page.evaluate(() => new Promise((resolve, reject) => {
      try { jQuery('#box').css('left', '0px').animate({ left: 50 }, { ...window.__parts.unset, complete: function () { resolve(jQuery(this).css('left')); } }); } catch (e) { reject(e); }
    }));
    assert.equal(final, '50px');
  } finally { await f.close(); }
});

test('without the jquery.easing script no named easing exists and an animation that names one fails (regression guard)', async () => {
  const f = await openFixture(dir, 'easing-names', {
    extraRoutes: { '/node_modules/jquery.easing/jquery.easing.min.js': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.equal(await f.page.evaluate(() => typeof jQuery.easing.easeOutBack), 'undefined');
    const threw = await f.page.evaluate(() => {
      try { jQuery('#box').animate({ left: 50 }, window.__parts.bounce).stop(true, true); return false; } catch (e) { return true; }
    });
    assert.ok(threw, 'naming an easing that is not installed must fail loudly');
  } finally { await f.close(); }
});

test('jquery.easing loaded before jQuery fails loudly (the declared script order matters)', async () => {
  const f = await openFixture(dir, 'easing-names', {
    extraRoutes: { '/node_modules/jquery/dist/jquery.js': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.ok(f.pageErrors.length > 0, 'the easing script needs jQuery: ' + JSON.stringify(f.pageErrors));
  } finally { await f.close(); }
});
