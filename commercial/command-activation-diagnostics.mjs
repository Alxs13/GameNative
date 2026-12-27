// Server logs only. Never serialize exception messages, environment values, URLs, tokens or DB metadata.
const known = new Set(['invalid_owner','invalid_command_database','missing_database_ca','unsafe_database_role','owner_session_not_visible']);
const dbCodes = new Map([
 ['28P01','database_authentication_failed'],['28000','database_authentication_failed'],
 ['42501','database_permissions_denied'],['3D000','database_not_found'],
 ['ENOTFOUND','database_network_unavailable'],['EAI_AGAIN','database_network_unavailable'],
 ['ECONNREFUSED','database_network_unavailable'],['ETIMEDOUT','database_network_unavailable'],
 ['SELF_SIGNED_CERT_IN_CHAIN','database_tls_rejected'],['UNABLE_TO_VERIFY_LEAF_SIGNATURE','database_tls_rejected'],
 ['CERT_HAS_EXPIRED','database_tls_rejected'],['ERR_TLS_CERT_ALTNAME_INVALID','database_tls_rejected'],
]);
export function commandActivationFailure(error){
 // Output always comes from a fixed enumeration, never from the untrusted error.
 const m=error?.message;
 if(known.has(m))return m;
 return dbCodes.get(error?.code)??'activation_failed';
}
export function commandConfigurationMissing(env){
 if(env.BEE_COMMAND_ENABLED!=='true')return [];
 return ['BEE_OWNER_ACCOUNT_ID','BEE_COMMAND_DATABASE_URL','BEE_DATABASE_CA_PEM','SUPABASE_URL','SUPABASE_PUBLISHABLE_KEY']
   .filter(key=>typeof env[key]!=='string'||!env[key].trim());
}
