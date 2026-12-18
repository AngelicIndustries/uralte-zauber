const $ = id => document.getElementById(id);
const elements = ['eldorn', 'quell', 'wald', 'raum', 'lys', 'nebel'];
const tiers = ['novice', 'apprentice', 'advanced', 'master'];
const days = [1, 7, 30, 90, 180, 360];
const keys = ['crystal','rod','pommel'];
const fmt = (n, digits = 2) => n.toLocaleString('en-US', {maximumFractionDigits:digits});
const cap = s => s[0].toUpperCase() + s.slice(1);
const text = s => String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;');
const image = data => `<img alt="" src="data:image/png;base64,${data}">`;
const dayLabel = n => isFinite(n) ? 'Day ' + n : 'Beyond day 1,000';
const starter = {starter:true, day:0, icon:db.starter, conductivity:db.novice, risk:1};
const code = w => w.starter?'starter':keys.map(k=>w[k]).join('-');
const name = w => keys.map(k => db.parts[w[k]]).join(' · ');
const option = (id,value,label) => $(id).add(new Option(label,value));
const stat = (label,val) => `<div><small>${label}</small><strong>${val}</strong></div>`;
const line = (label,val) => `<div class="line"><span class="muted">${label}</span><span>${val}</span></div>`;
const colors = {eldorn:'#f8aa7b',quell:'#8ccdf1',wald:'#9acf95',raum:'#cab1ef',lys:'#ecd290',nebel:'#c7adc9'};
const label = s => `<span style="color:${colors[s.element]}">${cap(s.element)}</span> · ${cap(s.tier)}`;
const mode = s => s.held ? 'Held' : s.sustained ? 'Sustained' : 'Single cast';
const img = w => `<div class="tag">${image(w.icon)}<span>${cap(w.crystal)} · ${w.rod==='debug_progression'?'DEBUG':cap(w.rod)}<small>${db.parts[w.pommel]}</small></span></div>`;
const byId = id => db.spells.find(s => s.id === id);
let settings, mage, wand, all, spell, step, sort, direction, rows;

function reset() {
    settings = {composure:100, affinity:Object.fromEntries(elements.map(e=>[e,1]))};
    sort = 'name';
    direction = 1;
    $('day').value = 30;
    $('search').value = $('tier').value = $('element').value = $('state').value = '';
    spell = byId('fireball');
    step = 5;
    setWand('grand-oak-gold');
    const selected = $('list').querySelector('[aria-pressed=true]');
    $('list').scrollTop = selected.offsetTop - $('list').offsetTop - 2*selected.offsetHeight;
}
function setWand(id) {
    all = workshop(settings, id.includes('-debug_progression-'));
    wand = id==='starter' ? starter : all.find(w=>code(w) === id);
    if(!wand.starter) keys.forEach(k=>$(k).value = wand[k]);
    refresh();
}
function setDay(day) {
    $('day').value = Math.min(db.days.length-1, Math.max(0, Math.round(day)));
    refresh();
}
function refresh() {
    mage = mageAt(+$('day').value, settings);
    $('stats').innerHTML = stat('Mana',fmt(mage.mana,1)) + stat('Outflux',fmt(mage.flow,1)) +
        stat('Influx',fmt(mage.influx)) + stat('Stamina',fmt(db.maxStamina,1));
    $('days').innerHTML = days.map(d=>`<button class="${d===mage.day?'active':''}" data-day="${d}">${d}</button>`).join('');
    $('tune').classList.toggle('active', settings.composure!==100 || elements.some(e=>settings.affinity[e]!==1));
    renderWand();
    rows = db.spells.map(s=>({s,name:s.name, mana:s.cost[0], max:highest(s,mage,wand), bind:conducts(s,wand,0)}));
    $('counts').innerHTML = `<span class="ok">${rows.filter(r=>r.max>=0).length} castable</span> · ${rows.filter(r=>r.bind).length} bindable`;
    list();
    detail();
}
function renderWand() {
    $('sprite').innerHTML = image(wand.icon);
    $('rating').innerHTML = `<small>Conductivity</small><strong>${fmt(wand.conductivity)}</strong><small>Misfire rate ×${fmt(wand.risk)}</small>`;
    $('browse').textContent = `${all.filter(w=>w.day<=mage.day).length}/${all.length} builds ↗`;
    $('parts').hidden=!!wand.starter;
    if(wand.starter) {
        $('ready').textContent='Standard novice wand';
        $('fusion').innerHTML='<p class="muted">This is the starting wand for every fusion route.</p>';
        $('path').innerHTML='<button class="link" id="custom">Choose wand parts →</button>';
        $('custom').onclick=()=>setWand(keys.map(k=>$(k).value).join('-'));
        return;
    }
    const ready = mage.day>=wand.day;
    $('ready').innerHTML = ready ? '<span class="ok">Within reach</span>' : '<span class="gold">Preview only</span>';
    const stamina = mage.drain(wand.mana,'lys')*.1;
    const need = (a,b) => `<span class="${a > b+1e-9 ? 'warn':''}">${fmt(a)}</span>`;
    const path = route(wand,all);
    const conduct = Math.max(...all.filter(w=>w.day<=mage.day).map(w=>w.conductivity),db.novice);
    $('fusion').innerHTML = line('Mana',need(wand.mana,mage.mana)) + line('Lys outflux',need(wand.flux,mage.out('lys'))) +
        line('Stamina',need(stamina,db.maxStamina)) + line('Min. conductivity',need(wand.flux,conduct)) +
        `<p class="muted">${dayLabel(wand.day)} at the earliest · ${fmt(Math.ceil(wand.mana/wand.flux)/20)}s to fuse</p>`;
    $('path').innerHTML = `<div class="smallcaps">Fusion route</div><button class="build" data-wand="starter">${image(db.starter)}Novice wand<span class="space"></span><small>${db.novice} flow</small></button>` + path.map(w=>
        `<button class="build" data-wand="${code(w)}" title="${name(w)}">${img(w)}<span class="space"></span><span class="${w.day<=mage.day?'ok':'muted'}">${dayLabel(w.day)}<small>${fmt(w.conductivity)} flow</small></span></button>`
    ).join('') + (path.length ? '' : '<p class="muted">No route within 1,000 days.</p>') +
        `<p class="muted">Assumes all parts are available and a refill between fusions.</p>`;
}

