import {readFile} from 'node:fs/promises';
const assets=new Map([['/account/security/',['security.html','text/html; charset=utf-8']],['/account/security.mjs',['security.mjs','text/javascript; charset=utf-8']],['/account/security-entry.mjs',['security-entry.mjs','text/javascript; charset=utf-8']],['/account/',['index.html','text/html; charset=utf-8']],['/account/entry.mjs',['entry.mjs','text/javascript; charset=utf-8']],['/account/signup.mjs',['signup.mjs','text/javascript; charset=utf-8']]]);
export function withAccountRegistration(handler,{projectUrl,publishableKey,enabled=false}={}){
 const valid=/^https:\/\/[a-z0-9]+\.supabase\.co$/.test(projectUrl??'')&&/^sb_publishable_[A-Za-z0-9_-]+$/.test(publishableKey??'');
 const available=enabled===true&&valid;
 const headers={'Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','X-Frame-Options':'DENY','X-Robots-Tag':'noindex, nofollow','Content-Security-Policy':"default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'"+(available?' '+projectUrl:'')+"; frame-ancestors 'none'; object-src 'none'; base-uri 'none'; form-action 'none'"};
 return async req=>{
  const u=new URL(req.url);
  if(u.pathname!=='/account'&&!u.pathname.startsWith('/account/'))return handler(req);
  const reply=(s,b=null,h={})=>new Response(req.method==='HEAD'?null:b,{status:s,headers:{...headers,...h}});
  if(u.search)return reply(404);
  if(!['GET','HEAD'].includes(req.method))return reply(405,null,{Allow:'GET, HEAD'});
  if(u.pathname==='/account')return reply(308,null,{Location:'/account/'});
  if(u.pathname==='/account/config.json')return reply(200,JSON.stringify(available?{enabled:true,projectUrl,publishableKey}:{enabled:false}),{'Content-Type':'application/json'});
  const asset=assets.get(u.pathname);if(!asset)return reply(404);
  try{return reply(200,await readFile(new URL('./account-ui/'+asset[0],import.meta.url)),{'Content-Type':asset[1]});}catch{return reply(503);}
 };
}
