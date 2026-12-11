import { copyText } from "./native";
import { useState } from "react";
import { Copy, ExternalLink, RefreshCw, TriangleAlert } from "lucide-react";
import { agentApi } from "../api/endpoints";
import type { AgentGrant } from "../api/types";
import { Confirm, Drawer, Loading, useAction, useLoad, useToast } from "./UI";
import { dateTime } from "./format";

const SCOPE_LABEL: Record<string, string> = {
  "lms:read": "Đọc khóa học và bài học",
  "lms:draft": "Tạo nội dung nháp",
  "lms:publish": "Công bố",
  "lms:students": "Xem dữ liệu sinh viên",
};

type Client = "Claude" | "ChatGPT" | "Gemini";
const GUIDES: Record<Client, { steps: string[]; url: string }> = {
  Claude: {
    steps: [
      "Mở Customize → Connectors → Add custom connector.",
      "Dán link MCP, chọn OAuth và Register automatically.",
      "Đăng nhập LMS, chọn quyền đọc và tạo nháp.",
      "Quay lại chat và bật connector VJU LMS.",
    ],
    url: "https://support.claude.com/en/articles/11175166-get-started-with-custom-connectors-using-remote-mcp",
  },
  ChatGPT: {
    steps: [
      "Mở phần kết nối ứng dụng (connector) trong cài đặt ChatGPT.",
      "Tạo connector mới, dán link MCP và chọn đăng nhập OAuth.",
      "Đăng nhập LMS, chọn quyền đọc và tạo nháp.",
      "Trong cuộc trò chuyện, chọn connector VJU LMS.",
    ],
    url: "https://developers.openai.com/plugins/deploy/connect-chatgpt",
  },
  Gemini: {
    steps: [
      "Mở phần kết nối máy chủ MCP trong cài đặt Gemini.",
      "Thêm máy chủ mới bằng link MCP, chọn đăng nhập OAuth.",
      "Đăng nhập LMS, chọn quyền đọc và tạo nháp.",
      "Bật kết nối VJU LMS trong cuộc trò chuyện.",
    ],
    url: "https://support.google.com/gemini/answer/17209137",
  },
};

const at = (seconds: number) => dateTime(new Date(seconds * 1000).toISOString());

/**
 * Nội dung "Kết nối agent AI" (Figma 03 · 14 Kết nối agent · Panel): link MCP, cách kết nối theo từng ứng dụng AI,
 * quyền được cấp, các ứng dụng đã cấp quyền và thu hồi. Dùng trong ngăn kéo ở Trợ lý AI và trong trang riêng.
 */
