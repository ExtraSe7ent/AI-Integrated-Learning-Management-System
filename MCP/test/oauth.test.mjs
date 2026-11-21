import {test} from 'node:test';
import assert from 'node:assert/strict';
import {LmsOAuthProvider} from '../src/oauth.mjs';
import {MemoryStore} from './memory-store.mjs';
const SECRET='test-token-secret-0123456789abcdef0123456789';
const redirect='https://client.example/cb';
const setup=(options)=>{
 const store=new MemoryStore(options);for(const id of ['a','b'])store.clients.set(id,{client_id:id});
 return {p:new LmsOAuthProvider({publicUrl:'http://localhost:19090',store,tokenSecret:SECRET}),store};
};
const code=(p,extra={})=>p.issueCode({clientId:'a',redirectUri:redirect,codeChallenge:'c',scopes:['lms:read'],userId:'gv1',...extra});
test('a token secret of at least 32 characters is required',()=>{
 assert.throws(()=>new LmsOAuthProvider({publicUrl:'http://localhost:19090',store:new MemoryStore(),tokenSecret:'short'}));
 assert.throws(()=>new LmsOAuthProvider({publicUrl:'http://localhost:19090',store:new MemoryStore()}));
});
test('rejects foreign resources and unsafe redirect registrations',async()=>{
 const {p}=setup();
 await assert.rejects(p.clientsStore.registerClient({client_id:'x',redirect_uris:['http://evil.example/cb']}));
 await assert.rejects(p.authorize({client_id:'x'},{resource:new URL('https://evil.example/mcp')},{}));
});
test('code is bound to client, redirect, resource, expires and is single use',async()=>{
 const {p}=setup();const c=code(p);
 await assert.rejects(p.exchangeAuthorizationCode({client_id:'b'},c,undefined,redirect));
 await assert.rejects(p.exchangeAuthorizationCode({client_id:'a'},c,undefined,'https://client.example/wrong'));
 const t=await p.exchangeAuthorizationCode({client_id:'a'},c,undefined,redirect);
 assert.match(t.access_token,/^ua1\./);
 const info=await p.verifyAccessToken(t.access_token);assert.equal(info.extra.userId,'gv1');assert.deepEqual(info.scopes,['lms:read']);assert.equal(p.backendToken(info),'BE-JWT-NEVER-EXPOSE');assert.ok(!t.access_token.includes('BE-JWT'));
 await assert.rejects(p.exchangeAuthorizationCode({client_id:'a'},c,undefined,redirect));
 await p.revokeToken({client_id:'b'},{token:t.access_token});await p.verifyAccessToken(t.access_token);
 await p.revokeToken({client_id:'a'},{token:t.access_token});await assert.rejects(p.verifyAccessToken(t.access_token));
});
test('an unregistered client or an account that may not connect gets no grant',async()=>{
 const {p}=setup({authorize:async id=>{if(id!=='gv1')throw new Error('not a lecturer');return 'jwt';}});
 await assert.rejects(p.exchangeAuthorizationCode({client_id:'a'},code(p,{userId:'student1'}),undefined,redirect),{name:'InvalidGrantError'});
 await assert.rejects(p.exchangeAuthorizationCode({client_id:'ghost'},code(p,{clientId:'ghost'}),undefined,redirect),{name:'InvalidGrantError'});
});
test('refresh rotates the refresh token, cannot add scope or change resource',async()=>{
 const {p}=setup();const t=await p.exchangeAuthorizationCode({client_id:'a'},code(p),undefined,redirect);
 await assert.rejects(p.exchangeRefreshToken({client_id:'a'},t.refresh_token,['lms:draft']),{name:'InvalidScopeError'});
 await assert.rejects(p.exchangeRefreshToken({client_id:'a'},t.refresh_token,undefined,new URL('https://evil.example/mcp')));
 await assert.rejects(p.exchangeRefreshToken({client_id:'b'},t.refresh_token),{name:'InvalidGrantError'});
 const next=await p.exchangeRefreshToken({client_id:'a'},t.refresh_token);assert.notEqual(next.refresh_token,t.refresh_token);
 await assert.rejects(p.exchangeRefreshToken({client_id:'a'},t.refresh_token),{name:'InvalidGrantError'});
 assert.equal((await p.verifyAccessToken(next.access_token)).extra.userId,'gv1');
});
test('changed account role or disabled identity invalidates access and refresh',async()=>{
 let ok=true;const {p}=setup({authorize:async()=>{if(!ok)throw new Error('no longer a lecturer');return 'jwt';}});
 const t=await p.exchangeAuthorizationCode({client_id:'a'},code(p),undefined,redirect);
 await p.verifyAccessToken(t.access_token);ok=false;
 await assert.rejects(p.verifyAccessToken(t.access_token),{name:'InvalidTokenError'});
 await assert.rejects(p.exchangeRefreshToken({client_id:'a'},t.refresh_token),{name:'InvalidGrantError'});
});
test('forged, foreign-secret, malformed and expired access tokens are refused',async()=>{
 const {p,store}=setup();const t=await p.exchangeAuthorizationCode({client_id:'a'},code(p),undefined,redirect);
 const [prefix,body,mac]=t.access_token.split('.');
 const forged=Buffer.from(JSON.stringify({...JSON.parse(Buffer.from(body,'base64url')),s:['lms:publish']})).toString('base64url');
 const other=new LmsOAuthProvider({publicUrl:'http://localhost:19090',store,tokenSecret:'another-secret-0123456789abcdef0123456789'});
 const grantId=JSON.parse(Buffer.from(body,'base64url')).g;
 for(const bad of [`${prefix}.${forged}.${mac}`,other.sign({g:grantId,s:['lms:read'],e:Math.floor(Date.now()/1000)+600}),'ua1.x','not-a-token',`${t.access_token}.extra`,p.sign({g:grantId,s:['lms:read'],e:Math.floor(Date.now()/1000)-1})])
  await assert.rejects(p.verifyAccessToken(bad),{name:'InvalidTokenError'});
});
test('a backend outage is a server error, never a reason to drop a connection',async()=>{
 const {p,store}=setup();const t=await p.exchangeAuthorizationCode({client_id:'a'},code(p),undefined,redirect);
 const down=async()=>{const e=new Error('down');e.status=503;throw e;};
 store.session=down;store.rotate=down;
 await assert.rejects(p.verifyAccessToken(t.access_token),{name:'ServerError'});
 await assert.rejects(p.exchangeRefreshToken({client_id:'a'},t.refresh_token),{name:'ServerError'});
 assert.equal(store.grants.size,1);
});
test('connections outlive the provider: a new instance with the same store and secret keeps working',async()=>{
 const {p,store}=setup();const t=await p.exchangeAuthorizationCode({client_id:'a'},code(p),undefined,redirect);
 const restarted=new LmsOAuthProvider({publicUrl:'http://localhost:19090',store,tokenSecret:SECRET});
 assert.equal((await restarted.verifyAccessToken(t.access_token)).extra.userId,'gv1');
 const next=await restarted.exchangeRefreshToken({client_id:'a'},t.refresh_token);
 assert.equal((await restarted.verifyAccessToken(next.access_token)).extra.userId,'gv1');
});
test('expired code is refused',async()=>{
 const {p}=setup();const c=code(p);
 for(const r of p.codes.values())r.expiresAt=0;
 await assert.rejects(p.challengeForAuthorizationCode({client_id:'a'},c));
});
