import {randomBytes, createHash, createHmac, timingSafeEqual} from 'node:crypto';
import {InvalidGrantError, InvalidTokenError, InvalidScopeError, InvalidTargetError, InvalidClientMetadataError, InvalidRequestError, ServerError} from '@modelcontextprotocol/sdk/server/auth/errors.js';
export const SCOPES = {'lms:read':'Đọc các khóa học, bài học và câu hỏi bạn phụ trách', 'lms:draft':'Tạo bài học nháp, câu hỏi, lịch bài tập và phiên Hỏi trên lớp', 'lms:publish':'Công bố bài học và áp dụng thay đổi của bài đã công bố khi bạn yêu cầu', 'lms:students':'Xem mã số, tên, email và điểm của sinh viên trong khóa học bạn phụ trách (dữ liệu cá nhân)'};
const ACCESS_SECONDS = 1800;
const random = () => randomBytes(32).toString('base64url');
const digest = value => createHash('sha256').update(value).digest('hex');
const now = () => Math.floor(Date.now()/1000);
/** A client mistake stays a client error; an LMS outage must not make clients discard a still-valid refresh token. */
const failure = (error, rejected) => error?.status >= 400 && error.status < 500 ? rejected : new ServerError('LMS is temporarily unavailable. Try again.');

/**
 * Connections (clients, grants, refresh tokens) live in the LMS backend through `store`. Access tokens are signed, so
 * nothing about a connection is kept here; only the short-lived consent state (pending flows, authorization codes,
 * management forms) is in memory, and losing it just means starting that one sign-in again.
 */
