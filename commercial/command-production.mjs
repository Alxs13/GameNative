import { createCommandRuntime } from './command-runtime.mjs';
// Activation is separate from account signup. No fallback to privileged credentials.
export async function prepareProductionCommand({ env, Pool, createClient }) {
 if(env.BEE_COMMAND_ENABLED!=='true')return null;
 const owner=env.BEE_OWNER_ACCOUNT_ID;
 if(!/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(owner??''))throw Error('invalid_owner');
 let db;
 try { db=new URL(env.BEE_COMMAND_DATABASE_URL??''); } catch { throw Error('invalid_command_database'); }
 if(!['postgres:','postgresql:'].includes(db.protocol)||!db.password||!db.hostname||db.pathname!=='/postgres'||db.search||db.hash||!/^bee_command(?:\.[a-z0-9]+)?$/.test(decodeURIComponent(db.username)))throw Error('invalid_command_database');
 const ca=env.BEE_DATABASE_CA_PEM;
 if(typeof ca!=='string'||!ca.includes('-----BEGIN CERTIFICATE-----'))throw Error('missing_database_ca');
 const pool=new Pool({connectionString:db.toString(),ssl:{ca,rejectUnauthorized:true},max:3,connectionTimeoutMillis:5000,query_timeout:5000,statement_timeout:5000,idleTimeoutMillis:10000});
 try{
  const {rows}=await pool.query(`select current_user as role, r.rolsuper, r.rolbypassrls, r.rolcreaterole,r.rolcreatedb, r.rolreplication,
   has_column_privilege(current_user,'auth.sessions','id','select') as sessions,
   has_column_privilege(current_user,'auth.sessions','user_id','select') as session_user,
   has_column_privilege(current_user,'auth.sessions','not_after','select') as session_expiry,
   has_column_privilege(current_user,'auth.users','email','select') as private_email,
   has_column_privilege(current_user,'bee_private.subscriptions','status','select') as subscriptions,
   has_column_privilege(current_user,'bee_private.devices','revoked_at','update') as device_update
   from pg_roles r where r.rolname=current_user`);
  const p=rows[0];
  if(rows.length!==1||p.role!=='bee_command'||['rolsuper','rolbypassrls','rolcreaterole','rolcreatedb','rolreplication','private_email'].some(k=>p[k]!==false)||['sessions','session_user','session_expiry','subscriptions','device_update'].some(k=>p[k]!==true))throw Error('unsafe_database_role');
  // Column grants alone do not establish row visibility under managed Auth RLS.
  const visibility=await pool.query('select exists(select 1 from auth.sessions where user_id=$1 and (not_after is null or not_after > now())) as visible', [owner]);
  if(visibility.rows.length!==1||visibility.rows[0].visible!==true)throw Error('owner_session_not_visible');
  await pool.query('select status,paid_through from bee_private.subscriptions limit 0');
  return Object.freeze({gateway:createCommandRuntime({pool,createClient,supabaseUrl:env.SUPABASE_URL,publishableKey:env.SUPABASE_PUBLISHABLE_KEY,ownerAccountId:owner}),close:()=>pool.end()});
 }catch(e){await pool.end().catch(()=>{});throw e;}
}