function AgentConnectionPanel({ onChanged }: { onChanged?: () => void }) {
  const { data, error, reload } = useLoad(() => agentApi.mine(), []);
  const [client, setClient] = useState<Client>("Claude");
  const [revoking, setRevoking] = useState<AgentGrant | "all">();
  const { run, busy } = useAction();
  const toast = useToast();
  if (!data && !error) return <Loading />;
  const unavailable = !!error || data?.status !== "READY" || !data?.mcpUrl;
  const connections = data?.connections ?? [];
  const guide = GUIDES[client];

  return (
    <div className="agent-panel">
      {unavailable && (
        <div className="agent-alert" role="alert">
          <TriangleAlert size={16} />
          <div>
            <strong>Dịch vụ kết nối agent tạm thời không khả dụng</strong>
            <p>
              Link MCP và danh sách ứng dụng chưa tải được. Các agent đã kết nối có thể tạm thời không đọc được dữ liệu khóa học. Chat với
              Trợ lý AI không bị ảnh hưởng.
            </p>
            <button className="btn sm" onClick={reload}>
              <RefreshCw size={14} /> Thử lại
            </button>
          </div>
        </div>
      )}

      <section className="agent-section">
        <h3>Link MCP của hệ thống</h3>
        <div className="agent-link">
          <input className="input" readOnly value={unavailable ? "" : data!.mcpUrl} placeholder="Chưa tải được link" aria-label="Link MCP của hệ thống" />
          <button
            className="btn primary"
            disabled={unavailable}
            onClick={() => copyText(data!.mcpUrl!).then(() => toast("Đã sao chép link MCP"))}
          >
            <Copy size={15} /> Sao chép link
          </button>
        </div>
      </section>

      <section className="agent-section">
        <h3>Cách kết nối</h3>
        <div className="seg inline" role="tablist" aria-label="Ứng dụng AI">
          {(Object.keys(GUIDES) as Client[]).map((c) => (
            <button key={c} role="tab" aria-selected={c === client} className={c === client ? "on" : ""} onClick={() => setClient(c)}>
              {c}
            </button>
          ))}
        </div>
        <ol className="agent-steps">
          {guide.steps.map((s, i) => (
            <li key={i}>
              <span className="num">{i + 1}</span>
              {s}
            </li>
          ))}
        </ol>
        <a className="link small" href={guide.url} target="_blank" rel="noopener noreferrer">
          Hướng dẫn chính thức của {client} <ExternalLink size={13} />
        </a>
      </section>

      <section className="agent-section">
        <h3>Bạn đang cấp quyền gì?</h3>
        <ul className="agent-scopes">
          <li>Đọc khóa học và bài học của bạn.</li>
          <li>Tạo bài giảng, câu hỏi và bài tập nháp.</li>
          <li>Bạn duyệt và công bố trên LMS.</li>
        </ul>
        <p className="small-13 muted">
          Quyền "Công bố" và "Xem dữ liệu sinh viên" chỉ cấp khi thật cần: quyền sau chia sẻ thông tin cá nhân của sinh viên với ứng dụng AI.
        </p>
      </section>

      <section className="agent-section">
        <div className="row between">
          <h3>Ứng dụng đã được cấp quyền</h3>
          {connections.length > 1 && (
            <button className="link small" onClick={() => setRevoking("all")}>
              Thu hồi tất cả
            </button>
          )}
        </div>
        {connections.length === 0 ? (
          <p className="small-13 muted">{unavailable ? "Chưa tải được danh sách." : "Chưa có ứng dụng nào được cấp quyền."}</p>
        ) : (
          connections.map((g) => (
            <div className="agent-grant" key={g.id}>
              <div className="grow">
                <strong>{g.clientName}</strong>
                <span>{g.scopes.map((s) => SCOPE_LABEL[s] ?? s).join(" · ")}</span>
                <span>
                  Cấp lúc {at(g.createdAt)} · Hết hạn {at(g.expiresAt)}
                </span>
              </div>
              <button className="btn sm danger-outline" onClick={() => setRevoking(g)}>
                Thu hồi
              </button>
            </div>
          ))
        )}
      </section>

      {revoking && (
        <Confirm
          title={revoking === "all" ? "Thu hồi quyền của mọi ứng dụng?" : `Thu hồi quyền của ${revoking.clientName}?`}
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
              onChanged?.();
            }
          }}
        >
          {revoking === "all" ? "Các ứng dụng" : revoking.clientName} sẽ không còn đọc được khóa học và bài học của bạn. Các nội dung nháp đã tạo vẫn
          giữ nguyên trong LMS.
        </Confirm>
      )}
    </div>
  );
}

/** Ngăn kéo "Kết nối agent AI" mở từ trang Trợ lý AI. */
export function KetNoiAgentDrawer({ onClose, onChanged }: { onClose: () => void; onChanged?: () => void }) {
  return (
    <Drawer title="Kết nối agent AI" onClose={onClose}>
      <AgentConnectionPanel onChanged={onChanged} />
    </Drawer>
  );
}

/** Trang "Kết nối agent AI" cho giảng viên và trưởng nhóm học phần (Figma 03 · 25 Tài khoản · Kết nối agent AI). */
export function KetNoiAgent() {
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Kết nối agent AI</h1>
          <p>Cho ứng dụng AI (Claude, ChatGPT, Gemini…) làm việc trên các khóa học bạn phụ trách qua MCP.</p>
        </div>
      </div>
      <div className="card agent-page">
        <AgentConnectionPanel />
      </div>
    </>
  );
}
