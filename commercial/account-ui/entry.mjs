import {createSignup} from './signup.mjs';
const form=document.getElementById('signup'), status=document.getElementById('account-status'), button=form.querySelector('button');
// Confirmation redirects may include an implicit-flow fragment. Never use it to create a session.
if(location.hash)history.replaceState(null,'',location.pathname);
let signup=null,busy=false;
try{
 const r=await fetch('/account/config.json',{credentials:'omit',cache:'no-store',redirect:'error'});
 if(r.ok){const config=await r.json();if(config.enabled===true){
  signup=createSignup({...config,redirectTo:location.origin+'/account/'});
  form.hidden=false;button.disabled=false;status.textContent='Confirma tu correo después de registrar la cuenta.';
 }}
 if(!signup)status.textContent='Registro aún no habilitado. La configuración de correo debe verificarse primero.';
}catch{status.textContent='Registro temporalmente no disponible.';}
form.addEventListener('submit',async event=>{
 event.preventDefault();if(!signup||busy||!form.reportValidity())return;
 const data=new FormData(form);let password=String(data.get('password')), repeat=String(data.get('repeat'));
 if(password!==repeat){status.textContent='Las contraseñas no coinciden.';return;}
 busy=true;button.disabled=true;form.reset();
 try{await signup({email:String(data.get('email')).trim(),password});status.textContent='Si el registro fue aceptado, revisa tu correo para confirmar la cuenta. No se ha iniciado sesión.';}
 catch(e){status.textContent=e.message==='registration_rate_limited'?'Demasiadas solicitudes. Inténtalo más tarde.':'No se pudo completar la solicitud de registro.';}
 finally{password='';repeat='';data.delete('password');data.delete('repeat');busy=false;button.disabled=false;}
});
