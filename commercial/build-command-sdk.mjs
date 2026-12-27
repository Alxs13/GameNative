import {build} from 'esbuild';
await build({stdin:{contents:"export {createClient} from '@supabase/supabase-js';",resolveDir:new URL('.',import.meta.url).pathname},bundle:true,format:'esm',platform:'browser',target:['es2022'],outfile:new URL('./generated/sdk.mjs',import.meta.url).pathname,minify:true,legalComments:'eof',define:{'process.env.NODE_ENV':'"production"'}});
