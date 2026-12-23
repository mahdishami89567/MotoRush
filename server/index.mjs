import {social} from "./social.mjs"
import {verifyReceipt} from "./receipts.mjs"
import {player,advance,control,standings,view,eliminate,league} from "./race.mjs"
const reply=(value,status=200)=>Response.json(value,{status,headers:{"Cache-Control":"no-store"}})
const fail=(status=400)=>reply({error:true},status)
export default {
 async fetch(req,env){
  const path=new URL(req.url).pathname
  if(path==="/health")return reply({version:5})
  if(req.method!=="POST" || Number(req.headers.get("content-length") || Infinity)>150000)return fail()
  const token=req.headers.get("Authorization")||""
  if(!/^Bearer [a-f0-9]{32}$/.test(token))return fail(401)
  const digest=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(token))
  const id=Array.from(new Uint8Array(digest),b=>b.toString(16).padStart(2,'0')).join('')
  const p=await req.json().catch(()=>null)
  if(!p || typeof p!=="object")return fail()
  if(path==="/receipt"){
   const receipt=await verifyReceipt(p.store,p.raw,p.signature)
   if(!receipt)return fail(422)
   // Atomic uniqueness: a signed purchase token belongs to one recovery identity.
   await env.DB.prepare("INSERT OR IGNORE INTO purchase_receipts VALUES (?,?,?,?,?)").bind(p.store,receipt.digest,id,receipt.amount,Date.now()).run()
   const record=await env.DB.prepare("SELECT owner,amount FROM purchase_receipts WHERE store=? AND digest=?").bind(p.store,receipt.digest).first()
   if(!record||record.owner!==id||record.amount!==receipt.amount)return fail(409)
   return reply({receipt:receipt.digest,amount:record.amount})
  }
  if(path==="/social")return social(env.DB,id,p,reply,fail)
  if(path==="/save"){
   if(!p.data || !Number.isSafeInteger(p.data.coins) || p.data.coins<0 || p.data.coins>10000000 || !Array.isArray(p.data.unlockedBikeIds) || p.data.unlockedBikeIds.length>100)return fail()
   await env.DB.prepare("INSERT OR REPLACE INTO saves VALUES (?,?,?)").bind(id,JSON.stringify(p.data),Date.now()).run()
   return reply({ok:true})
  }
  if(path==="/restore"){
   const r=await env.DB.prepare("SELECT data FROM saves WHERE id=?").bind(id).first()
   return r?reply({data:JSON.parse(r.data)}):fail(404)
  }
  if(path==="/delete"){
   await env.DB.batch([
    ...["scores","scores_v3","saves","rider_profiles"].map(t=>env.DB.prepare("DELETE FROM "+t+" WHERE id=?").bind(id)),
    env.DB.prepare("DELETE FROM friend_links WHERE owner=? OR friend=?").bind(id,id),
    env.DB.prepare("DELETE FROM player_reports WHERE reporter=? OR target=?").bind(id,id),env.DB.prepare("UPDATE teams SET owner='' WHERE owner=?").bind(id)
   ])
   return reply({ok:true})
  }
  const week=Math.floor((Date.now()+259200000)/604800000)
  if(path==="/rank"){
   const top=await env.DB.prepare("SELECT name,score FROM scores_v3 WHERE week=? ORDER BY score DESC LIMIT 20").bind(week).all()
   return reply({week,top:top.results.map(r=>({...r,league:league(r.score)})),day:Math.floor(Date.now()/86400000)})
  }
  if(path==="/race3"){
   const capacity=p.capacity===8?8:p.capacity===4?4:2
   const mode=p.mode==="knockout"&&capacity>=4?"knockout":"drag"
   const actions=["create","quick","join","sync","gas","brake","shift","leave","spectate","report"]
   if(!actions.includes(p.action))return fail()
   let room=p.room
   if(p.action==="create"||p.action==="quick"){
    if(p.action==="quick"){
     const queue=env.ROOM.get(env.ROOM.idFromName("queue-v3-"+capacity+"-"+mode))
     const response=await queue.fetch("https://room/",{method:"POST",body:JSON.stringify({action:"queue",capacity,id})})
     room=(await response.json()).room
    }else room=crypto.randomUUID().replaceAll("-","").slice(0,8)
   }
   if(typeof room!=="string"||!/^[0-9a-f]{8}$/.test(room))return fail()
   const stub=env.ROOM.get(env.ROOM.idFromName("v3-"+room))
   return stub.fetch("https://room/",{method:"POST",body:JSON.stringify({action:p.action,capacity,room,id,name:p.name,week,v3:true,mode,target:p.target})})
  }
  if(path==="/board"){
   if(p.submit===true)return fail(409) // Legacy unverified records are read-only.
   const top=await env.DB.prepare("SELECT name,score FROM scores WHERE week=? ORDER BY score DESC LIMIT 20").bind(week).all()
   return reply({week,top:top.results})
  }
  if(path==="/ride"){
   const room=p.action==="create"?crypto.randomUUID().replaceAll("-","").slice(0,8):p.room
   if(!/^[0-9a-f]{8}$/.test(room))return fail()
   const stub=env.ROOM.get(env.ROOM.idFromName(room))
   return stub.fetch("https://room/",{method:"POST",body:JSON.stringify({...p,id,room})})
  }
  return fail(404)
 }
}
export class RideRoom{
 constructor(ctx,env){this.ctx=ctx;this.env=env}
 async alarm(){await this.ctx.storage.deleteAll()}
 async fetch(req){
  const payload=await req.json()
  const {action,id,room,x,finish}=payload
  if(action==="queue"||payload.v3)return this.race(payload)
  const now=Date.now()
  return this.ctx.blockConcurrencyWhile(async()=>{
   const s=this.ctx.storage
   let r=await s.get("race")
   if(action==="create"&&!r){
    r={ids:[id],dist:[0,0],start:0,win:null}
    await s.setAlarm(now+600000)
   }
   if(!r)return fail(404)
   if(action==="join"&&r.ids.length===1&&id!==r.ids[0]){
    r.ids.push(id);r.start=now+4000
   }
   const i=r.ids.indexOf(id)
   if(i<0)return fail(409)
   if(action==="leave"){await s.deleteAll();return reply({ok:true})}
   if(r.start && now>=r.start && Number.isFinite(x)){
    r.dist[i]=Math.max(0,Math.min(1000,x))
    if(finish===true&&r.win===null&&x>100&&now-r.start>3000)r.win=i
   }
   await s.put("race",r)
   return reply({room,delay:r.start?Math.max(0,r.start-now):-1,x:r.dist[1-i],result:r.win===null?0:r.win===i?1:2})
  })
 }
 async race(p){
  const s=this.ctx.storage,now=Date.now()
  return this.ctx.blockConcurrencyWhile(async()=>{
   if(p.action==="queue"){
    let q=await s.get("queue")
    if(!q||now-q.at>30000||q.ids.length>=p.capacity){
     q={room:crypto.randomUUID().replaceAll("-","").slice(0,8),ids:[],at:now}
    }
    if(!q.ids.includes(p.id))q.ids.push(p.id)
    await s.put("queue",q);await s.setAlarm(now+60000)
    return reply({room:q.room})
   }
   let r=await s.get("race3")
   if(!r&&["create","quick"].includes(p.action)){
    r={room:p.room,capacity:p.capacity,mode:p.mode||"drag",players:[],start:0,created:now,ended:false}
    await s.setAlarm(now+900000)
   }
   if(!r)return fail(404)
   let me=r.players.find(v=>v.id===p.id)
   if(!me&&["join","quick","create"].includes(p.action)&&!r.start&&r.players.length<r.capacity){
    me=player(p.id,p.name,now);me.slot=crypto.randomUUID().slice(0,8);r.players.push(me)
    if(r.players.length===r.capacity)r.start=now+5000
   }
   if(p.action==="spectate")return reply(view(r,p.id,now))
   if(!me)return fail(409)
   if(p.action==="report"){
    const target=r.players.find((v,i)=>(v.slot||String(i))===p.target)
    if(!target||target.id===p.id)return fail()
    await this.env.DB.prepare("INSERT OR IGNORE INTO player_reports VALUES (?,?,?,?,?)").bind(r.room,p.id,target.id,now,"cheating").run()
    return reply({ok:true})
   }
   if(me.lastRequest&&now-me.lastRequest<120&&p.action!=="leave")return reply(view(r,p.id,now))
   me.lastRequest=now
   // Only advance by server time. Polling faster cannot accelerate the bike.
   for(const v of r.players)advance(v,now,r.start)
   if(p.action==="leave"){
    me.left=true;me.gas=false
    if(!r.start)r.players=r.players.filter(v=>!v.left)
   }else if(!r.ended)control(me,p.action,now,r.start)
   if(r.start&&now>r.start+30000)for(const v of r.players)if(!v.finish&&now-v.seen>30000){v.left=true;v.gas=false}
   eliminate(r,now)
   if(r.start&& (now>r.start+180000||r.players.every(v=>v.finish||v.left)))r.ended=true
   // A signed-in rider's result is derived only from this room's server simulation.
   for(const v of r.players)if(v.finish&&!v.recorded){
    const score=Math.max(1,180000-(v.finish-r.start))
    await this.env.DB.prepare("INSERT INTO scores_v3 VALUES (?,?,?,?) ON CONFLICT(week,id) DO UPDATE SET score=max(score,excluded.score),name=excluded.name").bind(p.week,v.id,v.name,score).run()
    v.recorded=true
   }
   if(!r.players.length){await s.deleteAll();return reply({ok:true})}
   await s.put("race3",r)
   return reply(view(r,p.id,now))
  })
 }

}
