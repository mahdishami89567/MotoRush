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
export function standings(r){return [...r.players].sort((a,b)=>(a.left-b.left)||((a.finish||Infinity)-(b.finish||Infinity))||b.x-a.x)}
export function view(r,id,now){
 const ordered=standings(r)
 return {room:r.room,capacity:r.capacity,delay:r.start?Math.max(0,r.start-now):-1,track:TRACK,
  ended:r.ended||false,players:ordered.map((p,i)=>({name:p.name,x:p.x,speed:Math.round(p.v*3.6),gear:p.gear,me:p.id===id,finished:!!p.finish,left:p.left,rank:i+1,shift:p.gear<5&&p.v>=[0,10,18,26,34][p.gear]}))}
}
