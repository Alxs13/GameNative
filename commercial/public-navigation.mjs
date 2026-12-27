// Public HTML navigation only. Never redirect API requests or unknown assets.
const pages=new Map([['/','/account/'],['/account','/account/'],['/account/','/account/'],['/account/security','/account/security/'],['/account/security/','/account/security/'],['/command','/command/'],['/command/','/command/']]);
const responseHeaders={'Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','X-Frame-Options':'DENY','X-Robots-Tag':'noindex, nofollow','Content-Security-Policy':"default-src 'none'; style-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'"};
const errorPage=(status)=>'<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Bee Games · '+status+'</title><link rel="stylesheet" href="/command/command.css"></head><body><header><div class="mark">N</div><h1>Bee Games</h1></header><main><section class="hero"><h2>'+(status===404?'Página no encontrada':'Servicio temporalmente no disponible')+'</h2><p>Abre una de las páginas oficiales de Bee Games.</p><p><a href="/account/">Bee Games ID</a></p><p><a href="/command/">Command Center</a></p></section></main></body></html>';
export function withPublicNavigation(handler){
 return async req=>{
  const u=new URL(req.url), method=req.method;
  if(method!=='GET'&&method!=='HEAD')return handler(req);
  const page=pages.get(u.pathname);
  if(page&&(u.pathname!==page||u.search))return new Response(null,{status:302,headers:{...responseHeaders,Location:page}});
  const wantsHtml=Boolean(page)||req.headers.get('accept')?.includes('text/html');
  const api=u.pathname.startsWith('/v1/')||u.pathname==='/readyz'||u.pathname==='/healthz'||u.pathname.endsWith('.json');
  let response;
  try{response=await handler(req);}catch(e){if(!wantsHtml||api)throw e;response=new Response(null,{status:503});}
  if(wantsHtml&&!api&&(response.status===404||response.status>=500)){
   const status=response.status===404?404:503;
   return new Response(method==='HEAD'?null:errorPage(status),{status,headers:{...responseHeaders,'Content-Type':'text/html; charset=utf-8'}});
  }
  return response;
 };
}