function list() {
    const query = $('search').value.trim().toLowerCase(), state = $('state').value;
    const filtered = rows.filter(({s,max,bind})=>
        (!query || [s.name,s.id.replaceAll('_',' '),s.element].some(v=>v.toLowerCase().includes(query))) &&
        (!$('tier').value || s.tier===$('tier').value) && (!$('element').value || s.element===$('element').value) &&
        (!state || ({ready:max>=0,bind,mage:bind&&max<0,wand:!bind,held:s.held,sustain:s.sustained})[state]));
    filtered.sort((a,b)=>direction*(sort==='name'?a.name.localeCompare(b.name):a[sort]-b[sort]) || a.name.localeCompare(b.name));
    $('titles').innerHTML = [['name',`Spell (${filtered.length})`],['mana','Base'],['max','Max step']].map(([key,title])=>
        `<button data-sort="${key}" class="${sort===key?'sorted':''}" title="${key==='mana'?'Mana per cast or per second while held':key==='max'?'Highest step that starts. Step 0 is the weakest form.':'Sort by name'}">${title}${key===sort?(direction===1?' ↑':' ↓'):''}</button>`).join('');
    $('list').innerHTML = filtered.map(({s,bind,max,mana})=>
        `<button class="spellRow" data-id="${s.id}" aria-pressed="${s===spell}">
            <span class="tag">${image(s.icon)}<span><b>${text(s.name)}</b><small>${label(s)}</small></span></span>
            <span class="muted">${fmt(mana)}${s.held?'/s':''}</span>
            <span class="${max>=0?'ok':bind?'gold':'warn'}">${max>=0 ? (s.cost.length===1?'Fixed':max) : bind?'Mage':'Wand'}</span>
        </button>`).join('') || '<p class="empty">No matches. <button class="link" id="clear">Clear filters</button></p>';
}
function detail() {
    const s=spell, max=highest(s,mage,wand), bound=conducts(s,wand,0);
    $('intro').innerHTML = `<div class="tag">${image(s.icon)}<div>${label(s)} · ${mode(s)}<h2>${text(s.name)}</h2></div></div>
        <p>${text(s.desc)}${s.optional?' Requires Dimensional Doors.':''}</p>`;
    const top=s.cost.length-1;
    $('dial').hidden = !top;
    // Keep expensive, unreachable settings accessible while giving the usable ones room on the slider.
    $('strength').max=Math.min(top,Math.max(step,max+3,8));
    $('strength').value=step;
    $('minus').disabled=!step;
    $('plus').disabled=step===top;
    $('safe').disabled=max<0;
    $('safe').textContent=max<0?'Unavailable':`Use max · ${max}`;
    $('step').textContent='Step '+step;
    const {cost,flux,drain,risk,reason,repeat,upkeep,seconds}=cast(s,step,mage,wand,settings);
    const metric = (k,v)=>`<div class="metric">${stat(k,v)}</div>`;
    const gauge = (k,v,required)=>`<div class="line muted">${k}<span>${fmt(required)} / ${fmt(v)}</span></div>
        <div class="gauge"><i class="${v+1e-9<required?'warn':'iris'}" style="width:${Math.min(100,required/v*100)}%"></i></div>`;
    const start=firstDay(d=>!limit(s,step,mageAt(d,settings),wand));
    const problem={
        Binding:`Cannot bind. The weakest form needs ${fmt(s.flux[0])} conductivity.`,
        Outflux:`Needs ${fmt(flux)} ${cap(s.element)} outflux.`,
        Mana:'Insufficient mana in a full reserve.',
        Overload:'The wand would hiss and waste the cast.',
        Combustion:'The wand would burn up.'
    };
    const status=reason?problem[reason]:`Can bind and cast · Mage ready from day ${start}`;
    const suffix=s.held?'/s':'';
    let budget = s.held ? `${fmt(repeat/20)}s from full bars, without health loss` :
        s.sustained ? `${fmt(upkeep)} mana/s upkeep · ${fmt(seconds)}s of upkeep covered` :
        `${repeat} cast${repeat===1?'':'s'} from full bars, without health loss`;
    if (!repeat) budget='This cast would draw on health.';
    const next=max<0||max===top?'':limit(s,max+1,mage,wand);
    const cut = ['Overload','Combustion'].includes(next)?'Wand':next;
    const advice = !bound ? 'Try a more conductive wand.' : isFinite(start)
        ? 'Try this step on '+dayLabel(start).toLowerCase()+'.' : 'Choose a lower step or change your build.';
    $('result').innerHTML = `<div class="status ${reason?'warn':'ok'}">${status}</div>
        <div class="metrics">${metric('Mana'+suffix,fmt(cost))}${metric('Stamina'+suffix,fmt(drain))}${metric('Misfire',reason?'—':fmt(risk*100,2)+'%')}</div>
        ${gauge('Wand conductivity',wand.conductivity,flux)}${gauge(cap(s.element)+' outflux',mage.out(s.element),flux)}
        <div class="notice">${reason ? (bound?'Bindable at the lectern. ':'')+advice : budget}
        ${cut?`<div class="muted">${cut} blocks step ${max+1}.</div>`:''}
        ${s.priced?'<div class="muted">Base estimate. The target or situation can change the outcome.</div>':''}</div>`;
    const cell = (a,b,c)=>`<div class="line"><span>${a}</span><span class="muted">${b}</span><span class="gold">${c}</span></div>`;
    $('growth').innerHTML = s.props.length ? cell('Effect','Base','Step '+step)+s.props.map(p=>
        cell(text(p.name),text(p.values[0]),text(p.values[step]))).join('') : '';
    const levels=days.map(d=>highest(s,mageAt(d,settings),wand));
    const peak=Math.max(1,...levels);
    const earliest = Math.max(wand.day,start);
    $('chart').innerHTML = `<div class="line"><h3>Training</h3><small>${top?'Max step':'Availability'} with this wand</small></div>
        <div id="bars">${levels.map((level,i)=>`<button data-day="${days[i]}" class="${days[i]===mage.day?'active':''}">
        ${level<0?'—':top?level:'Yes'}<i style="height:${level<0?1:6+32*level/peak}px"></i><small>Day ${days[i]}</small></button>`).join('')}</div>
        <p class="muted">Assumes the wand is in hand. ${!wand.starter && isFinite(earliest)?'Including fusion, this step is available from day '+earliest+'.':''}</p>`;
}

