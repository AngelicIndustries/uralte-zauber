// Run against the exported profile values. Keep checks valid as pack defaults change.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const db = require('../../build/balance/snapshot.json');
const {mageAt, cast, highest, limit, workshop, route} = new Function('db',
    fs.readFileSync(__dirname + '/model.js','utf8') +
    '\nreturn {mageAt,cast,highest,limit,workshop,route};')(db);
const settings = {composure:100, affinity:Object.fromEntries(db.spells.map(s=>[s.element,1]))};
const builds = workshop(settings, true);
assert.equal(builds.length, db.wands.length);
assert(builds.some(w=>w.rod==='debug_progression'));
assert(workshop(settings).every(w=>w.rod!=='debug_progression'));
assert.equal(db.spells.length, new Set(db.spells.map(s=>s.id)).size);
assert.equal(builds.length, new Set(builds.map(w=>[w.crystal,w.rod,w.pommel].join('/'))).size);
for (const w of builds) {
    if (!Number.isFinite(w.day)) continue;
    const path = route(w,builds);
    assert.equal(path.at(-1),w);
    let power = db.novice;
    for (const part of path) {
        const mage = mageAt(w.day,settings);
        assert(power>=part.flux && mage.flow>=part.flux && mage.mana>=part.mana);
        assert(mage.drain(part.mana,'lys')*.1<=db.maxStamina+1e-9);
        power=part.conductivity;
    }
    if (w.day>0) {
        const previous=mageAt(w.day-1,settings);
        const available=Math.max(db.novice,...builds.filter(b=>b.day<w.day).map(b=>b.conductivity));
        assert(available<w.flux || previous.flow<w.flux || previous.mana<w.mana ||
            previous.drain(w.mana,'lys')*.1>db.maxStamina);
    }
}
for (const s of db.spells) {
    assert(s.cost.length && s.cost.every((v,i)=>v>0 && (!i || v>=s.cost[i-1])));
    assert(s.flux.length===s.cost.length && s.flux.every((f,i)=>f>=s.cost[i]/s.ticks && (!i || f>=s.flux[i-1])));
    assert(s.props.every(p=>p.values.length===s.cost.length));
    for (const day of [0,1,7,30,90,180,360,1000]) {
        const m=mageAt(day,settings);
        for (const w of builds) {
            const max=highest(s,m,w);
            const ceiling=Math.min(m.flow,w.conductivity);
            const expected=s.cost.findLastIndex((cost,n)=>s.flux[n]<=ceiling*(1+1e-9) &&
                (s.held?cost/s.ticks:cost)<=m.mana+1e-9);
            assert.equal(max,expected,s.id);
            if (max<0) continue;
            const result=cast(s,max,m,w,settings);
            assert(!result.reason && result.risk>=0 && result.risk<=1 && result.repeat>=0);
        }
    }
}
const fresh=mageAt(0,settings);
const hold={element:'lys',ticks:20,held:true,instability:0,cost:[20],flux:[1],upkeep:[0]};
const m={...fresh,flow:2,out:()=>2,mana:5,drain:v=>v};
assert.equal(cast(hold,0,m,{conductivity:1,risk:1},settings).repeat,5);
const demanding = {...hold, flux:[2]};
assert.equal(cast(demanding,0,m,{conductivity:2,risk:1},settings).repeat,5);
assert.equal(limit(demanding,0,m,{conductivity:1}),'Binding');
assert.equal(limit(demanding,0,{...m,out:()=>1},{conductivity:2}),'Outflux');
assert.equal(limit({...hold,held:false,ticks:1,flux:[20]},0,m,{conductivity:1}),'Binding');
const test={...hold,held:false,ticks:1,cost:[1,1.25,1.75],flux:[1,1.25,1.75]};
assert.equal(limit(test,1,m,{conductivity:1, risk:1}),db.burst<1.25?'Combustion':'Overload');
console.log('Verified '+db.spells.length+' spells and '+builds.length+' wand builds.');
