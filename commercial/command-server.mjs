import { createServer } from 'node:http';
const MAX = 4096;
const METHODS = new Set(['GET','HEAD','POST']);
const reply = (res,status,body='') => {
  res.writeHead(status,{'Content-Type':'text/plain; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'});
  res.end(body);
};
// The origin is fixed, never inferred from Host or X-Forwarded-* headers.
export function createHttpServer({handle, origin}) {
  if(typeof handle!=='function') throw new Error('invalid_handler');
  const base=new URL(origin);
  if(!['https:','http:'].includes(base.protocol)||base.username||base.password||base.pathname!=='/'||base.search||base.hash) throw new Error('invalid_origin');
  return createServer({maxHeaderSize:24576,requestTimeout:15000,headersTimeout:10000,keepAliveTimeout:5000},async(req,res)=>{
    try {
      if(!METHODS.has(req.method)) return reply(res,405);
      if(typeof req.url!=='string'||!req.url.startsWith('/')||req.url.startsWith('//')||req.url.includes('\\')||req.url.length>2048) return reply(res,400);
      const url=new URL(req.url,base);
      if(url.origin!==base.origin) return reply(res,400);
      if(url.pathname==='/healthz' && !url.search && (req.method==='GET'||req.method==='HEAD')) return reply(res,200,req.method==='HEAD'?'':'ok');
      const declared=req.headers['content-length'];
      if(declared!==undefined && (!/^\d+$/.test(declared)||Number(declared)>MAX)){res.setHeader('Connection','close');return reply(res,413);}
      const chunks=[];let size=0;
      if(req.method==='POST'){
        for await(const chunk of req){
          size+=chunk.length;
          if(size>MAX){res.setHeader('Connection','close');reply(res,413);return;}
          chunks.push(chunk);
        }
      }else if((declared!==undefined&&Number(declared)>0)||req.headers['transfer-encoding']){
        res.setHeader('Connection','close');return reply(res,400);
      }
      const headers=new Headers();
      for(const name of ['authorization','content-type','accept']){
        const value=req.headers[name];
        if(typeof value==='string')headers.set(name,value);
      }
      const request=new Request(url,{method:req.method,headers,...(req.method==='POST'?{body:Buffer.concat(chunks)}:{})});
      const response=await handle(request);
      if(!(response instanceof Response))return reply(res,500);
      const allowed=new Set(['content-type','cache-control','pragma','x-content-type-options','referrer-policy','content-security-policy','x-frame-options','x-robots-tag','permissions-policy','www-authenticate','allow','location']);
      const output={};
      for(const [key,value] of response.headers)if(allowed.has(key))output[key]=value;
      res.writeHead(response.status,output);
      res.end(req.method==='HEAD'?undefined:Buffer.from(await response.arrayBuffer()));
    }catch{
      if(!res.headersSent)reply(res,500);
      else res.destroy();
    }
  });
}
