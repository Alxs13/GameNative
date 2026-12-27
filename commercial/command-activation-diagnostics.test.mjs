import test from 'node:test';
import assert from 'node:assert/strict';
import {commandActivationFailure,commandConfigurationMissing} from './command-activation-diagnostics.mjs';
test('known activation categories are safe',()=>{
 assert.equal(commandActivationFailure(Error('owner_session_not_visible')),'owner_session_not_visible');
 assert.equal(commandActivationFailure({code:'42501',message:'private SQL text'}),'database_permissions_denied');
 assert.equal(commandActivationFailure({code:'ERR_TLS_CERT_ALTNAME_INVALID',message:'secret hostname'}),'database_tls_rejected');
});
test('unrecognized errors are never echoed',()=>{
 assert.equal(commandActivationFailure(Error('postgres://user:password@privatehost/postgres')),'activation_failed');
 assert.equal(commandActivationFailure({code:'secret token',message:'secret token'}),'activation_failed');
});
test('missing configuration contains only fixed names and only when enabled',()=>{
 assert.deepEqual(commandConfigurationMissing({}),[]);
 assert.deepEqual(commandConfigurationMissing({BEE_COMMAND_ENABLED:'true',BEE_OWNER_ACCOUNT_ID:'configured',SUPABASE_URL:'configured',SUPABASE_PUBLISHABLE_KEY:'configured'}),['BEE_COMMAND_DATABASE_URL','BEE_DATABASE_CA_PEM']);
});
