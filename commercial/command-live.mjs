import { createClient } from '@supabase/supabase-js';
import pg from 'pg';
import { prepareProductionCommand } from './command-production.mjs';
import { commandActivationFailure, commandConfigurationMissing } from './command-activation-diagnostics.mjs';
import { createHttpServer } from './command-server.mjs';
import { createCommandGateway } from './command-gateway.mjs';
import { withAccountRegistration } from './account-registration.mjs';
import { withAuthReadiness } from './auth-readiness.mjs';
import { withPublicNavigation } from './public-navigation.mjs';
const denied=async()=>{throw Error('unauthorized');};
let runtime=null;
if(process.env.BEE_COMMAND_ENABLED==='true'){
 const missing=commandConfigurationMissing(process.env);
 if(missing.length)console.error('Command activation rejected: missing configuration '+missing.join(',')+'; private endpoints remain locked');
 else {
  try{runtime=await prepareProductionCommand({env:process.env,Pool:pg.Pool,createClient});}
  catch(error){console.error('Command activation rejected: '+commandActivationFailure(error)+'; private endpoints remain locked');}
 }
}
const gateway=runtime?.gateway??createCommandGateway({command:{summary:denied,audit:denied,revokeDevice:denied}});
const port=Number(process.env.PORT??10000);
if(!Number.isInteger(port)||port<1||port>65535)throw Error('invalid_port');
const config={projectUrl:process.env.SUPABASE_URL,publishableKey:process.env.SUPABASE_PUBLISHABLE_KEY};
const server=createHttpServer({handle:withPublicNavigation(withAuthReadiness(withAccountRegistration(gateway,{...config,enabled:process.env.BEE_REGISTRATION_ENABLED==='true'}),config)),origin:process.env.RENDER_EXTERNAL_URL??'http://127.0.0.1:'+port});
server.listen(port,'0.0.0.0',()=>console.log(runtime?'Command API initialized; user login still requires owner and MFA':'Bee Games locked preview listening'));
for(const signal of ['SIGINT','SIGTERM'])process.once(signal,()=>{server.close(async()=>{try{await runtime?.close();}finally{process.exit(0);}});setTimeout(()=>process.exit(1),10000).unref();});
