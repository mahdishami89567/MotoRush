import assert from "node:assert/strict"
import {webcrypto,generateKeyPairSync,sign} from "node:crypto"
import {verifyReceipt} from "./receipts.mjs"
globalThis.crypto??=webcrypto
const {publicKey,privateKey}=generateKeyPairSync("rsa",{modulusLength:2048})
const keys={test:publicKey.export({type:"spki",format:"der"}).toString("base64")}
const raw=JSON.stringify({packageName:"ir.MotoRush",productId:"coins_500",purchaseToken:"test-only",purchaseState:0,developerPayload:"test"})
const sig=sign("RSA-SHA1",Buffer.from(raw),privateKey).toString("base64")
assert.equal((await verifyReceipt("test",raw,sig,keys)).amount,500)
assert.equal(await verifyReceipt("test",raw.replace("coins_500","coins_6500"),sig,keys),null)
assert.equal(await verifyReceipt("test",raw,"invalid",keys),null)
assert.equal(await verifyReceipt("wrong",raw,sig,keys),null)
const canceled=raw.replace('"purchaseState":0','"purchaseState":1')
assert.equal(await verifyReceipt("test",canceled,sign("RSA-SHA1",Buffer.from(canceled),privateKey).toString("base64"),keys),null)
console.log("PASS: signed test receipt, tampering, wrong store and canceled purchase")
const sha256=sign("RSA-SHA256",Buffer.from(raw),privateKey).toString("base64")
assert.equal((await verifyReceipt("test",raw,sha256,keys)).amount,500)
