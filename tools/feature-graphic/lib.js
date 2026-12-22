const C={ink:'#0A1220',night:'#0E1B33',pea:'#123A44',pea2:'#1C5458',sage:'#7F9A72',olive:'#5E6B34',cream:'#EFE0BC',gold:'#D4AF37',pale:'#F0DCA0',deep:'#8A6D1F',verm:'#C4532F',rose:'#D9937A',sky:'#A8C9CB'};
let out='';const add=s=>out+=s;
const f=n=>n.toFixed(1);
function crom(p,n=18){let r=[];for(let i=0;i<p.length-1;i++){const a=p[i-1]||p[i],b=p[i],c=p[i+1],d=p[i+2]||c;for(let k=0;k<n;k++){const t=k/n,t2=t*t,t3=t2*t;r.push([0,1].map(j=>.5*(2*b[j]+(c[j]-a[j])*t+(2*a[j]-5*b[j]+4*c[j]-d[j])*t2+(3*b[j]-a[j]-3*c[j]+d[j])*t3)))}}r.push(p[p.length-1]);return r}
// variable-width whiplash: w(t)
function whip(p,w,fill,stroke='none',sw=0,op=1){const q=crom(p),L=[],R=[];q.forEach((a,i)=>{const b=q[Math.min(i+1,q.length-1)],z=q[Math.max(i-1,0)];let dx=b[0]-z[0],dy=b[1]-z[1],m=Math.hypot(dx,dy)||1;const h=w(i/(q.length-1))/2;L.push([a[0]-dy/m*h,a[1]+dx/m*h]);R.unshift([a[0]+dy/m*h,a[1]-dx/m*h])});
return `<path d="M${L.concat(R).map(a=>f(a[0])+' '+f(a[1])).join('L')}Z" fill="${fill}" stroke="${stroke}" stroke-width="${sw}" stroke-linejoin="round" opacity="${op}"/>`}
// spiral points: centre, r, start angle deg, turns, dir
function curl(x,y,r,a,t,d=1){const o=[];for(let i=0;i<=t*10;i++){const u=i/(t*10),R=r*(1-.82*u),A=(a+d*36*i)*Math.PI/180;o.push([x+R*Math.cos(A),y+R*Math.sin(A)])}return o}
const swell=(a,b)=>t=>a+(b-a)*Math.sin(Math.PI*t);const thin=(a,b)=>t=>a+(b-a)*t;
const at=(x,y,r,s,g,sx=1)=>`<g transform="translate(${x} ${y}) rotate(${r}) scale(${s*sx} ${s})">${g}</g>`;
function petal(l,w,c,fill,ln=C.ink,vein='#B98A5A'){// points up, tip recurves by c
return `<path d="M0 0C${-w} ${-l*.3} ${-w*.9} ${-l*.75} ${c} ${-l}C${w*.75} ${-l*.78} ${w} ${-l*.32} 0 0Z" fill="${fill}" stroke="${ln}" stroke-width="3" stroke-linejoin="round"/><path d="M0 ${-l*.1}C${-w*.15} ${-l*.4} ${-w*.05} ${-l*.7} ${c*.8} ${-l*.9}" fill="none" stroke="${vein}" stroke-width="1.6"/><path d="M${-w*.18} ${-l*.18}Q${-w*.45} ${-l*.45} ${-w*.25} ${-l*.7}M${w*.18} ${-l*.18}Q${w*.45} ${-l*.45} ${w*.3} ${-l*.68}" fill="none" stroke="${vein}" stroke-width="1" opacity=".7"/>`}
function lily(pal=['#D8C08E','#EFE0BC','#F8EFD6']){let g='';
[[-52,92,24,-16],[52,92,24,16]].forEach(a=>g+=at(0,0,a[0],1,petal(a[1],a[2],a[3],pal[0])));
[[-27,108,27,-12],[27,108,27,12]].forEach(a=>g+=at(0,0,a[0],1,petal(a[1],a[2],a[3],pal[1])));
for(const a of [-16,-6,6,16]){g+=at(0,0,a,1,`<path d="M0 -20Q${a/3} -80 0 -122" fill="none" stroke="${C.olive}" stroke-width="2.4"/><ellipse cx="0" cy="-125" rx="7" ry="3.6" fill="${C.verm}" stroke="${C.ink}" stroke-width="1.5"/>`)}
g+=at(0,0,0,1,petal(88,27,5,pal[2]));
g+=`<path d="M-9 -8Q0 -20 9 -8Q8 16 0 22Q-8 16 -9 -8Z" fill="${C.sage}" stroke="${C.ink}" stroke-width="2.5"/>`;return g}
const bud=()=>`<path d="M0 0C-17 -18 -13 -52 3 -76C16 -50 16 -18 0 0Z" fill="${C.cream}" stroke="${C.ink}" stroke-width="3"/><path d="M0 -4C-4 -26 -2 -46 3 -68" fill="none" stroke="#B98A5A" stroke-width="1.5"/><path d="M-9 -12Q0 -24 9 -12Q7 6 0 10Q-7 6 -9 -12Z" fill="${C.sage}" stroke="${C.ink}" stroke-width="2.5"/>`;
const leaf=(l,w,c=0,fill=C.olive)=>`<path d="M0 0C${-w} ${-l*.35} ${-w*.5+c} ${-l*.75} ${c*2} ${-l}C${w*.6+c} ${-l*.7} ${w} ${-l*.3} 0 0Z" fill="${fill}" stroke="${C.ink}" stroke-width="3"/><path d="M0 -6Q${c*.4} ${-l*.5} ${c*1.8} ${-l*.9}" stroke="${C.sage}" stroke-width="1.8" fill="none"/>`;
const GL={SUN:'☉',MOON:'☽',MERCURY:'☿',VENUS:'♀',MARS:'♂',JUPITER:'♃',SATURN:'♄',URANUS:'♅',NEPTUNE:'♆',PLUTO:'♇'};
const Z='♈♉♊♋♌♍♎♏♐♑♒♓';
const SKY={asc:88.23,mc:334.31,p:{SUN:270.66,MOON:74.26,MERCURY:265.16,VENUS:224.27,MARS:157.98,JUPITER:146.52,SATURN:7.59,URANUS:63.21,NEPTUNE:.67,PLUTO:304.32}};
const pol=(cx,cy,r,lon)=>{const a=(180+lon-SKY.asc)*Math.PI/180;return[cx+r*Math.cos(a),cy-r*Math.sin(a)]};
const tx=(x,y,s,t,fill,fam='Cor',ex='')=>`<text x="${f(x)}" y="${f(y)}" font-size="${s}" font-family="${fam}" fill="${fill}" text-anchor="middle" ${ex}>${t}</text>`;
function seg(cx,cy,r0,r1,a,b,fill,ex=''){const p=[pol(cx,cy,r1,a),pol(cx,cy,r1,b),pol(cx,cy,r0,b),pol(cx,cy,r0,a)];return `<path d="M${p[0].map(f)}A${r1} ${r1} 0 0 0 ${p[1].map(f)}L${p[2].map(f)}A${r0} ${r0} 0 0 1 ${p[3].map(f)}Z" fill="${fill}" ${ex}/>`}
// zodiac halo: flat litho enamel band
function halo(cx,cy,r0,r1){let g='';const el=[C.verm,C.olive,'#CFB56C','#2F7076'];for(let i=0;i<12;i++){g+=seg(cx,cy,r0,r1,i*30,i*30+30,el[i%4],`stroke="${C.ink}" stroke-width="3"`);const p=pol(cx,cy,(r0+r1)/2,i*30+15),s=(r1-r0);g+=tx(p[0],p[1]+s*.25,s*.72,Z[i]+'\uFE0E',i%4==2?C.ink:C.cream,'Sym')}
g+=`<circle cx="${cx}" cy="${cy}" r="${r1+5}" fill="none" stroke="${C.gold}" stroke-width="5"/><circle cx="${cx}" cy="${cy}" r="${r0-4}" fill="none" stroke="${C.gold}" stroke-width="4"/><circle cx="${cx}" cy="${cy}" r="${r1+11}" fill="none" stroke="${C.ink}" stroke-width="3"/>`;return g}
function moon(cx,cy,r,elong){// lit limb: waxing = right (N hemisphere)
const k=Math.cos(elong*Math.PI/180),rx=Math.abs(k)*r,gib=k<0;
return `<circle cx="${cx}" cy="${cy}" r="${r}" fill="#26405A"/><path d="M${cx} ${cy-r}A${r} ${r} 0 0 1 ${cx} ${cy+r}A${rx} ${r} 0 0 ${gib?1:0} ${cx} ${cy-r}Z" fill="url(#mg)"/><circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="${C.ink}" stroke-width="4"/><circle cx="${cx}" cy="${cy}" r="${r+5}" fill="none" stroke="${C.gold}" stroke-width="3"/>`}
const defs=`<defs><radialGradient id="mg" cx="60%" cy="40%"><stop offset="0" stop-color="#FFF8E2"/><stop offset="1" stop-color="#E3CD9A"/></radialGradient>
<linearGradient id="gd" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${C.pale}"/><stop offset=".5" stop-color="${C.gold}"/><stop offset="1" stop-color="#A9852B"/></linearGradient>
<radialGradient id="bg" gradientUnits="userSpaceOnUse" cx="412" cy="480" r="1150"><stop offset="0" stop-color="#1F5A60"/><stop offset=".38" stop-color="#143C4B"/><stop offset="1" stop-color="#0D1428"/></radialGradient>
<filter id="paper"><feTurbulence type="fractalNoise" baseFrequency=".8" numOctaves="2" seed="4"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 .95 0 0 0 0 .8 0 0 0 .35 -.12"/></filter>
<filter id="glow" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="9"/></filter></defs>`;
function done(){document.body.innerHTML=`<svg xmlns="http://www.w3.org/2000/svg" width="824" height="1830" viewBox="0 0 824 1830">${defs}${out}<rect width="824" height="1830" filter="url(#paper)" opacity=".28"/></svg>`}
// card back
function back(x,y,w,h){const s=w/240;let g=`<rect width="240" height="${h/s}" rx="12" fill="#123A44" stroke="${C.ink}" stroke-width="3"/>`;const H=h/s;
g+=`<rect x="9" y="9" width="222" height="${H-18}" rx="8" fill="none" stroke="url(#gd)" stroke-width="3.5"/>`;
const half=()=>{let q='';for(const m of [1,-1]){q+=`<g transform="translate(120 0) scale(${m} 1)">`+whip([[0,H/2-52],[-30,H/2-72],[-78,H/2-78],[-90,H/2-116],[-74,H/2-152],[-34,H/2-150],[-10,H/2-112],[0,H/2-98]],thin(8,1.5),C.gold,C.ink,1.5)+whip([[-88,H/2-100],[-99,H/2-70],[-96,H/2-30],[-98,H/2+2]],thin(2,6),C.gold,C.ink,1.2)+at(-84,H/2-112,-28,.42,leaf(80,22,6,C.sage))+at(-62,H/2-77,150,.42,leaf(70,20,-5,C.sage))+`</g>`}
q+=at(120,H/2-108,0,.62,lily());return q};
g+=half()+`<g transform="rotate(180 120 ${H/2})">${half()}</g>`;
g+=`<circle cx="120" cy="${H/2}" r="52" fill="${C.night}" stroke="${C.gold}" stroke-width="5"/>`;for(let i=0;i<16;i++)g+=at(120,H/2,i*22.5,1,`<path d="M-5 -24L0 ${i%2?-36:-46}L5 -24Z" fill="${i%2?C.verm:C.gold}"/>`);
g+=`<circle cx="120" cy="${H/2}" r="25" fill="${C.pale}" stroke="${C.ink}" stroke-width="2.5"/><path d="M120 ${H/2-25}A25 25 0 0 1 120 ${H/2+25}A34 34 0 0 0 120 ${H/2-25}Z" fill="${C.sky}" stroke="${C.ink}" stroke-width="2"/>`;
return `<g transform="translate(${x} ${y}) scale(${s})">${g}</g>`}
