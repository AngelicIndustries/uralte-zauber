// One full reserve and stamina bar. The only step paid at the start of a held spell is its first tick.
function mageAt(day, settings) {
    const {mana, flow, influx} = db.days[day];
    const strain = 1 + db.composure * (1 - settings.composure / 100) ** 2;
    const out = element => flow * settings.affinity[element];
    return {day, mana, flow, influx, strain, out, drain: (amount, element) => db.stamina * strain * amount / out(element)};
}

function conducts(spell, wand, n) {
    return spell.flux[n] <= wand.conductivity * (1 + 1e-9);
}

function limit(spell, n, mage, wand) {
    const flux = spell.flux[n];
    if (!conducts(spell, wand, 0)) return 'Binding';
    if (flux > mage.out(spell.element) * (1 + 1e-9)) return 'Outflux';
    if ((spell.held ? spell.cost[n] / spell.ticks : spell.cost[n]) > mage.mana + 1e-9) return 'Mana';
    if (!conducts(spell, wand, n)) return flux > wand.conductivity * db.burst ? 'Combustion' : 'Overload';
    return '';
}

function highest(spell, mage, wand) {
    let n = -1;
    while (n + 1 < spell.cost.length && !limit(spell, n + 1, mage, wand)) n++;
    return n;
}

function cast(spell, n, mage, wand, settings) {
    const cost = spell.cost[n], rate = cost / spell.ticks, drain = mage.drain(cost, spell.element);
    const load = rate / mage.out(spell.element);
    const risk = spell.instability * wand.risk * db.misfires * (1 + db.strain * load ** 2)
        * mage.strain / settings.affinity[spell.element];
    const budget = (mana, stamina, price, fatigue) => Math.floor(Math.min(mana / price, stamina / fatigue) + 1e-9);
    const reason = limit(spell, n, mage, wand);
    const repeat = reason ? 0 : budget(mage.mana, db.maxStamina, rate, drain / spell.ticks);
    const upkeep = spell.upkeep[n];
    const seconds = spell.sustained && repeat ? budget(mage.mana - cost, db.maxStamina - drain,
        upkeep, mage.drain(upkeep, spell.element)) : 0;
    return {cost, flux:spell.flux[n], drain, risk: Math.min(1, risk), reason, repeat, upkeep, seconds};
}

function firstDay(test) {
    let lo = 0, hi = db.days.length;
    while (lo < hi) {
        const mid = Math.floor((lo + hi) / 2);
        if (test(mid)) hi = mid;
        else lo = mid + 1;
    }
    return lo === db.days.length ? Infinity : lo;
}

// Neutral crystals use Lys at the workbench. Each fusion is allowed a full refill.
function workshop(settings, includeDebug = false) {
    const all = db.wands.filter(w => includeDebug || w.rod !== 'debug_progression').map(w => {
        const ready = firstDay(d => {
            const m = mageAt(d, settings);
            return m.mana + 1e-9 >= w.mana && m.out('lys') >= w.flux &&
                m.drain(w.mana, 'lys') * .1 <= db.maxStamina + 1e-9;
        });
        return {...w, ready, day: Infinity};
    });
    // A wand cannot help forge itself. Relax all links until no earlier route exists.
    let changed = true;
    while (changed) {
        changed = false;
        for (const w of all) {
            if (w.day <= w.ready) continue;
            let before = db.novice >= w.flux ? 0 : Infinity;
            for (const other of all) {
                if (other.conductivity >= w.flux) before = Math.min(before, other.day);
            }
            const day = Math.max(before, w.ready);
            if (day < w.day) {
                w.day = day;
                changed = true;
            }
        }
    }
    return all;
}

// Search by number of fusions. At the same depth prefer cheaper predecessor wands.
function route(target, all) {
    if (!Number.isFinite(target.day)) return [];
    const available = all.filter(w => w.day <= target.day).sort((a, b) => a.mana - b.mana);
    const paths = [[]], seen = new Set();
    for (const path of paths) {
        const power = path.length ? path[path.length - 1].conductivity : db.novice;
        if (power >= target.flux) return [...path, target];
        for (const w of available) {
            if (w.flux > power || w.conductivity <= power || seen.has(w)) continue;
            seen.add(w);
            paths.push([...path, w]);
        }
    }
    return [];
}
