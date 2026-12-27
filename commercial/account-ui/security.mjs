// Supabase Auth REST contract, checked against supabase/auth openapi.yaml.
// Account management only: no admin grants, no token export or persistent storage.
const UUID=/^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/i;
const JWT=/^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$/;
export function createAccountSecurity({projectUrl,publishableKey,fetcher=globalThis.fetch}){
 if(!/^https:\/\/[a-z0-9]+\.supabase\.co$/.test(projectUrl??'')||!/^sb_publishable_[A-Za-z0-9_-]+$/.test(publishableKey??''))throw Error('identity_unavailable');
 let token=null, expires=0, user=null, pending=null, busy=false;
 const clear=()=>{token=null;expires=0;user=null;pending=null;};
 async function request(path,{method='GET',body,authenticated=true,access=token}={}){
  if(authenticated&&(!JWT.test(access??'')||expires<=Date.now()))throw Error('session_expired');
  const r=await fetcher(projectUrl+'/auth/v1'+path,{method,headers:{apikey:publishableKey,Accept:'application/json',...(authenticated?{Authorization:'Bearer '+access}:{}),...(body!==undefined?{'Content-Type':'application/json'}:{})},...(body!==undefined?{body:JSON.stringify(body)}:{}),credentials:'omit',redirect:'error',cache:'no-store',referrerPolicy:'no-referrer',signal:AbortSignal.timeout(15000)});
  if(!r.ok)throw Error(r.status===429?'rate_limited':'auth_failed');
  if(r.status===204)return null;
  return r.json();
 }
 function accept(result){
  if(typeof result?.access_token!=='string'||!JWT.test(result.access_token)||!Number.isFinite(result.expires_in)||result.expires_in<=0)throw Error('auth_failed');
  token=result.access_token;expires=Date.now()+Math.min(result.expires_in,900)*1000;
 }
 async function readUser(){
  const fresh=await request('/user');
  if(!UUID.test(fresh?.id??'')||!fresh.email_confirmed_at||fresh.is_anonymous===true||typeof fresh.email!=='string')throw Error('email_unverified');
  user=fresh;
  return factors();
 }
 function factors(){return (Array.isArray(user?.factors)?user.factors:[]).filter(f=>UUID.test(f?.id??'')&&f.factor_type==='totp'&&f.status==='verified').map(f=>({id:f.id,name:String(f.friendly_name??'Authenticator').slice(0,100)}));}
 function exclusive(fn){return async(...args)=>{if(busy)throw Error('identity_busy');busy=true;try{return await fn(...args);}finally{busy=false;}};}
 async function logout(){const access=token;try{if(access&&expires>Date.now())await request('/logout?scope=local',{method:'POST',access});}finally{clear();}}
 return Object.freeze({
  signIn:exclusive(async({email,password})=>{
   await logout();
   if(typeof email!=='string'||email.length>254||!/^\S+@\S+\.\S+$/.test(email)||typeof password!=='string'||!password||password.length>256)throw Error('invalid_credentials');
   try{accept(await request('/token?grant_type=password',{method:'POST',body:{email,password},authenticated:false}));return await readUser();}
   catch(e){await logout().catch(()=>{});throw e;}
  }),
  enroll:exclusive(async()=>{
   if(!user||expires<=Date.now()||pending)throw Error('enrollment_unavailable');
   // An existing verified factor must be challenged first; never silently replace it.
   if(factors().length)throw Error('existing_factor');
   const r=await request('/factors',{method:'POST',body:{factor_type:'totp',friendly_name:'Bee Games Authenticator'}});
   if(!UUID.test(r?.id??'')||r.type!=='totp'||typeof r.totp?.secret!=='string'||!/^[A-Z2-7]{16,128}={0,6}$/i.test(r.totp.secret))throw Error('auth_failed');
   pending=r.id;return {id:pending,secret:r.totp.secret};
  }),
  verify:exclusive(async({factorId,code})=>{
   if(!UUID.test(factorId??'')||!(pending===factorId||factors().some(f=>f.id===factorId))||typeof code!=='string'||!/^\d{6}$/.test(code))throw Error('invalid_factor');
   const c=await request('/factors/'+factorId+'/challenge',{method:'POST',body:{}});
   if(!UUID.test(c?.id??''))throw Error('auth_failed');
   accept(await request('/factors/'+factorId+'/verify',{method:'POST',body:{challenge_id:c.id,code}}));
   const verified=await readUser();
   if(!verified.some(f=>f.id===factorId))throw Error('auth_failed');
   pending=null;return true;
  }),
  signOut:exclusive(logout)
 });
}
