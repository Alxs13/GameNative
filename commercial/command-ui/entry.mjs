import { createCommandClient } from './client.mjs';
import { sessionProvider } from './identity-provider.mjs';
const el = id => document.getElementById(id);
const login=el('login'), logout=el('logout'), dashboard=el('dashboard'), status=el('status'), form=el('revoke');
const refresh=el('refresh'), submit=form.querySelector('button'), revokeStatus=el('revoke-status');
const labels={unauthorized:'Sesión no válida. Inicia sesión nuevamente.',admin_forbidden:'Acceso denegado. Verifica tu identidad de propietario y MFA reciente.',rate_limited:'Límite de solicitudes alcanzado.',invalid_device:'Identificador o huella inválidos.'};
let generation=0, busy=false, client=null, expiryTimer=null;
function stopExpiry(){clearTimeout(expiryTimer);expiryTimer=null;}
function clearData(){dashboard.hidden=true;for(const id of ['paid','pastDue','devices','events'])el(id).textContent='—';el('audit').replaceChildren();form.reset();revokeStatus.textContent='';}
function lock(message){stopExpiry();generation++;client=null;busy=false;clearData();status.textContent=message;login.hidden=false;login.disabled=!sessionProvider;logout.hidden=true;refresh.disabled=false;submit.disabled=false;}
function fail(e){void sessionProvider?.signOut().catch(()=>{});lock(labels[e?.message]??'No fue posible verificar la sesión o consultar el servidor.');}
async function load(){if(!client||busy)return;const rev=generation;busy=true;refresh.disabled=submit.disabled=true;try{
 const [s,rows]=await Promise.all([client.summary(),client.audit()]);if(rev!==generation)return;
 for(const [id,k] of Object.entries({paid:'paidSubscriptions',pastDue:'pastDueSubscriptions',devices:'activeDevices',events:'pendingPaymentEvents'}))el(id).textContent=s[k].toLocaleString('es-CL');
 const table=el('audit');table.replaceChildren();for(const row of rows){const tr=document.createElement('tr');for(const value of [row.action,new Date(row.createdAt).toLocaleString('es-CL'),row.outcome]){const td=document.createElement('td');td.textContent=value;tr.append(td);}table.append(tr);}
 if(!rows.length){const tr=document.createElement('tr'),td=document.createElement('td');td.colSpan=3;td.textContent='Sin operaciones registradas.';tr.append(td);table.append(tr);}
 dashboard.hidden=false;status.textContent='Acceso administrativo verificado por el servidor.';login.hidden=true;logout.hidden=false;
 }catch(e){if(rev===generation)fail(e);}finally{if(rev===generation){busy=false;refresh.disabled=submit.disabled=false;}}
}
login.addEventListener('click',async()=>{if(!sessionProvider||busy)return;login.disabled=true;const rev=++generation;try{await sessionProvider.signInWithMfa();if(rev!==generation)return;stopExpiry();expiryTimer=setTimeout(()=>{lock('Sesión administrativa vencida.');void sessionProvider.signOut().catch(()=>{});},300000);client=createCommandClient({getAccessToken:()=>sessionProvider.getAccessToken()});await load();}catch(e){if(rev===generation)fail(e);}finally{if(rev===generation)login.disabled=false;}});
logout.addEventListener('click',async()=>{lock('Sesión local cerrada.');try{await sessionProvider?.signOut();}catch{status.textContent='Sesión local cerrada; no se confirmó la revocación remota.';}});
refresh.addEventListener('click',load);
form.addEventListener('submit',async event=>{event.preventDefault();if(!client||busy||!form.reportValidity())return;const rev=generation;busy=true;refresh.disabled=submit.disabled=true;try{const data=new FormData(form);const revoked=await client.revokeDevice(String(data.get('accountId')).trim(),String(data.get('fingerprint')).trim());if(rev!==generation)return;form.reset();revokeStatus.textContent=revoked?'Dispositivo revocado.':'El dispositivo no estaba activo o no existe.';}catch(e){if(rev===generation){if(['unauthorized','admin_forbidden'].includes(e?.message))fail(e);else revokeStatus.textContent=labels[e?.message]??'No se pudo confirmar la revocación.';}}finally{if(rev===generation){busy=false;refresh.disabled=submit.disabled=false;}}});
addEventListener('pagehide',()=>{lock('Sesión local cerrada.');void sessionProvider?.signOut().catch(()=>{});});
if(sessionProvider){login.disabled=false;status.textContent='Identifícate con MFA para consultar el panel.';}else lock('Identidad comercial no configurada. El panel permanece bloqueado.');
