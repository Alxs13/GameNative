// Registration is deliberately separate from the privileged command session.
// Password travels directly from the browser to the configured Auth provider.
export function createSignup({projectUrl,publishableKey,redirectTo,fetcher=globalThis.fetch}) {
  if(!/^https:\/\/[a-z0-9]+\.supabase\.co$/.test(projectUrl??'')||
    !/^sb_publishable_[A-Za-z0-9_-]+$/.test(publishableKey??''))throw Error('registration_unavailable');
  const redirect=new URL(redirectTo);
  if(redirect.protocol!=='https:'||redirect.username||redirect.password||redirect.pathname!=='/account/'||redirect.search||redirect.hash)throw Error('registration_unavailable');
  return async({email,password})=>{
    if(typeof email!=='string'||email.length>254||!/^\S+@\S+\.\S+$/.test(email)||typeof password!=='string'||password.length<12||password.length>72)throw Error('invalid_registration');
    const url=new URL(projectUrl+'/auth/v1/signup');url.searchParams.set('redirect_to',redirect.href);
    const r=await fetcher(url.href,{
      method:'POST',headers:{apikey:publishableKey,'Content-Type':'application/json',Accept:'application/json'},
      body:JSON.stringify({email,password}),credentials:'omit',redirect:'error',cache:'no-store',referrerPolicy:'no-referrer',signal:AbortSignal.timeout(15000)
    });
    // Never read/store access tokens, identity lists, or raw provider errors.
    if(r.status===429)throw Error('registration_rate_limited');
    if(!r.ok)throw Error('registration_failed');
    return true;
  };
}
