const paths=new Map([['/v1/pro/challenge','challenge'],['/v1/pro/lease','issue']]);
const fingerprint=/^[a-f0-9]{64}$/;
const uuid=/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i;
const signature=/^[A-Za-z0-9_-]{1,256}$/;
const json=(status,body,extra={})=>new Response(JSON.stringify(body),{status,headers:{'Content-Type':'application/json','Cache-Control':'no-store, private','X-Content-Type-Options':'nosniff',...extra}});
async function boundedJson(req){
 if(!/^application\/json(?:\s*;\s*charset=utf-8)?$/i.test(req.headers.get('content-type')??''))throw Error('invalid_body');
 const reader=req.body?.getReader();
 if(!reader)throw Error('invalid_body');
 const chunks=[];let n=0;
 try{while(true){const {done,value}=await reader.read();if(done)break;n+=value.byteLength;if(n>4096){await reader.cancel();throw Error('invalid_body');}chunks.push(Buffer.from(value));}}
 finally{reader.releaseLock();}
 return JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(Buffer.concat(chunks)));
}
// Reference gateway. Caller must provide a trusted authenticator, shared rate limiter,
// and lease service. It is deliberately not mounted by the public preview.
export function createLeaseHandler({service,auth,rateLimit}={}){
 if(typeof auth?.authenticate!=='function'||typeof rateLimit!=='function'||typeof service?.challenge!=='function'||typeof service?.issue!=='function')throw Error('invalid_lease_handler');
 return async req=>{
  const url=new URL(req.url), action=paths.get(url.pathname);
  if(!action||url.search)return json(404,{error:'not_found'});
  if(req.method!=='POST')return json(405,{error:'method_not_allowed'},{Allow:'POST'});
  const authorization=req.headers.get('authorization');
  let identity;
  try{identity=await auth.authenticate(authorization);if(identity?.verified!==true||identity.disabled===true||!uuid.test(identity.accountId??''))throw Error('unauthorized');}
  catch{return json(401,{error:'unauthorized'});}
  try{if(await rateLimit(identity.accountId,action)!==true)return json(429,{error:'rate_limited'},{'Retry-After':'60'});}
  catch{return json(503,{error:'unavailable'});}
  let body;
  try{
   body=await boundedJson(req);
   if(!body||typeof body!=='object'||Array.isArray(body)||typeof body.fingerprint!=='string'||!fingerprint.test(body.fingerprint))throw Error('invalid_body');
   const keys=Object.keys(body).sort().join(',');
   if(action==='challenge'?keys!=='fingerprint':keys!=='fingerprint,id,signature'||typeof body.id!=='string'||!uuid.test(body.id)||typeof body.signature!=='string'||!signature.test(body.signature))throw Error('invalid_body');
  }catch{return json(400,{error:'invalid_request'});}
  try{
   const value=action==='challenge'?await service.challenge(authorization,body.fingerprint):await service.issue(authorization,body);
   return json(200,action==='challenge'?{challenge:value}:{lease:value});
  }catch{return json(403,{error:'authorization_unavailable'});}
 };
}
