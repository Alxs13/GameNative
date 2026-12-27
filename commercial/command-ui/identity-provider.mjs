import { createIdentityAdapter } from './supabase-identity.mjs';
import { createLoginDialog } from './login-dialog.mjs';
// No browser or absent configuration means locked preview.
export async function initializeIdentity({fetcher=globalThis.fetch,loadSdk=()=>import('./sdk.mjs'),dialogFactory=createLoginDialog}={}){
 try{
  const r=await fetcher('/command/config.json',{credentials:'omit',cache:'no-store',redirect:'error'});
  if(!r.ok)return null;
  const config=await r.json();
  if(config.enabled!==true||!/^https:\/\/[a-z0-9]+\.supabase\.co$/.test(config.projectUrl??'')||!/^sb_publishable_[A-Za-z0-9_-]+$/.test(config.publishableKey??''))return null;
  const {createClient}=await loadSdk();
  const dialog=dialogFactory();
  return createIdentityAdapter({createClient,projectUrl:config.projectUrl,publishableKey:config.publishableKey,requestCredentials:dialog.requestCredentials,requestTotp:dialog.requestTotp});
 }catch{return null;}
}
export const sessionProvider=typeof document==='undefined'?null:await initializeIdentity();