function dialog(title, content, wide=false) {
    $('modal').classList.toggle('wide',wide);
    $('title').textContent=title;
    $('body').innerHTML=content;
    $('modal').showModal();
}
function builds() {
    dialog('Wand builds',`<p>Day ${mage.day} · Compare the earliest fusion day and the highest step of ${text(spell.name)}. Select a row to try it.</p>
        <div class="filters"><select id="buildFilter" aria-label="Fusion availability"><option value="">All builds</option><option value="now">Within reach</option><option value="later">Later</option></select>
        <select id="grade" aria-label="Crystal"><option value="">All crystals</option></select>
        <select id="order" aria-label="Order builds"><option value="day">Earliest fusion</option><option value="conductivity">Highest conductivity</option><option value="risk">Steadiest</option><option value="step">Highest step</option></select></div>
        <div id="buildList"></div>`,true);
    for(const k of new Set(all.map(w=>w.crystal))) option('grade',k,db.parts[k]);
    function compare() {
        const ready=$('buildFilter').value, grade=$('grade').value, key=$('order').value;
        const ws=all.filter(w=>(!ready||(ready==='now')===(w.day<=mage.day))&&(!grade||grade===w.crystal))
            .map(w=>({...w,step:highest(spell,mage,w)}));
        ws.sort((a,b)=>(['step','conductivity'].includes(key)?-1:1)*(a[key]-b[key]) || a.mana-b.mana);
        $('buildList').innerHTML=`<div class="legend"><span>${ws.length} builds</span><span>Day</span><span>Conduct.</span><span>Misfire</span><span>Max step</span></div>`+
            ws.map(w=>`<button class="build" data-wand="${code(w)}" aria-pressed="${code(w)===code(wand)}">${img(w)}
                <span class="${w.day<=mage.day?'ok':'muted'}">${isFinite(w.day)?w.day:'>1000'}</span>
                <span>${fmt(w.conductivity)}</span><span>×${fmt(w.risk)}</span><span>${w.step<0?'—':w.step}</span></button>`).join('');
        $('buildList').scrollTop=0;
    }
    for(const k of ['buildFilter','grade','order']) $(k).onchange=compare;
    compare();
}
function tune() {
    const adjust=(k,v,min,max,increment)=>`<label class="adjust">${cap(k)}
        <input type="range" data-adjust="${k}" min="${min}" max="${max}" step="${increment}" value="${v}">
        <output>${fmt(v)}${k==='composure'?'%':'×'}</output></label>`;
    dialog('Affinities & composure',`<p>Practice days follow /uzmagic preset. Set your elemental affinities separately. Lys also affects neutral wand fusion.</p>
        ${elements.map(e=>adjust(e,settings.affinity[e],.05,2,.05)).join('')}
        ${adjust('composure',settings.composure,0,100,1)}
        <p>Lower composure raises stamina drain and misfire chance. Nebel is included for testing. It cannot be trained by players.</p>
        <div class="line"><button id="normal">Defaults</button><button id="done" class="active">Done</button></div>`);
    $('body').querySelectorAll('[data-adjust]').forEach(el=>{
        el.oninput=()=>{
            const k=el.dataset.adjust, v=+el.value;
            if(k==='composure') settings.composure=v;
            else settings.affinity[k]=v;
            el.nextElementSibling.textContent=fmt(v)+(k==='composure'?'%':'×');
        };
    });
    $('normal').onclick=()=>$('body').querySelectorAll('[data-adjust]').forEach(el=>{
        el.value=el.dataset.adjust==='composure'?100:1;
        el.oninput();
    });
    $('done').onclick=()=>$('modal').close();
    $('modal').addEventListener('close',()=>{
        setWand(code(wand));
    },{once:true});
}
function notes() {
    dialog('Model notes',`<p><b>Practice</b> uses the server’s training curve for 0–1,000 full days, with full mana and stamina. The mage starts at 1× affinity in every element. Influx limits incoming mana, so it is separate from actual regeneration.</p>
        <p><b>Fusion</b> starts from a standard novice wand with ${db.novice} conductivity. Routes assume neutral crystals, all materials available, and refills between crafts. Prismatic bonuses only apply with a prismatic crystal. Fiery, Valkyrie and Finality parts require their respective mods. Select the DEBUG Progression Rod to include it in comparisons.</p>
        <p><b>Binding</b> checks the weakest step against wand conductivity. The spell list assumes the selected wand is already yours and all books are available. “Mage” means outflux or mana blocks the weakest form. “Wand” means it cannot bind.</p>
        <p><b>Step 0</b> is the weakest cast. “Fixed” means the spell has no stronger form. Base shows mana per cast or per second while held. The two bars compare required flux with wand conductivity and elemental outflux. Only the mana rate drains the reserve. Max step is the strongest setting that can start, even briefly. Use + to explore beyond the slider.</p>
        <p><b>Exhaustion</b> counts back-to-back casts, held ticks or whole seconds of upkeep before mana runs out or stamina spills into health. Misfires are shown separately. No regeneration, other active effects, hunger casting, target surcharges or incoming hits are simulated. Actual lifetimes can be shorter.</p>
        <p>Bundled defaults · ${db.spells.length} spells including Dimensional Doors · ${all.length} builds · Data ${text(db.hash.slice(0,10))}</p>`);
}
function setStep(n) {
    step=Math.max(0,Math.min(spell.cost.length-1,n));
    detail();
}
$('book').src='data:image/png;base64,'+db.book;
for (const k of keys) {
    $('parts').insertAdjacentHTML('beforeend',`<label>${cap(k)}<select id="${k}"></select></label>`);
    for (const v of new Set(db.wands.map(w=>w[k]))) option(k,v,db.parts[v]);
    $(k).onchange=()=>setWand(keys.map(k=>$(k).value).join('-'));
}
for (const t of tiers) option('tier',t,cap(t));
for (const e of elements) option('element',e,cap(e));
for (const k of ['search','tier','element','state']) $(k).oninput=()=>{
    list();
    $('list').scrollTop=0;
};
$('day').onchange=()=>setDay(+$('day').value);
$('strength').oninput=()=>setStep(+$('strength').value);
$('minus').onclick=()=>setStep(step-1);
$('plus').onclick=()=>setStep(step+1);
$('safe').onclick=()=>setStep(highest(spell,mage,wand));
$('browse').onclick=builds;
$('tune').onclick=tune;
$('notes').onclick=notes;
$('close').onclick=()=>$('modal').close();
$('reset').onclick=reset;
document.addEventListener('click',event=>{
    const button=event.target.closest('button');
    if (!button) return;
    const {day,wand:id,sort:field,id:selected}=button.dataset;
    if (day && !id) setDay(+day);
    if(day && id) $('day').value=day;
    if (id) {
        $('modal').close();
        setWand(id);
    }
    if (field) {
        direction=field===sort?-direction:field==='name'?1:-1;
        sort=field;
        list();
        $('list').scrollTop=0;
    }
    if (selected) {
        spell=byId(selected);
        $('list').querySelector('[aria-pressed=true]')?.setAttribute('aria-pressed','false');
        button.setAttribute('aria-pressed','true');
        setStep(0);
        if(window.innerWidth<=805) $('focus').scrollIntoView({block:'start'});
    }
    if (button.id==='clear') {
        $('search').value=$('tier').value=$('element').value=$('state').value='';
        list();
    }
});
reset();

