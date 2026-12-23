const PUBLIC_KEYS={"myket": "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCUwTbecPIC3K23DJN8w67C3pyvTFnr+IDTDyBB13q7vgqqS/9jhmLC0kc1zWIAV4e6WyEXoQVpZkXshqIvBNYbTP/oT6cgrDxHEJlRn7MW5U1HQtxhYk5fhLtjd4eQYjibvkv9BtHno+8eQc0CJmL1zw9wUFzicVvsNV0INvWzAQIDAQAB", "bazaar": "MIHNMA0GCSqGSIb3DQEBAQUAA4G7ADCBtwKBrwDZr8L6HsXew1snpZa03LZBTDhXz1ZTmRfavGyJREIEh1fLBAAd3rJTo6nDNLVAkPEEtdwadQSO0Gbwn5V+UwtF8FkRPf3cAz2oitN+/d6uMYhEORyQ3vidYcHsgOV4rct9ymwwESCwTpKn2X5o7XuSHjY2GtAulIZfnAiYYGT4ZmNKGabC8HCcPtEsdgMOw11jj6S/s7H6TDkBAIySaVVWwxtBKOlZAT/faC2wGpsCAwEAAQ=="}
const packs=Object.freeze({coins_500:500,coins_2000:2000,coins_6500:6500})
const bytes=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0))
export const hex=buf=>Array.from(new Uint8Array(buf),b=>b.toString(16).padStart(2,"0")).join("")
export async function verifyReceipt(store,raw,signature,keys=PUBLIC_KEYS){
 if(!Object.hasOwn(keys,store)||typeof raw!=="string"||raw.length>16000||typeof signature!=="string"||signature.length>2048)return null
 try {
  const p=JSON.parse(raw)
  const amount=Object.hasOwn(packs,p.productId)?packs[p.productId]:0
  const token=p.purchaseToken||p.token
  if(p.packageName!=="ir.MotoRush"||p.purchaseState!==0||!amount||typeof token!=="string"||!token||token.length>1024||typeof p.developerPayload!=="string"||!p.developerPayload)return null
  let valid=false
  for(const hash of ["SHA-1","SHA-256"]){
   const key=await crypto.subtle.importKey("spki",bytes(keys[store]),{name:"RSASSA-PKCS1-v1_5",hash},false,["verify"])
   if(await crypto.subtle.verify("RSASSA-PKCS1-v1_5",key,bytes(signature),new TextEncoder().encode(raw))){valid=true;break}
  }
  if(!valid)return null
  const digest=hex(await crypto.subtle.digest("SHA-256",new TextEncoder().encode(token)))
  return {digest,amount}
 }catch{return null}
}
