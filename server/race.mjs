// Server-owned drag race. Devices send controls only; distance, clock and rank are computed here.
export const TRACK=400
export const clamp=(n,lo,hi)=>Math.min(hi,Math.max(lo,n))
export function player(id,name,now){return {id,name:String(name||"موتورسوار").replace(/[^\p{L}\p{N} _-]/gu,"").trim().slice(0,18)||"موتورسوار",x:0,v:0,gear:1,last:now,seen:now,gas:false,shifted:0,finish:0,left:false}}
export function advance(p,now,start){
 if(!start||now<start||p.finish||p.left){p.last=now;return}
 let tick=Math.max(start,p.last)
 let elapsed=clamp((now-tick)/1000,0,4)
 p.last=now
 const top=[0,13,22,31,40,48][p.gear]
 while(elapsed>0){const dt=Math.min(elapsed,.05);elapsed-=dt
  p.v=clamp(p.v+(p.gas&&tick-p.seen<4000?Math.max(0,11-p.gear*.9)*(1-p.v/(top+2)): -7)*dt,0,top)
  p.x+=p.v*dt;tick+=dt*1000
  if(p.x>=TRACK){p.x=TRACK;p.finish=Math.round(tick);p.gas=false;break}
 }
}
export function control(p,action,now,start){
 advance(p,now,start);p.seen=now
 if(p.finish||p.left)return
 if(action==='gas')p.gas=true
 if(action==='brake')p.gas=false
 if(action==='shift'&&start&&now>=start&&p.gear<5&&p.v>=[0,10,18,26,34][p.gear]&&now-p.shifted>500){p.gear++;p.shifted=now}
}
export function league(score){return score>=165000?"الماس":score>=150000?"طلا":score>=130000?"نقره":"برنز"}
export function eliminate(r,now){
 if(r.mode!=="knockout"||!r.start||now<r.start+20000||r.ended)return
 const stage=Math.floor((now-r.start-20000)/12000)+1
 if(stage<=(r.eliminations||0))return
 const active=r.players.filter(p=>!p.left&&!p.finish)
 if(active.length>1){const last=active.sort((a,b)=>a.x-b.x)[0];last.left=true;last.eliminated=true;last.gas=false}
 r.eliminations=stage
}
export function standings(r){return [...r.players].sort((a,b)=>(a.left-b.left)||((a.finish||Infinity)-(b.finish||Infinity))||b.x-a.x)}
export function view(r,id,now){
 const ordered=standings(r)
 return {room:r.room,capacity:r.capacity,mode:r.mode||"drag",spectator:!r.players.some(p=>p.id===id),delay:r.start?Math.max(0,r.start-now):-1,track:TRACK,
  ended:r.ended||false,players:ordered.map((p,i)=>({name:p.name,slot:p.slot||String(r.players.indexOf(p)),eliminated:!!p.eliminated,league:p.finish?league(Math.max(1,180000-(p.finish-r.start))):"",x:p.x,speed:Math.round(p.v*3.6),gear:p.gear,me:p.id===id,finished:!!p.finish,left:p.left,rank:i+1,shift:p.gear<5&&p.v>=[0,10,18,26,34][p.gear]}))}
}