$('progress').onclick=()=>{
    const milestones = [0,...days];
    dialog('Compare days',`<p>Day 0 uses the novice wand. Later days use the highest conductivity you could forge with all materials available. Select a row to try that build.</p>
        <div id="milestones">
        <div class="milestone muted"><span>Day</span><span>Wand</span><span>Builds</span><span>Bind</span><span>Cast</span><span>Max step</span></div>
        ${milestones.map(d=>{
            const m=mageAt(d,settings);
            const viable=all.filter(w=>w.day<=d).sort((a,b)=>b.conductivity-a.conductivity||a.risk-b.risk);
            const w=d && viable[0]?.conductivity>db.novice?viable[0]:starter;
            const max=highest(spell,m,w);
            return `<button class="milestone build" data-day="${d}" data-wand="${code(w)}"><span>${d}</span>
                ${w.starter?`<span class="tag">${image(w.icon)}Novice wand</span>`:img(w)}
                <span>${viable.length}</span><span>${db.spells.filter(s=>conducts(s,w,0)).length}</span>
                <span class="ok">${db.spells.filter(s=>highest(s,m,w)>=0).length}</span>
                <span class="gold">${max<0?'—':max}</span></button>`;
        }).join('')}</div>
        <p>Bind and cast count the whole spell list. Max step is for ${text(spell.name)}. Step 0 is the weakest form.</p>`,true);
};
