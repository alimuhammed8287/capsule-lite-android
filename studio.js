const $=id=>document.getElementById(id);
const node=(tag,cls,text)=>{const e=document.createElement(tag);if(cls)e.className=cls;if(text!==undefined)e.textContent=text;return e};
const styleDefaults={radius:19,spacing:12,type:15,navwidth:290,buttonheight:49,opacity:50,accent:'#5559ce',titleColor:'#202942'};
const defaults={theme:'light',blur:24,solid:false,group:true,autoExpand:false,sort:'time',direction:'desc',...styleDefaults};
let prefs={...defaults};try{Object.assign(prefs,JSON.parse(localStorage.getItem('capsule-preview')||'{}'))}catch{}
let page='all',expanded=new Set(),queries={all:'',archive:''};
const samples=[
{app:'WhatsApp',initial:'W',color:'#18865f',title:'Project group',text:'The updated designs are ready for review.',minutes:2},
{app:'Gmail',initial:'M',color:'#bd4944',title:'Delivery update',text:'Your package arrives today.',minutes:18},
{app:'WhatsApp',initial:'W',color:'#18865f',title:'Ali',text:'Can we review the new layout?',minutes:42},
{app:'Maps',initial:'M',color:'#356fc2',title:'Route updated',text:'Turn right in 250 m · Oak Street',minutes:75},
{app:'Gmail',initial:'M',color:'#bd4944',title:'Weekly summary',text:'Your weekly activity report is ready.',minutes:1500}
];
function save(){try{localStorage.setItem('capsule-preview',JSON.stringify(prefs))}catch{}}
function updateStyle(){
const s=document.querySelector('.screen');
document.body.classList.toggle('dark',prefs.theme==='dark');
document.body.classList.toggle('clear',prefs.solid);
document.documentElement.style.setProperty('--blur',prefs.blur+'px');
['radius','spacing','type','navwidth','buttonheight'].forEach(k=>s.style.setProperty('--'+k,prefs[k]+'px'));
s.style.setProperty('--glass-alpha',prefs.opacity/100);
s.style.setProperty('--accent',prefs.accent);s.style.setProperty('--title-color',prefs.titleColor);
document.querySelectorAll('[data-theme-switch]').forEach(b=>b.setAttribute('aria-checked',String(prefs.theme==='dark')));
}
const appGlyphs={
WhatsApp:'<path d="M20 11.5a8 8 0 0 1-11.8 7L4 20l1.6-4A8 8 0 1 1 20 11.5Z"/><path d="M9 8c.4 3 2.8 5.4 6 6l1.2-1.5-2.4-1.2-1 1c-1.2-.6-2-1.4-2.5-2.5l1-1L10 7Z"/>',
Gmail:'<rect x="3" y="5.5" width="18" height="13" rx="2.5"/><path d="m4 8 8 6 8-6"/>',
Maps:'<path d="M19 9.5c0 4.7-7 11-7 11s-7-6.3-7-11a7 7 0 1 1 14 0Z"/><circle cx="12" cy="9.5" r="2.5"/>'
};
function icon(item){const e=node('span','appicon');e.style.background=item.color;e.setAttribute('aria-hidden','true');e.innerHTML='<svg viewBox="0 0 24 24">'+(appGlyphs[item.app]||'<circle cx="12" cy="12" r="7"/>')+'</svg>';return e}
function when(m){return m<60?m+' min ago':m<1440?Math.floor(m/60)+' hr ago':'Yesterday'}
function notice(item){
const e=node('article','notice glass notice-card'),top=node('div','notice-top'),t=node('div','notice-text'),meta=node('div','meta');
const key=page+item.app+item.title,openByDefault=prefs.autoExpand;
const isOpen=expanded.has(key)?!openByDefault:openByDefault;
meta.append(node('span','',item.app),node('span','time',when(item.minutes)));
t.append(meta,node('h3','',item.title));top.append(icon(item),t);
const open=node('button','notice-open','Open');open.type='button';open.setAttribute('aria-label','Open '+item.app);
open.onclick=()=>{open.textContent='Opened';open.disabled=true};
top.append(open);e.append(top);
const details=node('div','notice-details');details.hidden=!isOpen;
details.append(node('p','',item.text));
const actions=node('div','notice-actions');
['Mark read','Dismiss'].forEach(label=>{const b=node('button','notice-action',label);b.type='button';b.onclick=()=>{if(label==='Dismiss')e.remove();else{b.textContent='Read';b.disabled=true}};actions.append(b)});
details.append(actions);e.append(details);
const expand=node('button','notice-expand',isOpen?'Show less':'Show more');expand.type='button';expand.setAttribute('aria-expanded',String(isOpen));
expand.onclick=()=>{const next=details.hidden;details.hidden=!next;if(next===openByDefault)expanded.delete(key);else expanded.add(key);expand.textContent=next?'Show less':'Show more';expand.setAttribute('aria-expanded',String(next))};
e.append(expand);return e;
}
function selectField(parent,label,key,options){
const row=node('label','field'),select=node('select');
row.append(node('span','',label),select);
options.forEach(([v,t])=>{const o=node('option','',t);o.value=v;select.append(o)});
select.value=prefs[key];select.onchange=()=>{prefs[key]=select.value;save();if(key==='sort')render()};
parent.append(row);
}
function switchField(parent,label,key,after){
const row=node('label','field'),input=node('input','switch');input.type='checkbox';input.checked=prefs[key];
row.append(node('span','',label),input);input.onchange=()=>{prefs[key]=input.checked;save();if(after)after()};parent.append(row);
}
function panel(title){const p=node('section','panel');p.append(node('h3','',title));return p}
function settings(c){
const org=panel('Notification layout');
switchField(org,'Group notifications','group');
switchField(org,'Expand notifications automatically','autoExpand',()=>{expanded.clear()});
selectField(org,'Sort by','sort',[['time','Time'],['app','App name']]);
selectField(org,'Order','direction',prefs.sort==='app'?[['desc','A to Z'],['asc','Z to A']]:[['desc','Newest first'],['asc','Oldest first']]);
c.append(org);
const appearance=panel('Appearance');
switchField(appearance,'Reduce transparency','solid',updateStyle);
const blur=node('label','edit-field');blur.append(node('span','','Glass blur'),node('output','',prefs.blur+' px'));
const bi=node('input');bi.type='range';bi.min=0;bi.max=40;bi.value=prefs.blur;bi.oninput=()=>{prefs.blur=Number(bi.value);blur.querySelector('output').textContent=prefs.blur+' px';updateStyle();save()};blur.append(bi);appearance.append(blur);c.append(appearance);
const visual=panel('Visual editor');
const fields=[['radius','Corner radius',0,36,'px'],['spacing','Card padding',4,24,'px'],['type','Notification title size',12,24,'px'],['navwidth','Navigation width',160,400,'px'],['buttonheight','Navigation button height',40,64,'px'],['opacity','Glass opacity',10,100,'%'],['accent','Accent color'],['titleColor','Heading color']];
fields.forEach(([key,label,min,max,unit])=>{
const row=node('label','edit-field'),out=node('output','',prefs[key]+(unit||'')),input=node('input');
input.type=min===undefined?'color':'range';input.value=prefs[key];if(min!==undefined){input.min=min;input.max=max;input.step=1}
input.oninput=()=>{prefs[key]=min===undefined?input.value:Number(input.value);out.textContent=prefs[key]+(unit||'');updateStyle();save()};
row.append(node('span','',label),out,input);visual.append(row);
});c.append(visual);
const actions=panel('Design file'),exportButton=node('button','reset','Export design JSON'),reset=node('button','reset','Reset settings');
exportButton.onclick=()=>{const url=URL.createObjectURL(new Blob([JSON.stringify({format:'capsule-design-v1',settings:prefs},null,2)],{type:'application/json'}));const a=node('a');a.href=url;a.download='capsule-design.json';a.click();URL.revokeObjectURL(url)};
reset.onclick=()=>{prefs={...defaults,theme:prefs.theme};save();render()};actions.append(exportButton,reset);c.append(actions);
}
function render(){
updateStyle();
document.querySelectorAll('[data-page]').forEach(b=>{b.classList.toggle('active',b.dataset.page===page);b.setAttribute('aria-current',b.dataset.page===page?'page':'false')});
const c=$('content');c.replaceChildren();c.scrollTop=0;
$('title').textContent=page==='all'?'Notification Manager':page==='archive'?'Panel Archive':'Settings';
if(page==='settings'){settings(c);return}
const archive=page==='archive',search=node('div','search glass');search.innerHTML='<svg class="icon"><use href="#search"/></svg>';
const input=node('input');input.placeholder=archive?'Search archived notifications':'Search notifications';input.setAttribute('aria-label',input.placeholder);input.value=queries[page];search.append(input);c.append(search);
const list=node('div');c.append(list);
function fill(){
list.replaceChildren();const q=input.value.trim().toLowerCase();
let rows=samples.filter((x,i)=>(!archive||i!==0)&&(x.app+' '+x.title+' '+x.text).toLowerCase().includes(q));
const sign=prefs.direction==='desc'?1:-1;rows.sort((a,b)=>prefs.sort==='app'?-sign*a.app.localeCompare(b.app)||a.minutes-b.minutes:sign*(a.minutes-b.minutes));
if(!rows.length){list.append(node('div','empty','No notifications found'));return}
if(!prefs.group){rows.forEach(x=>list.append(notice(x)));return}
const groups=new Map();rows.forEach(x=>{const key=prefs.sort==='app'?x.app:x.minutes<1440?'Today':'Yesterday';if(!groups.has(key))groups.set(key,[]);groups.get(key).push(x)});
groups.forEach((items,key)=>{
if(prefs.sort==='app'){
const box=node('div','group glass'),head=node('button','group-head'),id=page+key;
head.append(icon(items[0]),node('span','',key),node('span','count',items.length+' alerts'));
head.setAttribute('aria-expanded',String(expanded.has(id)));head.onclick=()=>{expanded.has(id)?expanded.delete(id):expanded.add(id);fill()};box.append(head);if(expanded.has(id))items.forEach(x=>box.append(notice(x)));list.append(box);
}else{list.append(node('div','section',key));items.forEach(x=>list.append(notice(x)))}
});
}
input.oninput=()=>{queries[page]=input.value;fill()};fill();
}
function go(next){if(next!==page){page=next;render()}}
document.querySelectorAll('[data-page]').forEach(b=>b.onclick=()=>go(b.dataset.page));
document.querySelectorAll('[data-theme-switch]').forEach(b=>{
let drag=null,suppressClick=false;
function setTheme(dark){prefs.theme=dark?'dark':'light';save();updateStyle()}
b.addEventListener('pointerdown',e=>{if(!e.isPrimary||e.button!==0)return;drag={id:e.pointerId,x:e.clientX,initial:prefs.theme==='dark'?34:0,offset:0,moved:false};b.setPointerCapture(e.pointerId)});
b.addEventListener('pointermove',e=>{if(!drag||e.pointerId!==drag.id)return;const dx=e.clientX-drag.x;if(Math.abs(dx)>4)drag.moved=true;if(!drag.moved)return;b.classList.add('dragging');drag.offset=Math.max(0,Math.min(34,drag.initial+dx));b.style.setProperty('--drag-x',drag.offset+'px')});
function finish(e,cancel){if(!drag||e.pointerId!==drag.id)return;const d=drag;drag=null;b.classList.remove('dragging');b.style.removeProperty('--drag-x');if(d.moved&&!cancel){suppressClick=true;setTheme(d.offset>=17)}}
b.addEventListener('pointerup',e=>finish(e,false));b.addEventListener('pointercancel',e=>finish(e,true));b.addEventListener('lostpointercapture',e=>finish(e,true));
b.onclick=e=>{if(suppressClick){suppressClick=false;return}setTheme(prefs.theme!=='dark')};
});
const screen=document.querySelector('.screen'),pages=['all','archive','settings'];
let start=null;
screen.addEventListener('touchstart',e=>{if(e.touches.length===1&&!e.target.closest('input,select,button,label'))start=[e.touches[0].clientX,e.touches[0].clientY]},{passive:true});
screen.addEventListener('touchend',e=>{if(!start)return;const dx=e.changedTouches[0].clientX-start[0],dy=e.changedTouches[0].clientY-start[1];start=null;if(Math.abs(dx)>55&&Math.abs(dx)>Math.abs(dy)*1.5){const i=pages.indexOf(page)+(dx<0?1:-1);if(pages[i])go(pages[i])}},{passive:true});
screen.addEventListener('touchcancel',()=>{start=null},{passive:true});
render();
