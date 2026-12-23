import assert from 'node:assert/strict'
import {player,control,advance,view,TRACK} from './race.mjs'
let p=player('a','test',0),q=player('b','test2',0),r={room:'room',capacity:2,players:[p,q],start:5000}
control(p,'gas',1000,r.start);advance(p,4999,r.start);assert.equal(p.x,0)
let now=5000
while(!p.finish&&now<185000){now+=350;control(p,'gas',now,r.start);control(p,'shift',now,r.start)}
assert.equal(p.x,TRACK);assert(p.finish>r.start+8000);assert.equal(q.x,0)
assert.equal(view(r,'a',now).players[0].rank,1)
const old=p.x;advance(p,now+1000,r.start);assert.equal(p.x,old)
const paused=player('c','idle',5000);control(paused,'gas',5000,5000);advance(paused,6000,5000);const x=paused.x;advance(paused,6000,5000);assert.equal(paused.x,x)
console.log('PASS: server timing, gear, track finish, ranking and duplicate ticks')

const slow=player("slow","slow network",5000);control(slow,"gas",5000,5000);advance(slow,8500,5000);assert(slow.x>0);console.log("PASS: delayed polling")
const {eliminate,league}=await import("./race.mjs")
const tournament={mode:"knockout",start:1000,players:[player("a","a",0),player("b","b",0),player("c","c",0)]}
tournament.players[0].x=50;tournament.players[1].x=40;tournament.players[2].x=20
eliminate(tournament,21000);assert(tournament.players[2].eliminated)
eliminate(tournament,21001);assert(!tournament.players[1].eliminated)
eliminate(tournament,33000);assert(tournament.players[1].eliminated)
assert.equal(league(166000),"الماس")
console.log("PASS: knockout timing and league assignment")
