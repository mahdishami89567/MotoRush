const reply=(value,status=200)=>Response.json(value,{status,headers:{"Cache-Control":"no-store"}})
const fail=(status=400)=>reply({error:true},status)
export default {
 async fetch(req,env){
  const path=new URL(req.url).pathname
  if(path==="/health")return reply({version:2})
  if(req.method!=="POST" || Number(req.headers.get("content-length") || Infinity)>150000)return fail()
  const token=req.headers.get("Authorization")||""
  if(!/^Bearer [a-f0-9]{32}$/.test(token))return fail(401)
  const digest=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(token))
  const id=Array.from(new Uint8Array(digest),b=>b.toString(16).padStart(2,'0')).join('')
  const p=await req.json().catch(()=>null)
  if(!p || typeof p!=="object")return fail()
  if(path==="/save"){
   if(!p.data || typeof p.data.coins!=="number" || !Array.isArray(p.data.unlockedBikeIds))return fail()
   await env.DB.prepare("INSERT OR REPLACE INTO saves VALUES (?,?,?)").bind(id,JSON.stringify(p.data),Date.now()).run()
   return reply({ok:true})
  }
  if(path==="/restore"){
   const r=await env.DB.prepare("SELECT data FROM saves WHERE id=?").bind(id).first()
   return r?reply({data:JSON.parse(r.data)}):fail(404)
  }
  if(path==="/delete"){
   await env.DB.batch(["scores","saves"].map(t=>env.DB.prepare("DELETE FROM "+t+" WHERE id=?").bind(id)))
   return reply({ok:true})
  }
  const week=Math.floor((Date.now()+259200000)/604800000)
  if(path==="/board"){
   if(p.submit===true){
    if(!Number.isInteger(p.score)||p.score<=0||p.score>500000)return fail()
    const name=String(p.name||"").replace(/[^a-z0-9\u0621-\u063A\u0641-\u064A\u067E\u0686\u0698\u06AF\u06CC\u06A9 ]/gi,"").trim().slice(0,18)||"موتورسوار"
    await env.DB.prepare("INSERT INTO scores VALUES (?,?,?,?) ON CONFLICT(week,id) DO UPDATE SET score=max(score,excluded.score),name=excluded.name").bind(week,id,name,p.score).run()
   }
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
 constructor(ctx){this.ctx=ctx}
 async alarm(){await this.ctx.storage.deleteAll()}
 async fetch(req){
  const {action,id,room,x,finish}=await req.json()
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
}