export class LmsOAuthProvider {
  constructor({publicUrl, store, tokenSecret}) {
    if (typeof tokenSecret !== 'string' || tokenSecret.length < 32) throw new Error('MCP_TOKEN_SECRET must be at least 32 characters.');
    this.publicUrl = new URL(publicUrl).origin;
    this.resource = `${this.publicUrl}/mcp`;
    this.store = store;
    this.secret = tokenSecret;
    this.pending = new Map(); this.codes = new Map(); this.management = new Map();
    this.clientsStore = {
      getClient: async id => (await this.store.getClient(id)) ?? undefined,
      registerClient: async client => {
        this.cleanup();
        if (JSON.stringify(client).length > 16000 || !client.redirect_uris?.length || client.redirect_uris.length > 10) throw new InvalidClientMetadataError('Client registration limit.');
        for (const raw of client.redirect_uris) {
          const u = new URL(raw);
          if (u.hash || u.username || u.password || !(u.protocol === 'https:' || (u.protocol === 'http:' && ['localhost','127.0.0.1','[::1]'].includes(u.hostname)))) throw new InvalidClientMetadataError('Redirect must use HTTPS or loopback HTTP.');
        }
        if (!['none','client_secret_post',undefined].includes(client.token_endpoint_auth_method)) throw new InvalidClientMetadataError('Unsupported client authentication method.');
        try { await this.store.registerClient(client); } catch (error) { throw failure(error, new InvalidClientMetadataError('Client registration refused.')); }
        return client;
      },
    };
  }
  cleanup() {
    for (const map of [this.pending,this.codes,this.management]) for (const [key,value] of map) if(value.expiresAt <= now()) map.delete(key);
  }
  requireResource(resource) {
    if (resource && resource.href !== this.resource) throw new InvalidTargetError('Token is only valid for this LMS MCP.');
  }
  async authorize(client, params, res) {
    this.cleanup(); this.requireResource(params.resource);
    const scopes = params.scopes?.length ? params.scopes : ['lms:read'];
    if (scopes.some(s=>!Object.hasOwn(SCOPES,s))) throw new InvalidScopeError('Unknown LMS scope.');
    if (this.pending.size >= 1000) throw new InvalidRequestError('Too many pending authorizations.');
    const id=random(), csrf=random();
    this.pending.set(id,{clientId:client.client_id,clientName:client.client_name || 'Ứng dụng MCP',redirectUri:params.redirectUri,codeChallenge:params.codeChallenge,state:params.state,scopes,csrf,expiresAt:now()+600});
    res.cookie('lms_mcp_flow',csrf,{httpOnly:true,secure:this.publicUrl.startsWith('https:'),sameSite:'lax',path:'/',maxAge:600000});
    res.redirect(`/consent?flow=${id}`);
  }
  issueCode(data) {
    this.cleanup();
    if(this.codes.size>=1000) throw new InvalidRequestError('Authorization code limit.');
    const code=random();this.codes.set(digest(code),{...data,expiresAt:now()+120});return code;
  }
  code(client, code) {
    const record=this.codes.get(digest(code));
    if(!record || record.expiresAt <= now() || record.clientId !== client.client_id) throw new InvalidGrantError('Invalid or expired authorization code.');
    return record;
  }
  async challengeForAuthorizationCode(client, code) {return this.code(client,code).codeChallenge;}
  async exchangeAuthorizationCode(client, code, _verifier, redirectUri, resource) {
    this.requireResource(resource);
    const record=this.code(client,code);
    if(redirectUri !== record.redirectUri) throw new InvalidGrantError('Redirect URI mismatch.');
    this.codes.delete(digest(code));
    const refreshToken=random();
    let grant;
    try { grant=await this.store.createGrant({userId:record.userId,clientId:client.client_id,clientName:client.client_name||record.clientName,scopes:record.scopes,refreshHash:digest(refreshToken)}); }
    catch (error) { throw failure(error, new InvalidGrantError('This account cannot connect.')); }
    if(!grant) throw new InvalidGrantError('Client is not registered.');
    return this.tokens(grant.id,record.scopes,refreshToken);
  }
  tokens(grantId, scopes, refreshToken) {
    return {access_token:this.sign({g:grantId,s:scopes,e:now()+ACCESS_SECONDS}),refresh_token:refreshToken,token_type:'Bearer',expires_in:ACCESS_SECONDS,scope:scopes.join(' ')};
  }
  sign(payload) {
    const body=Buffer.from(JSON.stringify(payload)).toString('base64url');
    return `ua1.${body}.${this.mac(body)}`;
  }
  mac(body) {return createHmac('sha256',this.secret).update(`vju-lms-mcp-access.${body}`).digest('base64url');}
  /** The payload of a token this service signed, or null. */
  parse(token) {
    const [prefix,body,mac,extra]=String(token).split('.');
    if(prefix!=='ua1'||!body||!mac||extra!==undefined) return null;
    const expected=Buffer.from(this.mac(body)),given=Buffer.from(mac);
    if(expected.length!==given.length||!timingSafeEqual(expected,given)) return null;
    try {const payload=JSON.parse(Buffer.from(body,'base64url').toString());return typeof payload.g==='string'&&Array.isArray(payload.s)&&Number.isFinite(payload.e)?payload:null;} catch {return null;}
  }
  async exchangeRefreshToken(client, token, scopes, resource) {
    this.requireResource(resource);
    const next=random();
    let rotated;
    try { rotated=await this.store.rotate({refreshHash:digest(token),newRefreshHash:digest(next),clientId:client.client_id,scopes}); }
    catch (error) { throw failure(error, new InvalidScopeError('Cannot expand granted scope.')); }
    if(!rotated) throw new InvalidGrantError('Invalid refresh token.');
    return this.tokens(rotated.grantId,rotated.scopes,next);
  }
  async verifyAccessToken(token) {
    const payload=this.parse(token);
    if(!payload || payload.e <= now()) throw new InvalidTokenError('Invalid or expired MCP token.');
    let session;
    try { session=await this.store.session(payload.g); } catch { throw new ServerError('LMS is temporarily unavailable. Try again.'); }
    if(!session) throw new InvalidTokenError('Connection revoked or expired, or teaching access removed. Reconnect.');
    return {token,clientId:session.clientId,scopes:payload.s.filter(s=>session.scopes.includes(s)),expiresAt:payload.e,resource:new URL(this.resource),extra:{userId:session.userId,grantId:payload.g,backendToken:session.backendToken}};
  }
  /** The short-lived LMS login of this request's lecturer, issued by the backend for this grant. Never sent to the agent. */
  backendToken(auth) {
    return auth.extra.backendToken;
  }
  async revokeToken(client,{token}) {
    const payload=this.parse(token);
    await this.store.revoke(payload?{grantId:payload.g,clientId:client.client_id}:{refreshHash:digest(token),clientId:client.client_id});
  }
}
