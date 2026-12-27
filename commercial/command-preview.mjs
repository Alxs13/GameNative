import { createCommandGateway } from './command-gateway.mjs';
import { withAccountRegistration } from './account-registration.mjs';
import { withAuthReadiness } from './auth-readiness.mjs';
import { withPublicNavigation } from './public-navigation.mjs';
import { createHttpServer } from './command-server.mjs';
// Intentionally locked preview. No database credentials or owner identity are used.
const denied=async()=>{throw new Error('unauthorized');};
const gateway=createCommandGateway({command:{summary:denied,audit:denied,revokeDevice:denied}});
const port=Number(process.env.PORT??'10000');
if(!Number.isInteger(port)||port<1||port>65535)throw new Error('invalid_port');
const server=createHttpServer({handle:withPublicNavigation(withAuthReadiness(withAccountRegistration(gateway,{projectUrl:process.env.SUPABASE_URL,publishableKey:process.env.SUPABASE_PUBLISHABLE_KEY,enabled:process.env.BEE_REGISTRATION_ENABLED==='true'}),{projectUrl:process.env.SUPABASE_URL,publishableKey:process.env.SUPABASE_PUBLISHABLE_KEY})),origin:process.env.RENDER_EXTERNAL_URL??'http://127.0.0.1:'+port});
server.listen(port,'0.0.0.0',()=>console.log('Bee Games locked preview listening'));
for(const signal of ['SIGINT','SIGTERM'])process.once(signal,()=>{server.close(()=>process.exit(0));setTimeout(()=>process.exit(1),10000).unref();});
