const safeName=(name,fallback="موتورسوار")=>String(name||"").replace(/[^\p{L}\p{N} _-]/gu,"").trim().slice(0,18)||fallback
const newCode=()=>crypto.randomUUID().replaceAll("-","").slice(0,10)
const validCode=code=>typeof code==="string"&&/^[a-f0-9]{10}$/.test(code)
// Only public invitation codes and display names are returned. Recovery tokens never leave the client.
export async function social(db,id,p,reply,fail){
 const actions=["profile","friendAdd","friendRemove","teamCreate","teamJoin","teamLeave"]
 if(!actions.includes(p.action))return fail()
 let user=await db.prepare("SELECT code,name,team FROM rider_profiles WHERE id=?").bind(id).first()
 if(!user){
  for(let i=0;i<3&&!user;i++){
   await db.prepare("INSERT OR IGNORE INTO rider_profiles VALUES (?,?,?,NULL)").bind(id,newCode(),safeName(p.name)).run()
   user=await db.prepare("SELECT code,name,team FROM rider_profiles WHERE id=?").bind(id).first()
  }
 }
 if(!user)return fail(503)
 if(p.action==="profile")await db.prepare("UPDATE rider_profiles SET name=? WHERE id=?").bind(safeName(p.name,user.name),id).run()
 if(p.action==="friendAdd"||p.action==="friendRemove"){
  if(!validCode(p.code))return fail()
  const friend=await db.prepare("SELECT id FROM rider_profiles WHERE code=?").bind(p.code).first()
  if(!friend||friend.id===id)return fail(404)
  if(p.action==="friendRemove")await db.prepare("DELETE FROM friend_links WHERE owner=? AND friend=?").bind(id,friend.id).run()
  else await db.prepare("INSERT OR IGNORE INTO friend_links SELECT ?,? WHERE (SELECT count(*) FROM friend_links WHERE owner=?)<50").bind(id,friend.id,id).run()
 }
 if(p.action==="teamCreate"){
  if(user.team)return fail(409)
  const code=newCode()
  await db.batch([
   db.prepare("INSERT INTO teams VALUES (?,?,?,?)").bind(code,id,safeName(p.teamName,"باشگاه موتوراش"),Date.now()),
   db.prepare("UPDATE rider_profiles SET team=? WHERE id=? AND team IS NULL").bind(code,id)
  ])
 }
 if(p.action==="teamJoin"){
  if(!validCode(p.code)||user.team)return fail(409)
  const changed=await db.prepare("UPDATE rider_profiles SET team=? WHERE id=? AND team IS NULL AND EXISTS(SELECT 1 FROM teams WHERE code=?) AND (SELECT count(*) FROM rider_profiles WHERE team=?)<30").bind(p.code,id,p.code,p.code).run()
  if(!changed.meta?.changes)return fail(409)
 }
 if(p.action==="teamLeave"){
  await db.prepare("UPDATE rider_profiles SET team=NULL WHERE id=?").bind(id).run()
  if(user.team)await db.prepare("DELETE FROM teams WHERE code=? AND NOT EXISTS(SELECT 1 FROM rider_profiles WHERE team=?)").bind(user.team,user.team).run()
 }
 user=await db.prepare("SELECT code,name,team FROM rider_profiles WHERE id=?").bind(id).first()
 const friends=await db.prepare("SELECT p.code,p.name FROM friend_links f JOIN rider_profiles p ON f.friend=p.id WHERE f.owner=? ORDER BY p.name LIMIT 50").bind(id).all()
 let team=null
 if(user.team){
  const t=await db.prepare("SELECT code,name FROM teams WHERE code=?").bind(user.team).first()
  if(t){const members=await db.prepare("SELECT code,name FROM rider_profiles WHERE team=? LIMIT 30").bind(user.team).all();team={...t,members:members.results}}
 }
 return reply({code:user.code,name:user.name,friends:friends.results,team})
}
