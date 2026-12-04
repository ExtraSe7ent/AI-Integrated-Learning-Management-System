import {test,before,after} from 'node:test';
import assert from 'node:assert/strict';
import {createServer} from 'node:http';
import {createHash,randomBytes} from 'node:crypto';
import {Client} from '@modelcontextprotocol/sdk/client/index.js';
import {StreamableHTTPClientTransport} from '@modelcontextprotocol/sdk/client/streamableHttp.js';
import {createApp} from '../src/app.mjs';
import {MemoryStore} from './memory-store.mjs';
const TOKEN_SECRET='test-token-secret-0123456789abcdef0123456789';
const authorize=async userId=>{if(userId!=='gv1')throw new Error('not a lecturer');return 'BE-JWT-NEVER-EXPOSE';};
let http,base,provider,store,writes=[],handler;
const account={id:'gv1',name:'Lecturer',active:true,mustChange:false,role:'giang-vien'};
const backend={
 async login(username,password){if(username!=='gv1'||password!=='demo-password')throw new Error('bad login');return {token:'BE-JWT-NEVER-EXPOSE',account};},
 async request(path,token,options={}){
  assert.equal(token,'BE-JWT-NEVER-EXPOSE');
  const deny=()=>{const e=new Error('Không có quyền thao tác trong khóa học này.');e.status=403;throw e;};
  if(path.includes('foreign'))deny();
  if(path==='/api/auth/me')return account;
  if(path==='/api/lecturer/courses?status=ALL')return [{id:'course1',code:'CSE301',name:'Phát triển ứng dụng nâng cao',semester:'HK I',status:'ONGOING',studentCount:36,lessonCount:6,openFeedback:1,lecturerId:'private-field',continueLabel:'private-field'}];
  if(path==='/api/lecturer/courses/course1/gradebook')return {courseId:'course1',courseCode:'CSE301',courseName:'PTUD',columns:[{lessonId:'l1',title:'BT 1'}],rows:[{studentId:'SV001',name:'Nguyen Van A',email:'sv001@example.edu',averageScore:8.5,scores:[8.5]},{studentId:'SV002',name:'Tran Thi B',email:'sv002@example.edu',scores:[null]}]};
  if(path==='/api/lessons/draft')return {lesson:{id:'draft',title:'Bài nháp',status:'DRAFT'},slide:{fileName:'Bai1.pdf'},pre:{phase:'PRE'},post:{phase:'POST',closeAt:'2026-12-31T16:59:00Z',durationMinutes:30}};
  if(path==='/api/lessons/noslide')return {lesson:{id:'noslide',title:'Bài chưa có slide',status:'DRAFT'}};
  if(path==='/api/lessons/live')return {lesson:{id:'live',title:'Bài đã công bố',status:'PUBLISHED'},slide:{fileName:'Bai2.pdf'}};
  if(path==='/api/lessons/live/pending-changes')return {changes:[{kind:'QUESTION',action:'CREATE',label:'Câu 4 · Mới',detail:'REST là gì?'}],affectedStudents:36,attemptsToRegrade:0,openFeedback:0};
  if(path==='/api/lessons/draft/pending-changes')return {changes:[],affectedStudents:0,attemptsToRegrade:0,openFeedback:0};
  if(options.method&&options.method!=='GET'){
   writes.push({path,...options});
   if(path==='/api/live/sessions')return {session:{id:'s1',code:'518362',title:options.body.title||'Bài',status:'WAITING'},questions:options.body.questions,totalSeconds:options.body.questions.reduce((t,q)=>t+q.seconds,0)};
   if(path.endsWith('/apply-changes'))return {lesson:{id:'live',status:'PUBLISHED',pendingChanges:0}};
   return {id:`created-${writes.length}`,...(options.body||{}),status:'DRAFT'};
  }
  return [];
 }
};
before(async()=>{
 http=createServer((req,res)=>handler(req,res));await new Promise(resolve=>http.listen(0,'127.0.0.1',resolve));base=`http://127.0.0.1:${http.address().port}`;
 store=new MemoryStore({authorize});for(const id of ['test','other'])store.clients.set(id,{client_id:id});
 const result=createApp({publicUrl:base,backend,store,tokenSecret:TOKEN_SECRET,allowedUsers:['gv1'],audit:()=>{}});handler=result.app;provider=result.provider;
});
after(()=>new Promise(resolve=>http.close(resolve)));
const post=(path,body,headers={})=>fetch(base+path,{method:'POST',headers:{'Content-Type':'application/json',...headers},body:JSON.stringify(body),redirect:'manual'});
async function begin(scopes='lms:read lms:draft'){
 const registered=await post('/register',{client_name:'Demo <agent>',redirect_uris:['https://client.example/callback'],token_endpoint_auth_method:'none',grant_types:['authorization_code','refresh_token'],response_types:['code']});assert.equal(registered.status,201);const client=await registered.json();
 const verifier=randomBytes(32).toString('base64url'),challenge=createHash('sha256').update(verifier).digest('base64url');
 const q=new URLSearchParams({client_id:client.client_id,response_type:'code',redirect_uri:'https://client.example/callback',code_challenge:challenge,code_challenge_method:'S256',scope:scopes,state:'test-state',resource:base+'/mcp'});
 const response=await fetch(base+'/authorize?'+q,{redirect:'manual'});assert.equal(response.status,302);
 const location=response.headers.get('location'),cookie=response.headers.get('set-cookie').split(';')[0];const flow=new URL(location,base).searchParams.get('flow');
 const csrf=cookie.split('=')[1];return {client,verifier,cookie,flow,csrf,location};
}
async function approve(f){
 return fetch(base+'/consent',{method:'POST',redirect:'manual',headers:{Origin:base,Cookie:f.cookie,'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({flow:f.flow,csrf:f.csrf,username:'gv1',password:'demo-password',scopes:'lms:read',decision:'allow'})});
}
async function exchange(f,code,verifier=f.verifier){return fetch(base+'/token',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({grant_type:'authorization_code',client_id:f.client.client_id,redirect_uri:'https://client.example/callback',code,code_verifier:verifier,resource:base+'/mcp'})});}
async function access(scopes=['lms:read','lms:draft']){
 const c=provider.issueCode({clientId:'test',redirectUri:'https://test.example/cb',codeChallenge:'c',scopes,userId:'gv1'});
 return (await provider.exchangeAuthorizationCode({client_id:'test'},c,undefined,'https://test.example/cb')).access_token;
}
async function connect(token){const client=new Client({name:'test',version:'1'});await client.connect(new StreamableHTTPClientTransport(new URL(base+'/mcp'),{requestInit:{headers:{Authorization:`Bearer ${token}`}}}));return client;}
test('OAuth discovery and unauthenticated requests advertise the correct resource',async()=>{
 const r=await post('/mcp',{});assert.equal(r.status,401);assert.match(r.headers.get('www-authenticate'),/oauth-protected-resource\/mcp/);
 const metadata=await(await fetch(base+'/.well-known/oauth-authorization-server')).json();assert.deepEqual(metadata.code_challenge_methods_supported,['S256']);assert.equal(metadata.registration_endpoint,base+'/register');
 assert.equal((await(await fetch(base+'/.well-known/oauth-protected-resource/mcp')).json()).resource,base+'/mcp');
});
test('consent escapes client metadata, requires browser cookie and CSRF, PKCE then succeeds once',async()=>{
 const f=await begin();const form=await fetch(base+f.location,{headers:{Cookie:f.cookie}});assert.match(form.headers.get('content-security-policy'),/form-action 'self' https:\/\/client.example/);const html=await form.text();assert.match(html,/Demo &lt;agent&gt;/);assert.ok(!html.includes('BE-JWT-NEVER-EXPOSE'));
 assert.equal((await fetch(base+f.location)).status,400);
 assert.equal((await post('/consent',{flow:f.flow,csrf:f.csrf,decision:'allow'},{Origin:base})).status,403);
 const approved=await approve(f);assert.equal(approved.status,302);const dest=new URL(approved.headers.get('location'));assert.equal(dest.searchParams.get('state'),'test-state');assert.equal(dest.searchParams.get('iss'),base+'/');const code=dest.searchParams.get('code');
 assert.equal((await exchange(f,code,'bad-verifier')).status,400);const response=await exchange(f,code);assert.equal(response.status,200);const t=await response.json();assert.equal(t.scope,'lms:read');assert.notEqual(t.access_token,'BE-JWT-NEVER-EXPOSE');
 assert.equal((await exchange(f,code)).status,400);
});
test('consent refuses a cross-origin form and denial returns access_denied',async()=>{
 const f=await begin();assert.equal((await post('/consent',{flow:f.flow,csrf:f.csrf},{Cookie:f.cookie,Origin:'https://evil.example'})).status,403);
 const r=await fetch(base+'/consent',{method:'POST',redirect:'manual',headers:{Origin:base,Cookie:f.cookie,'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({flow:f.flow,csrf:f.csrf,decision:'deny'})});assert.equal(new URL(r.headers.get('location')).searchParams.get('error'),'access_denied');
});
test('actual SDK client lists tools and returns course summaries without extra fields',async()=>{
 const c=await connect(await access());try{const tools=await c.listTools();assert.equal(tools.tools.length,11);assert.deepEqual(tools.tools[0]._meta.securitySchemes,[{type:'oauth2',scopes:['lms:read']}]);assert.ok(!tools.tools.some(t=>/release|delete|grade_update|set_grade|respond|appeal/.test(t.name)));const r=await c.callTool({name:'list_my_courses',arguments:{}});assert.ok(!r.isError);assert.equal(r.structuredContent.result[0].code,'CSE301');assert.ok(!JSON.stringify(r).includes('private-field'));assert.ok(!JSON.stringify(r).includes('BE-JWT'));}finally{await c.close();}
});
test('read scope cannot write; foreign courses denied; schema cannot smuggle a published flag',async()=>{
 const c=await connect(await access(['lms:read']));try{const r=await c.callTool({name:'create_lesson_draft',arguments:{requestKey:'read-denied',courseId:'course1',title:'Test'}});assert.equal(r.isError,true);assert.match(r._meta['mcp/www_authenticate'][0],/insufficient_scope/);}finally{await c.close();}
 const w=await connect(await access());try{assert.equal((await w.callTool({name:'list_lessons',arguments:{courseId:'foreign'}})).isError,true);assert.equal((await w.callTool({name:'create_lesson_draft',arguments:{requestKey:'foreign-denied',courseId:'foreign',title:'Test'}})).isError,true);const r=await w.callTool({name:'create_lesson_draft',arguments:{requestKey:'published-smuggle',courseId:'course1',title:'Test',published:true,status:'PUBLISHED'}});assert.ok(!r.isError);assert.deepEqual(writes.at(-1).body,{title:'Test'});assert.equal(r.structuredContent.result.status,'DRAFT');}finally{await w.close();}
});
test('retry and simultaneous writes are deduplicated; changed payload rejected',async()=>{
 const c=await connect(await access());try{
  const args={requestKey:'same-intent-test',courseId:'course1',title:'Same'};const initial=writes.length;
  const [a,b]=await Promise.all([c.callTool({name:'create_lesson_draft',arguments:args}),c.callTool({name:'create_lesson_draft',arguments:args})]);assert.deepEqual(a,b);assert.equal(writes.length,initial+1);
  assert.equal((await c.callTool({name:'create_lesson_draft',arguments:{...args,title:'Changed'}})).isError,true);
 }finally{await c.close();}
});
test('questions are mapped to the LMS editor forms and sent as one batch',async()=>{
 const c=await connect(await access());try{
  const r=await c.callTool({name:'create_questions',arguments:{requestKey:'question-batch',lessonId:'draft',phase:'POST',questions:[
   {type:'choice',text:'GET dùng để?',options:['Đọc','Xóa'],correct:0,points:3},
   {type:'blank',text:'Tạo mới dùng ___ và trả về ___.',answers:[['POST'],['201','201 Created']],points:3},
   {type:'essay',text:'Thiết kế API mượn sách',sampleAnswer:'POST /loans, PATCH /loans/{id}',points:4}]}});
  assert.ok(!r.isError,JSON.stringify(r));const sent=writes.at(-1);assert.equal(sent.path,'/api/lessons/draft/questions/batch');
  assert.deepEqual(sent.body.questions.map(q=>q.type),['MCQ','FILL','ESSAY']);assert.deepEqual(sent.body.questions[1].blanks,[['POST'],['201','201 Created']]);assert.ok(sent.body.questions.every(q=>q.phase==='POST'));
 }finally{await c.close();}
});
test('live session questions become MCQ, MULTI and FILL and the join code is returned',async()=>{
 const c=await connect(await access());try{
  const r=await c.callTool({name:'create_live_session',arguments:{requestKey:'live-session',courseId:'course1',lessonId:'draft',title:'Ôn tập',questions:[
   {type:'single',text:'Giao thức của REST?',options:['HTTP','FTP'],correct:0},{type:'multiple',text:'Idempotent?',options:['GET','POST','PUT'],correct:[0,2]},{type:'short',text:'Không tìm thấy là mã?',answers:['404']}]}});
  assert.ok(!r.isError,JSON.stringify(r));assert.equal(r.structuredContent.result.code,'518362');
  assert.deepEqual(writes.at(-1).body.questions.map(q=>[q.type,q.correct]),[['MCQ',['0']],['MULTI',['0','2']],['FILL',['404']]]);
 }finally{await c.close();}
});
test('publication needs a slide and confirmation; changes are applied only when pending; published schedules stay on the web',async()=>{
 const c=await connect(await access(['lms:read','lms:draft','lms:publish']));try{
  assert.match((await c.callTool({name:'publish_lesson',arguments:{requestKey:'publish-noslide',lessonId:'noslide',confirmed:true}})).content[0].text,/Cần có slide/);
  assert.equal((await c.callTool({name:'publish_lesson',arguments:{requestKey:'publish-unconfirmed',lessonId:'draft',confirmed:false}})).isError,true);
  assert.ok(!(await c.callTool({name:'publish_lesson',arguments:{requestKey:'publish-draft',lessonId:'draft',confirmed:true}})).isError);
  assert.equal(writes.at(-1).path,'/api/lessons/draft/publish');
  const applied=await c.callTool({name:'apply_lesson_changes',arguments:{requestKey:'apply-live',lessonId:'live',confirmed:true}});assert.equal(applied.structuredContent.result.applied.length,1);
  assert.equal((await c.callTool({name:'apply_lesson_changes',arguments:{requestKey:'apply-draft',lessonId:'draft',confirmed:true}})).isError,true);
  assert.equal((await c.callTool({name:'set_assignment_schedule',arguments:{requestKey:'schedule-live',lessonId:'live',phase:'POST',opensAt:'2026-12-15T17:00:00+07:00'}})).isError,true);
  assert.equal((await c.callTool({name:'set_assignment_schedule',arguments:{requestKey:'schedule-bad',lessonId:'draft',phase:'POST',opensAt:'2026-12-15T17:00:00+07:00',closesAt:'2026-12-14T17:00:00+07:00'}})).isError,true);
  assert.ok(!(await c.callTool({name:'set_assignment_schedule',arguments:{requestKey:'schedule-draft',lessonId:'draft',phase:'POST',opensAt:'2026-12-15T17:00:00+07:00',closesAt:'2026-12-22T23:59:00+07:00',minutes:30}})).isError);
  assert.deepEqual(writes.at(-1).body,{phase:'POST',openAt:'2026-12-15T17:00:00+07:00',closeAt:'2026-12-22T23:59:00+07:00',durationMinutes:30});
  assert.ok(!(await c.callTool({name:'set_assignment_schedule',arguments:{requestKey:'schedule-open-only',lessonId:'draft',phase:'POST',opensAt:'2026-12-16T17:00:00+07:00'}})).isError);
  assert.deepEqual(writes.at(-1).body,{phase:'POST',openAt:'2026-12-16T17:00:00+07:00',closeAt:'2026-12-31T16:59:00Z'},'an unmentioned closing time is kept');
 }finally{await c.close();}
});
test('revoked connection no longer initializes MCP; foreign Origin is refused',async()=>{
 const token=await access();assert.equal((await post('/mcp',{}, {Origin:'https://evil.example',Authorization:`Bearer ${token}`})).status,403);
 await provider.revokeToken({client_id:'test'},{token});assert.equal((await post('/mcp',{}, {Authorization:`Bearer ${token}`})).status,401);
});
test('management requires login and CSRF, and revokes only the signed-in lecturer',async()=>{
 const token=await access();
 const response=await fetch(base+'/connections'),html=await response.text(),cookie=response.headers.get('set-cookie').split(';')[0];const csrf=html.match(/name="csrf" value="([^"]+)"/)[1];
 assert.equal((await fetch(base+'/connections',{method:'POST',headers:{Origin:base,'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({csrf,username:'gv1',password:'demo-password',action:'revoke-all'})})).status,403);
 const result=await fetch(base+'/connections',{method:'POST',headers:{Origin:base,Cookie:cookie,'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({csrf,username:'gv1',password:'demo-password',action:'revoke-all'})});assert.equal(result.status,200);assert.match(await result.text(),/Đã thu hồi/);await assert.rejects(provider.verifyAccessToken(token));
});
test('malformed question batch does not reach BE',async()=>{
 const c=await connect(await access());try{const initial=writes.length;
  assert.equal((await c.callTool({name:'create_questions',arguments:{requestKey:'invalid-choice',lessonId:'draft',phase:'PRE',questions:[{type:'choice',text:'Q',options:['A'],correct:0,points:1}]}})).isError,true);
  assert.equal((await c.callTool({name:'create_questions',arguments:{requestKey:'invalid-blank',lessonId:'draft',phase:'PRE',questions:[{type:'blank',text:'Chỉ một ___',answers:[['a'],['b']],points:1}]}})).isError,true);
  assert.equal(writes.length,initial);}finally{await c.close();}
});
test('ChatGPT, Claude and Gemini origins can discover tools with a valid token',async()=>{
 const token=await access();
 for(const origin of ['https://chatgpt.com','https://claude.ai','https://gemini.google.com']){
 const c=new Client({name:'origin-check',version:'1'});
 try{await c.connect(new StreamableHTTPClientTransport(new URL(base+'/mcp'),{requestInit:{headers:{Authorization:`Bearer ${token}`,Origin:origin}}}));assert.equal((await c.listTools()).tools.length,11);}finally{await c.close();}
 }
 assert.equal((await post('/mcp',{}, {Origin:'https://chatgpt.com'})).status,401);
});
test('advertised schema regexes compile in non-JavaScript validators',async()=>{
 const c=await connect(await access());try{const {tools}=await c.listTools();
 const {spawnSync}=await import('node:child_process');
 const result=spawnSync(process.platform==='win32'?'python':'python3',['-c',`import json,re,sys
def walk(v):
 if isinstance(v,dict):
  if 'pattern' in v: re.compile(v['pattern'])
  for x in v.values(): walk(x)
 elif isinstance(v,list):
  for x in v: walk(x)
walk(json.load(sys.stdin))`],{input:JSON.stringify(tools),encoding:'utf8'});
 assert.equal(result.status,0,result.stderr);
 assert.equal((await c.callTool({name:'list_lessons',arguments:{courseId:'course1,lecturerId:other'}})).isError,true);
 }finally{await c.close();}
});
test('publishing needs its own scope and explicit confirmation',async()=>{
 const args={lessonId:'draft',requestKey:'publish-intent',confirmed:true};
 const draftClient=await connect(await access());
 try{const r=await draftClient.callTool({name:'publish_lesson',arguments:args});assert.equal(r.isError,true);assert.match(r._meta['mcp/www_authenticate'][0],/insufficient_scope/);}finally{await draftClient.close();}
 const c=await connect(await access(['lms:read','lms:publish']));
 try{
  const initial=writes.length;
  assert.equal((await c.callTool({name:'publish_lesson',arguments:{...args,confirmed:false}})).isError,true);assert.equal(writes.length,initial);
  assert.ok(!(await c.callTool({name:'publish_lesson',arguments:args})).isError);assert.equal(writes.length,initial+1);assert.equal(writes.at(-1).method,'POST');
  await c.callTool({name:'publish_lesson',arguments:args});assert.equal(writes.length,initial+1);
  assert.equal((await c.callTool({name:'publish_lesson',arguments:{...args,lessonId:'foreign',requestKey:'publish-foreign'}})).isError,true);
 }finally{await c.close();}
});
test('student data needs its own scope; roster hides grades, other lecturers courses are denied',async()=>{
 const noScope=await connect(await access(['lms:read','lms:draft']));
 try{for(const name of ['list_course_students','get_course_grades']){const r=await noScope.callTool({name,arguments:{courseId:'course1'}});assert.equal(r.isError,true);assert.match(r._meta['mcp/www_authenticate'][0],/insufficient_scope/);assert.ok(!JSON.stringify(r).includes('Nguyen Van A'));}}finally{await noScope.close();}
 const c=await connect(await access(['lms:read','lms:students']));
 try{
  const {tools}=await c.listTools();for(const name of ['list_course_students','get_course_grades']){const t=tools.find(x=>x.name===name);assert.deepEqual(t._meta.securitySchemes,[{type:'oauth2',scopes:['lms:students']}]);assert.equal(t.annotations.readOnlyHint,true);}
  const initial=writes.length;
  const roster=await c.callTool({name:'list_course_students',arguments:{courseId:'course1'}});assert.ok(!roster.isError);
  const students=roster.structuredContent.result.students;assert.deepEqual(students.map(s=>s.id),['SV001','SV002']);assert.deepEqual(students[0],{id:'SV001',name:'Nguyen Van A',email:'sv001@example.edu'});assert.ok(!JSON.stringify(roster).includes('8.5'));
  const grades=await c.callTool({name:'get_course_grades',arguments:{courseId:'course1'}});assert.ok(!grades.isError);
  const rows=grades.structuredContent.result.rows;assert.equal(rows[0].scores[0],8.5);assert.equal(rows[1].scores[0],null);assert.ok(!JSON.stringify(grades).includes('BE-JWT'));
  assert.equal((await c.callTool({name:'get_course_grades',arguments:{courseId:'foreign'}})).isError,true);
  assert.equal((await c.callTool({name:'get_course_grades',arguments:{courseId:'course1,lecturerId:other'}})).isError,true);
  assert.equal(writes.length,initial);
 }finally{await c.close();}
});
test('student data scope appears in discovery and on the consent screen',async()=>{
 const metadata=await(await fetch(base+'/.well-known/oauth-protected-resource/mcp')).json();assert.ok(metadata.scopes_supported.includes('lms:students'));
 const f=await begin('lms:read lms:students');const html=await(await fetch(base+f.location,{headers:{Cookie:f.cookie}})).text();
 assert.match(html,/value="lms:students" checked/);assert.match(html,/dữ liệu cá nhân/);assert.ok(!html.includes('Không cấp quyền xem danh tính sinh viên'));
});
test('a forged access token and a backend outage are told apart at /mcp',async()=>{
 assert.equal((await post('/mcp',{},{Authorization:'Bearer ua1.forged.token'})).status,401);
 const token=await access(),original=store.session;
 store.session=async()=>{const e=new Error('down');e.status=503;throw e;};
 try{assert.equal((await post('/mcp',{},{Authorization:`Bearer ${token}`})).status,500);}finally{store.session=original;}
 assert.notEqual((await post('/mcp',{},{Authorization:`Bearer ${token}`})).status,401);
});
