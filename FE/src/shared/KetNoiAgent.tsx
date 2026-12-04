import { useState } from "react";
import { Bot, Copy, ExternalLink, RefreshCw, Unplug } from "lucide-react";
import { agentApi } from "../api/endpoints";
import type { AgentGrant } from "../api/types";
import { Confirm, Empty, Loading, useAction, useLoad, useToast } from "./UI";
import { dateTime } from "./format";

const SCOPE_LABEL: Record<string, string> = {
  "lms:read": "Đọc khóa học, bài học",
  "lms:draft": "Tạo nháp",
  "lms:publish": "Công bố",
  "lms:students": "Xem dữ liệu sinh viên",
};

/**
 * "Kết nối agent AI": link MCP để thêm vào Claude, ChatGPT, Gemini…; các ứng dụng đã được cấp quyền và thu hồi.
 * Dành cho giảng viên và trưởng nhóm học phần.
 */
export function KetNoiAgent() {
  const { data, error, reload } = useLoad(() => agentApi.mine(), []);
  const [revoking, setRevoking] = useState<AgentGrant | "all">();
  const { run, busy } = useAction();
  const toast = useToast();
  if (!data) return <Loading error={error} />;
  const at = (seconds: number) => dateTime(new Date(seconds * 1000).toISOString());

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Kết nối agent AI</h1>
          <p>Cho ứng dụng AI (Claude, ChatGPT, Gemini…) làm việc trên các khóa học bạn phụ trách qua MCP.</p>
        </div>
        <button className="btn" onClick={reload}>
          <RefreshCw size={15} /> Làm mới
        </button>
      </div>

      <div className="card">
        {data.status === "READY" && data.mcpUrl ? (
          <div className="stack">
            <div className="row">
              <Bot size={20} className="red" />
              <h3>Link để thêm vào ứng dụng AI</h3>
            </div>
            <div className="row">
              <input className="input" readOnly value={data.mcpUrl} aria-label="Link để thêm vào ứng dụng AI" />
              <button
                className="btn primary"
                onClick={() => navigator.clipboard?.writeText(data.mcpUrl!).then(() => toast("Đã sao chép link MCP"))}
              >
                <Copy size={15} /> Sao chép link
              </button>
            </div>
            <ol className="muted" style={{ paddingLeft: 18, lineHeight: 1.9, margin: 0 }}>
              <li>Trong ứng dụng AI, thêm "custom connector / MCP server" với link trên và chọn đăng nhập OAuth.</li>
              <li>Trang cấp quyền của VJU Learning hiện ra: đăng nhập bằng tài khoản của bạn và chọn quyền.</li>
              <li>
                Agent tạo bài học, câu hỏi và phiên Hỏi trên lớp ở dạng nháp; chỉ công bố khi bạn cấp quyền "Công bố" và yêu cầu rõ ràng.
                Quyền "Xem dữ liệu sinh viên" chia sẻ thông tin cá nhân của sinh viên với ứng dụng AI, chỉ cấp khi thật cần.
              </li>
            </ol>
            {data.manageUrl && (
              <a className="link small" href={data.manageUrl} target="_blank" rel="noopener noreferrer">
                <ExternalLink size={13} /> Trang quản lý kết nối của dịch vụ MCP
              </a>
            )}
          </div>
        ) : (
          <Empty title="Chưa có link MCP khả dụng">Quản trị hệ thống chưa cấu hình dịch vụ MCP (LMS_MCP_PUBLIC_URL, LMS_MCP_INTERNAL_KEY).</Empty>
        )}
      </div>

      <div className="section-title row between">
        <h2>Ứng dụng đã kết nối</h2>
        {data.connections.length > 0 && (
          <button className="btn" onClick={() => setRevoking("all")}>
            <Unplug size={15} /> Thu hồi tất cả
          </button>
        )}
      </div>
      <div className="card flat">
        {data.connections.length === 0 ? (
          <Empty title="Chưa có ứng dụng nào được kết nối" />
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Ứng dụng</th>
                <th>Quyền đã cấp</th>
                <th>Kết nối lúc</th>
                <th>Hết hạn nếu không dùng</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {data.connections.map((g) => (
                <tr key={g.id}>
                  <td className="strong">{g.clientName}</td>
                  <td>
                    <div className="chips">
                      {g.scopes.map((s) => (
                        <span key={s} className={`badge ${s === "lms:students" || s === "lms:publish" ? "amber" : ""}`}>
                          {SCOPE_LABEL[s] ?? s}
                        </span>
                      ))}
                    </div>
                  </td>
                  <td>{at(g.createdAt)}</td>
                  <td>{at(g.expiresAt)}</td>
                  <td>
                    <button className="btn sm" onClick={() => setRevoking(g)}>
                      Thu hồi
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {revoking && (
        <Confirm
          title={revoking === "all" ? "Thu hồi tất cả kết nối?" : `Thu hồi kết nối với ${revoking.clientName}?`}
          confirm="Thu hồi"
          danger
          busy={busy}
          onClose={() => setRevoking(undefined)}
          onConfirm={async () => {
            const result = await run(() => (revoking === "all" ? agentApi.revokeAll() : agentApi.revoke(revoking.id)));
            if (result) {
              toast(result.message);
              setRevoking(undefined);
              reload();
            }
          }}
        >
          Ứng dụng AI sẽ mất quyền truy cập ngay. Muốn dùng lại, bạn kết nối và cấp quyền lại từ ứng dụng.
        </Confirm>
      )}
    </>
  );
}
