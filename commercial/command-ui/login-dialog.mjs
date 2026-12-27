// Explicit user interaction only. Credentials never enter application storage.
export function createLoginDialog(doc=document){
 const dialog=doc.getElementById('identity-dialog'), form=doc.getElementById('identity-form');
 const credentials=doc.getElementById('credential-fields'), totp=doc.getElementById('totp-fields');
 const title=doc.getElementById('identity-title'), cancel=doc.getElementById('identity-cancel');
 const {email,password,factor,code}=form.elements;
 let pending=null;
 function finish(value){if(!pending)return;const resolve=pending;pending=null;form.reset();factor.replaceChildren();dialog.close();resolve(value);}
 form.addEventListener('submit',event=>{event.preventDefault();if(!pending||!form.reportValidity())return;finish(credentials.hidden?{factorId:factor.value,code:code.value}:{email:email.value.trim(),password:password.value});});
 cancel.addEventListener('click',()=>finish(null));
 dialog.addEventListener('cancel',event=>{event.preventDefault();finish(null);});
 dialog.addEventListener('close',()=>{if(pending&&!dialog.open)finish(null);});
 function ask(factors){
  if(pending)throw Error('identity_busy');
  const isTotp=Array.isArray(factors);
  form.reset();credentials.hidden=isTotp;totp.hidden=!isTotp;
  for(const input of [email,password]){input.disabled=isTotp;input.required=!isTotp;}
  for(const input of [factor,code]){input.disabled=!isTotp;input.required=isTotp;}
  title.textContent=isTotp?'Verificar segundo factor':'Iniciar sesión';
  factor.replaceChildren();
  if(isTotp){if(!factors.length)return Promise.resolve(null);for(const f of factors){const option=doc.createElement('option');option.value=f.id;option.textContent=f.name;factor.append(option);}}
  return new Promise(resolve=>{pending=resolve;try{dialog.showModal();}catch{finish(null);}});
 }
 return Object.freeze({requestCredentials:()=>ask(null),requestTotp:ask,cancel:()=>finish(null)});
}
