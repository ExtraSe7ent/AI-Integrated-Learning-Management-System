// End-to-end check of a running demo (npm run demo / demo:local): real OAuth flow, real MCP tools, real LMS backend.
// Only for this launcher's disposable H2 demo. Never point it at another environment.
import {readFile,writeFile} from 'node:fs/promises';
import {randomBytes,createHash} from 'node:crypto';
import assert from 'node:assert/strict';
import {Client} from '@modelcontextprotocol/sdk/client/index.js';
import {StreamableHTTPClientTransport} from '@modelcontextprotocol/sdk/client/streamableHttp.js';
const runtime=new URL('./.runtime/',import.meta.url);
const info=JSON.parse(await readFile(new URL('public.json',runtime))),credentials=JSON.parse(await readFile(new URL('demo-private.json',runtime)));
const BE=process.env.SMOKE_BACKEND||'http://127.0.0.1:18081';
const base=new URL(info.mcpUrl).origin,results=[];
const check=async(name,fn)=>{await fn();results.push({name,status:'PASS'});console.log('PASS',name);};
const request=async(path,body)=>fetch(base+path,{method:'POST',redirect:'manual',headers:{'Content-Type':'application/json'},body:JSON.stringify(body),signal:AbortSignal.timeout(20000)});
const lms=async(path,token,options={})=>{const r=await fetch(BE+path,{...options,headers:{...(token?{Authorization:`Bearer ${token}`}:{}),...(options.body?{'Content-Type':'application/json'}:{})}});assert.ok(r.ok,`${path} ${r.status}`);const t=await r.text();return t?JSON.parse(t):null;};
const login=async(username)=>(await lms('/api/auth/login',null,{method:'POST',body:JSON.stringify({username,password:credentials.password})})).token;
let token,clientInfo,client,course,newLesson;
const scopes=['lms:read','lms:draft','lms:publish','lms:students'];
try{
 await check('Metadata is public and /mcp asks for a token',async()=>{
  assert.equal((await fetch(base+'/health')).status,200);assert.equal((await request('/mcp',{})).status,401);
  assert.equal((await(await fetch(base+'/.well-known/oauth-protected-resource/mcp')).json()).resource,info.mcpUrl);
 });
 await check('OAuth: dynamic registration, consent with the lecturer account, PKCE token exchange (connection stored in BE)',async()=>{
  const r=await request('/register',{client_name:'VJU MCP smoke',redirect_uris:['https://example.invalid/callback'],token_endpoint_auth_method:'none',grant_types:['authorization_code','refresh_token'],response_types:['code']});assert.equal(r.status,201);clientInfo=await r.json();
  const verifier=randomBytes(32).toString('base64url'),challenge=createHash('sha256').update(verifier).digest('base64url');
  const q=new URLSearchParams({client_id:clientInfo.client_id,redirect_uri:'https://example.invalid/callback',response_type:'code',code_challenge:challenge,code_challenge_method:'S256',scope:scopes.join(' '),resource:info.mcpUrl,state:'smoke'});
  const start=await fetch(base+'/authorize?'+q,{redirect:'manual'});assert.equal(start.status,302);
  const cookie=start.headers.get('set-cookie').split(';')[0],flow=new URL(start.headers.get('location'),base).searchParams.get('flow'),csrf=cookie.split('=')[1];
  const body=new URLSearchParams({flow,csrf,username:credentials.username,password:credentials.password,decision:'allow'});scopes.forEach(s=>body.append('scopes',s));
  const consent=await fetch(base+'/consent',{method:'POST',redirect:'manual',headers:{Origin:base,Cookie:cookie,'Content-Type':'application/x-www-form-urlencoded'},body});assert.equal(consent.status,302);
  const code=new URL(consent.headers.get('location')).searchParams.get('code');assert.ok(code);
  const exchange=await fetch(base+'/token',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({grant_type:'authorization_code',client_id:clientInfo.client_id,redirect_uri:'https://example.invalid/callback',code,code_verifier:verifier,resource:info.mcpUrl})});
  assert.equal(exchange.status,200);token=(await exchange.json()).access_token;
 });
 client=new Client({name:'smoke',version:'1'});await client.connect(new StreamableHTTPClientTransport(new URL(info.mcpUrl),{requestInit:{headers:{Authorization:`Bearer ${token}`}}}));
 const call=async(name,args)=>{const result=await client.callTool({name,arguments:args});assert.ok(!result.isError,JSON.stringify(result));return result.structuredContent.result;};
 const refused=async(name,args,pattern)=>{const result=await client.callTool({name,arguments:args});assert.equal(result.isError,true,JSON.stringify(result));if(pattern)assert.match(result.content[0].text,pattern);};
 const key=randomBytes(6).toString('hex');
 await check('SDK client sees the 11 tools',async()=>{assert.equal((await client.listTools()).tools.length,11);});
 await check('list_my_courses returns the lecturer\'s courses',async()=>{const courses=await call('list_my_courses',{});course=courses.find(c=>c.code==='CSE301');assert.ok(course);});
 const lessons=await call('list_lessons',{courseId:course.id});const published=lessons.find(l=>l.status==='PUBLISHED');
 await check('create_lesson_draft is idempotent per requestKey and creates a draft',async()=>{const args={requestKey:key+'-lesson',courseId:course.id,title:'Bài MCP '+key};const a=await call('create_lesson_draft',args),b=await call('create_lesson_draft',args);assert.equal(a.id,b.id);assert.equal(a.status,'DRAFT');newLesson=a.id;});
 await check('create_questions adds choice, fill-in and essay questions in one batch',async()=>{const q=await call('create_questions',{requestKey:key+'-questions',lessonId:newLesson,phase:'POST',questions:[{type:'choice',text:'Phương thức nào tạo tài nguyên?',options:['GET','POST'],correct:1,points:3},{type:'blank',text:'Tạo thành công trả về mã ___.',answers:[['201','201 Created']],points:3},{type:'essay',text:'Thiết kế API mượn sách.',sampleAnswer:'POST /loans để mượn, PATCH /loans/{id} để trả.',points:4}]});assert.equal(q.length,3);});
 await check('Invalid batch is refused with the LMS reason and nothing is saved',async()=>{await refused('create_questions',{requestKey:key+'-bad',lessonId:newLesson,phase:'PRE',questions:[{type:'blank',text:'Không có chỗ trống',answers:[['x']],points:1}]},/chỗ trống/);const g=await call('get_lesson_questions',{lessonId:newLesson});assert.equal(g.pre.length,0);});
 await check('set_assignment_schedule sets the after-class window of the draft',async()=>{const s=await call('set_assignment_schedule',{requestKey:key+'-schedule',lessonId:newLesson,phase:'POST',opensAt:'2026-12-15T17:00:00+07:00',closesAt:'2026-12-22T23:59:00+07:00',title:'Bài tập MCP',minutes:30});assert.equal(s.durationMinutes,30);});
 await check('publish_lesson is refused without a slide (LMS rule)',async()=>{await refused('publish_lesson',{requestKey:key+'-publish',lessonId:newLesson,confirmed:true},/slide/);});
 await check('Questions added to a published lesson wait for apply_lesson_changes',async()=>{await call('create_questions',{requestKey:key+'-pending',lessonId:published.id,phase:'PRE',questions:[{type:'choice',text:'REST là gì? ('+key+')',options:['Kiến trúc','Ngôn ngữ'],correct:0,points:1}]});const g=await call('get_lesson_questions',{lessonId:published.id});assert.ok(g.pre.some(q=>q.pendingAction==='CREATE'));const r=await call('apply_lesson_changes',{requestKey:key+'-apply',lessonId:published.id,confirmed:true});assert.ok(r.applied.length>=1);});
 await check('create_live_session returns a 6-digit code the students can use',async()=>{const s=await call('create_live_session',{requestKey:key+'-live',courseId:course.id,lessonId:published.id,title:'Ôn tập MCP',questions:[{type:'single',text:'Giao thức của REST?',options:['HTTP','FTP'],correct:0},{type:'short',text:'Mã không tìm thấy?',answers:['404']}]});assert.match(s.code,/^\d{6}$/);assert.equal(s.status,'WAITING');});
 await check('get_course_grades returns the course gradebook (lms:students)',async()=>{const g=await call('get_course_grades',{courseId:course.id});assert.equal(g.courseCode,'CSE301');assert.ok(g.rows.length>0);});
 await check('A course of another lecturer is refused by the real BE',async()=>{const dean=await login('TK001');const other=(await lms('/api/dean/courses',dean)).find(c=>c.code==='CSE204');await refused('list_lessons',{courseId:other.id});await refused('create_lesson_draft',{requestKey:key+'-foreign',courseId:other.id,title:'Không được'});});
 await check('What the agent made is visible in the normal lecturer API, and the connection on "Kết nối agent AI"',async()=>{const lecturer=await login(credentials.username);const list=await lms(`/api/courses/${course.id}/lessons`,lecturer);assert.ok(list.some(l=>l.id===newLesson));const page=await lms('/api/agent-connections',lecturer);assert.equal(page.status,'READY');assert.ok(page.connections.some(c=>c.clientId===clientInfo.client_id));});
 await check('Revoking the token cuts MCP access',async()=>{const r=await fetch(base+'/revoke',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({client_id:clientInfo.client_id,token})});assert.equal(r.status,200);assert.equal((await fetch(info.mcpUrl,{method:'POST',headers:{Authorization:`Bearer ${token}`,'Content-Type':'application/json'},body:'{}'})).status,401);});
 await writeFile(new URL('smoke-results.json',runtime),JSON.stringify({at:new Date().toISOString(),publicOrigin:base,results},null,2));
 console.log(`${results.length}/${results.length} PASS. Kết quả: .runtime/smoke-results.json`);
}catch(error){console.error('FAIL',error.message);process.exitCode=1;}finally{await client?.close();}
