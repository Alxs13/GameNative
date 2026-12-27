// Read-only connectivity check. It does not verify a user, grant an
// entitlement, read private tables or return the provider response.
export function createAuthReadiness({ projectUrl, publishableKey, fetcher=globalThis.fetch }) {
  if (!/^https:\/\/[a-z0-9]+\.supabase\.co$/.test(projectUrl??'') ||
      !/^sb_publishable_[A-Za-z0-9_-]+$/.test(publishableKey??'')) throw new Error('invalid_auth_config');
  let cached=null, until=0, pending=null;
  async function probe(){
    try{
      const r=await fetcher(projectUrl+'/auth/v1/settings',{
        method:'GET',headers:{apikey:publishableKey,Accept:'application/json'},
        redirect:'error',cache:'no-store',signal:AbortSignal.timeout(5000)
      });
      if(!r.ok||!r.headers.get('content-type')?.startsWith('application/json'))return false;
      const data=await r.json();
      return data?.external?.email===true;
    }catch{return false;}
  }
  return async function readiness(){
    if(Date.now()<until)return cached;
    if(!pending)pending=probe().then(ok=>{
      cached=ok;until=Date.now()+30000;return ok;
    }).finally(()=>{pending=null;});
    return pending;
  };
}
export function withAuthReadiness(handler, config){
  const probe=config.projectUrl&&config.publishableKey?createAuthReadiness(config):async()=>false;
  return async req=>{
    const u=new URL(req.url);
    if(u.pathname!=='/readyz')return handler(req);
    if(req.method!=='GET'&&req.method!=='HEAD')return new Response(null,{status:405,headers:{Allow:'GET, HEAD','Cache-Control':'no-store'}});
    if(u.search)return new Response(null,{status:404});
    const ok=await probe();
    return new Response(req.method==='HEAD'?null:JSON.stringify({authProvider:ok?'reachable':'unavailable',adminAccess:'locked'}),{
      status:ok?200:503,headers:{'Content-Type':'application/json','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}
    });
  };
}
