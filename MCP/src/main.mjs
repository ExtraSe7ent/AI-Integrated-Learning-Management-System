import {createApp} from './app.mjs';
// Hosting platforms (Render, Fly, ...) pass PORT and need 0.0.0.0; locally the server stays on loopback.
const port=Number(process.env.PORT||process.env.MCP_PORT||19090);
const host=process.env.MCP_HOST||'127.0.0.1';
const publicUrl=process.env.MCP_PUBLIC_URL||`http://127.0.0.1:${port}`;
const proxy=process.env.MCP_TRUST_PROXY||undefined; // an empty value in .env means the default
const {app,provider}=createApp({publicUrl,backendUrl:process.env.LMS_BACKEND_URL||'http://127.0.0.1:8080',internalKey:process.env.MCP_INTERNAL_KEY||'',tokenSecret:process.env.MCP_TOKEN_SECRET||'',allowedUsers:(process.env.MCP_ALLOWED_USERS||'').split(',').map(s=>s.trim()).filter(Boolean),trustProxy:proxy===undefined?'loopback':/^\d+$/.test(proxy)?Number(proxy):proxy});
const server=app.listen(port,host,()=>console.log(`VJU LMS MCP: ${provider.resource}\nQuản lý kết nối: ${publicUrl}/connections\nKết nối OAuth lưu ở BE (không mất khi khởi động lại). Chỉ lịch sử chống tạo trùng nằm trong RAM: sau khi khởi động lại, kiểm tra nội dung đã lưu trước khi gửi lại.`));
const timer=setInterval(()=>provider.cleanup(),60000);timer.unref();
for(const signal of ['SIGINT','SIGTERM'])process.on(signal,()=>{clearInterval(timer);server.close(()=>process.exit(0));});
